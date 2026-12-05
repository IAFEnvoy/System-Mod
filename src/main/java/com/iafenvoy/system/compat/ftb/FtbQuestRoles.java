package com.iafenvoy.system.compat.ftb;

import com.iafenvoy.system.assistant.AssistantServer;
import com.iafenvoy.system.data.catalog.FtbQuestRoleRule;
import com.iafenvoy.system.registry.SystemResourceKeys;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

final class FtbQuestRoles {
    private final Map<Long, FtbQuestRoleRule.Role> quests;
    private final Map<Long, FtbQuestRoleRule.Role> chapters;

    FtbQuestRoles(RegistryAccess registries) {
        Map<Long, FtbQuestRoleRule.Role> quests = new HashMap<>();
        Map<Long, FtbQuestRoleRule.Role> chapters = new HashMap<>();
        registries.lookupOrThrow(SystemResourceKeys.FTB_QUEST_ROLE).listElements()
                .sorted(Comparator.<Holder.Reference<FtbQuestRoleRule>>comparingInt(holder -> holder.value().order()).reversed()
                        .thenComparing(holder -> holder.key().identifier()))
                .forEach(holder -> {
                    FtbQuestRoleRule rule = holder.value();
                    rule.quests().forEach(id -> quests.putIfAbsent(id, rule.role()));
                    rule.chapters().forEach(id -> chapters.putIfAbsent(id, rule.role()));
                });
        this.quests = Map.copyOf(quests);
        this.chapters = Map.copyOf(chapters);
    }

    static FtbQuestRoleRule.Role resolve(Quest quest) {
        if (!(quest.getQuestFile() instanceof ServerQuestFile file)) return null;
        AssistantServer server = AssistantServer.get(file.server);
        return server == null ? null : server.moduleManager().runtime(FtbQuestRuntime.class)
                .map(runtime -> runtime.roles.resolve(quest.getId(), quest.getChapter().getId())).orElse(null);
    }

    private FtbQuestRoleRule.Role resolve(long quest, long chapter) {
        FtbQuestRoleRule.Role role = this.quests.get(quest);
        return role == null ? this.chapters.get(chapter) : role;
    }
}
