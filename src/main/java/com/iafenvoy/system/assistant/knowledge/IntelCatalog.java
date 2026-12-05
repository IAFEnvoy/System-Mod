package com.iafenvoy.system.assistant.knowledge;

import com.iafenvoy.system.agent.AgentException;
import com.iafenvoy.system.agent.AgentFailure;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.assistant.AssistantServer;
import com.iafenvoy.system.assistant.catalog.CatalogAccess;
import com.iafenvoy.system.data.catalog.IntelEntry;
import com.iafenvoy.system.data.database.KnowledgeIndex;
import com.iafenvoy.system.data.input.IntelQueryInput;
import com.iafenvoy.system.data.output.DatabaseQueryOutput;
import com.iafenvoy.system.data.output.IntelOutput;
import com.iafenvoy.system.module.ContextTypes;
import com.iafenvoy.system.module.ModuleContext;
import com.iafenvoy.system.module.PlayerModule;
import com.iafenvoy.system.module.builtin.IntelSystemModule;
import com.iafenvoy.system.registry.SystemResourceKeys;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** Shared pack snapshots, with authorization evaluated only against the current server player. */
public final class IntelCatalog implements PlayerModule {
    private final ModuleContext context;
    private final CatalogAccess access;
    private final List<Holder.Reference<IntelEntry>> entries;
    private final Set<String> languages;
    private final Map<String, KnowledgeIndex> indexes = new ConcurrentHashMap<>();

    private IntelCatalog(ModuleContext context) {
        this.context = context;
        this.access = context.get(ContextTypes.CATALOGS).access();
        this.entries = context.get(ContextTypes.GAME).server().registryAccess().lookupOrThrow(SystemResourceKeys.INTEL_ENTRY)
                .listElements().filter(entry -> entry.value().enabled())
                .sorted(Comparator.<Holder.Reference<IntelEntry>>comparingInt(entry -> entry.value().order()).reversed()
                        .thenComparing(entry -> entry.key().identifier())).toList();
        this.languages = this.entries.stream().flatMap(entry -> entry.value().texts().keySet().stream()).collect(Collectors.toUnmodifiableSet());
    }

    public static IntelCatalog service(ModuleContext context) {
        return context.sharedRuntime(IntelCatalog.class, () -> new IntelCatalog(context));
    }

    public IntelOutput browse(ExecutionContext context, IntelQueryInput input) {
        String language = this.language(context.language());
        List<KnowledgeIndex.Document> allowed = this.access.read(context, player -> this.allowed(player, language));
        if (!input.entry().isBlank()) {
            KnowledgeIndex.Document detail = allowed.stream().filter(document -> document.id().equals(input.entry())).findFirst()
                    .orElseThrow(() -> new AgentException(AgentFailure.STALE_REFERENCE));
            return new IntelOutput(List.of(), Optional.of(row(detail)), detail.body(), input.query(), input.offset(), false);
        }
        String query = input.query().strip();
        List<KnowledgeIndex.Document> rows = query.isEmpty() ? allowed : this.search(context, language, allowed, query, allowed.size())
                .stream().map(KnowledgeIndex.Hit::document).toList();
        int offset = Math.clamp(input.offset(), 0, Math.max(0, ((rows.size() - 1) / IntelOutput.PAGE_SIZE) * IntelOutput.PAGE_SIZE));
        int end = Math.min(rows.size(), offset + IntelOutput.PAGE_SIZE);
        return new IntelOutput(rows.subList(offset, end).stream().map(IntelCatalog::row).toList(), Optional.empty(), "",
                input.query(), offset, end < rows.size());
    }

    public List<DatabaseQueryOutput.Source> query(ExecutionContext context, String query) {
        if (this.entries.isEmpty()) return List.of();
        String language = this.language(context.language());
        List<KnowledgeIndex.Document> allowed = this.access.read(context, player -> this.allowed(player, language));
        return this.search(context, language, allowed, query, 5).stream()
                .map(hit -> new DatabaseQueryOutput.Source("intel/" + hit.document().id(), hit.document().title(),
                        hit.document().chapter(), hit.passage())).toList();
    }

    private List<KnowledgeIndex.Hit> search(ExecutionContext context, String language, List<KnowledgeIndex.Document> allowed,
                                            String query, int limit) {
        if (allowed.isEmpty() || query.isBlank()) return List.of();
        Set<String> ids = ids(allowed);
        KnowledgeIndex index = this.indexes.computeIfAbsent(language, key -> new KnowledgeIndex(this.entries.stream()
                .flatMap(entry -> document(entry, key).stream()).toList(), key.equals("default") ? "en_us" : key));
        List<KnowledgeIndex.Hit> hits = index.search(ids, query, language.equals("default") ? "en_us" : language, limit);
        if (hits.isEmpty()) return hits;
        Set<String> stillAllowed = this.access.read(context, player -> ids(this.allowed(player, language)));
        return hits.stream().filter(hit -> stillAllowed.contains(hit.document().id())).toList();
    }

    private List<KnowledgeIndex.Document> allowed(ServerPlayer player, String language) {
        AssistantServer runtime = AssistantServer.get(player.level().getServer());
        if (runtime == null) return List.of();
        List<IntelSystemModule> settings = runtime.moduleManager().enabled(player.getUUID()).stream()
                .map(id -> this.context.modules().getValue(id)).filter(Objects::nonNull)
                .flatMap(module -> module.server().stream())
                .filter(IntelSystemModule.class::isInstance).map(IntelSystemModule.class::cast).toList();
        if (settings.isEmpty()) return List.of();
        return this.entries.stream().filter(entry -> settings.stream().anyMatch(module -> module.allows(player.registryAccess(), entry.key().identifier()))
                        && CatalogAccess.visible(player, entry.value()) && CatalogAccess.usable(player, entry.value()))
                .flatMap(entry -> document(entry, language).stream()).toList();
    }

    private String language(String requested) {
        return this.languages.contains(requested) ? requested : "default";
    }

    private static Optional<KnowledgeIndex.Document> document(Holder.Reference<IntelEntry> entry, String language) {
        return entry.value().text(language).map(text -> new KnowledgeIndex.Document(entry.key().identifier().toString(),
                text.title(), text.category(), text.body()));
    }

    private static Set<String> ids(List<KnowledgeIndex.Document> documents) {
        return documents.stream().map(KnowledgeIndex.Document::id).collect(Collectors.toSet());
    }

    private static IntelOutput.Row row(KnowledgeIndex.Document document) {
        return new IntelOutput.Row(Identifier.parse(document.id()), document.title(), document.chapter());
    }
}
