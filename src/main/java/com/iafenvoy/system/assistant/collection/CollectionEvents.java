package com.iafenvoy.system.assistant.collection;

import com.iafenvoy.assistant.storage.AgentStore;
import com.iafenvoy.system.assistant.AssistantServer;
import com.iafenvoy.system.assistant.catalog.CatalogAccess;
import com.iafenvoy.system.data.catalog.CollectionDefinition;
import com.iafenvoy.system.data.store.PlayerData;
import com.iafenvoy.system.module.ContextTypes;
import com.iafenvoy.system.module.ModuleContext;
import com.iafenvoy.system.module.ModuleData;
import com.iafenvoy.system.module.PlayerModule;
import com.iafenvoy.system.module.builtin.CollectionSystemModule;
import com.iafenvoy.system.registry.SystemResourceKeys;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.*;

public final class CollectionEvents implements PlayerModule {
    private static final int MAX_SAMPLES = 128;

    private final ModuleContext context;
    private final List<Holder.Reference<CollectionDefinition>> definitions;
    private final Map<ServerPlayer, Set<Sample>> pending = new LinkedHashMap<>();

    private record Sample(CollectionDefinition.Source source, ItemStackTemplate stack) {
    }

    public CollectionEvents(ModuleContext context) {
        this.context = context;
        this.definitions = context.get(ContextTypes.GAME).server().registryAccess().lookupOrThrow(SystemResourceKeys.COLLECTION)
                .listElements().filter(holder -> holder.value().enabled() && !holder.value().autoRegister().isEmpty()).toList();
        NeoForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void pickup(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        ItemStack original = event.getOriginalStack();
        int pickedUp = original.getCount() - event.getCurrentStack().getCount();
        if (pickedUp > 0) this.capture(player, CollectionDefinition.Source.PICKUP, original.copyWithCount(pickedUp));
    }

    @SubscribeEvent
    public void crafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) this.capture(player, CollectionDefinition.Source.CRAFT, event.getCrafting());
    }

    private void capture(ServerPlayer player, CollectionDefinition.Source source, ItemStack item) {
        if (player.level().getServer() != this.context.get(ContextTypes.GAME).server() || player.isSpectator()
                || item.isEmpty() || this.definitions.stream().noneMatch(holder -> holder.value().autoRegister().contains(source))) return;
        AssistantServer runtime = AssistantServer.get(player.level().getServer());
        if (runtime == null || !runtime.moduleManager().hasType(player.getUUID(), CollectionSystemModule.CODEC)) return;
        Set<Sample> entries = this.pending.computeIfAbsent(player, _ -> new LinkedHashSet<>());
        if (entries.size() < MAX_SAMPLES) entries.add(new Sample(source, ItemStackTemplate.fromNonEmptyStack(item)));
    }

    @Override
    public void tick() {
        MinecraftServer server = this.context.get(ContextTypes.GAME).server();
        AssistantServer runtime = AssistantServer.get(server);
        if (runtime == null) return;
        for (Iterator<Map.Entry<ServerPlayer, Set<Sample>>> iterator = this.pending.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<ServerPlayer, Set<Sample>> entry = iterator.next();
            ServerPlayer player = entry.getKey();
            UUID uuid = player.getUUID();
            if (server.getPlayerList().getPlayer(uuid) != player) {
                iterator.remove();
                continue;
            }
            List<CollectionSystemModule> settings = runtime.moduleManager().enabled(uuid).stream()
                    .map(id -> this.context.modules().getValue(id))
                    .filter(Objects::nonNull).flatMap(module -> module.server().stream())
                    .filter(CollectionSystemModule.class::isInstance).map(CollectionSystemModule.class::cast).toList();
            if (settings.isEmpty()) {
                iterator.remove();
                continue;
            }
            AgentStore<PlayerData> store = this.context.engine().playerStore(uuid);
            Optional<Map<Identifier, List<Identifier>>> snapshot = store.readLoaded(uuid, data -> ModuleData.get(data, CollectionSystemModule.STORAGE).registered());
            if (snapshot.isEmpty()) continue;
            Map<CollectionDefinition.Source, List<ItemStack>> items = new EnumMap<>(CollectionDefinition.Source.class);
            for (Sample sample : entry.getValue())
                items.computeIfAbsent(sample.source(), _ -> new ArrayList<>()).add(sample.stack().create());
            List<Collections.Registration> registrations = new ArrayList<>();
            for (Holder.Reference<CollectionDefinition> holder : this.definitions) {
                Identifier id = holder.key().identifier();
                CollectionDefinition definition = holder.value();
                if (settings.stream().noneMatch(module -> module.allows(player.registryAccess(), id))) continue;
                List<ItemStack> eligible = definition.autoRegister().stream().flatMap(source -> items.getOrDefault(source, List.of()).stream()).toList();
                if (eligible.isEmpty()) continue;
                Set<Identifier> registered = Set.copyOf(snapshot.orElseThrow().getOrDefault(id, List.of()));
                if (definition.entries().stream().allMatch(item -> registered.contains(item.id()))
                        || !CatalogAccess.visible(player, definition) || !CatalogAccess.usable(player, definition)) continue;
                Collections.Registration registration = Collections.capture(player, id, definition, registered, eligible);
                if (!registration.isEmpty()) registrations.add(registration);
            }
            if (registrations.isEmpty()) iterator.remove();
            else if (store.updateLoaded(uuid, data -> {
                registrations.forEach(registration -> Collections.record(data, registration));
                return true;
            })) {
                iterator.remove();
                runtime.moduleManager().flush(uuid);
            }
        }
    }

    @Override
    public void close() {
        NeoForge.EVENT_BUS.unregister(this);
        this.pending.clear();
    }
}
