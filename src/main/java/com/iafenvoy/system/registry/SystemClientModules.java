package com.iafenvoy.system.registry;

import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.module.builtin.*;
import com.iafenvoy.system.module.client.ClientModule;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client implementations are local objects; synchronized datapacks refer to them only by ID.
 */
@SuppressWarnings("unused")
public final class SystemClientModules {
    private static final Map<Identifier, ClientModule> TYPES = new LinkedHashMap<>();
    private static final Map<Identifier, ClientModule> LOCAL = new LinkedHashMap<>();

    public static final CoreSystemClientModule CORE = local("core", new CoreSystemClientModule());
    public static final BindingSystemClientModule BINDING = local("binding", new BindingSystemClientModule());
    public static final UsageSystemClientModule USAGE = local("usage", new UsageSystemClientModule());
    public static final ConversationClientModule CONVERSATION = local("conversation", new ConversationClientModule());
    public static final SettingsClientModule SETTINGS = local("settings", new SettingsClientModule());
    public static final SpeechClientModule SPEECH = local("speech", new SpeechClientModule());
    public static final AnchorSystemClientModule ANCHOR = register("anchor", new AnchorSystemClientModule());
    public static final AchievementSystemClientModule ACHIEVEMENT = register("achievement", new AchievementSystemClientModule());
    public static final PlayerSystemClientModule PLAYER = register("player", new PlayerSystemClientModule());
    public static final ItemSystemClientModule ITEMS = register("items", new ItemSystemClientModule());
    public static final EconomySystemClientModule ECONOMY = register("economy", new EconomySystemClientModule());
    public static final WorkshopSystemClientModule WORKSHOP = register("workshop", new WorkshopSystemClientModule());
    public static final CommissionSystemClientModule COMMISSION = register("commission", new CommissionSystemClientModule());
    public static final OnlineJobsSystemClientModule ONLINE_JOBS = register("online_jobs", new OnlineJobsSystemClientModule());
    public static final SignInSystemClientModule SIGN_IN = register("signin", new SignInSystemClientModule());
    public static final SpaceSystemClientModule SPACE = register("inbox", new SpaceSystemClientModule());
    public static final ShopSystemClientModule SHOP = register("shop", new ShopSystemClientModule());
    public static final LotterySystemClientModule LOTTERY = register("lottery", new LotterySystemClientModule());
    public static final QuestSystemClientModule FTB_QUESTS = register("ftb_quests", new QuestSystemClientModule());
    public static final SearchSystemClientModule SEARCH = register("web_search", new SearchSystemClientModule());
    public static final CollectionSystemClientModule COLLECTION = register("collection", new CollectionSystemClientModule());
    public static final IntelSystemClientModule INTEL = register("intel", new IntelSystemClientModule());

    private SystemClientModules() {
    }

    public static void init() {
        // The client entrypoint initializes this class before the binding cache consumes its definitions.
    }

    private static <T extends ClientModule> T register(String id, T module) {
        return register(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, id), module);
    }

    public static <T extends ClientModule> T register(Identifier id, T module) {
        if (TYPES.putIfAbsent(id, module) != null)
            throw new IllegalArgumentException("Duplicate client module type " + id);
        return module;
    }

    private static <T extends ClientModule> T local(String id, T module) {
        return local(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, id), module);
    }

    public static <T extends ClientModule> T local(Identifier id, T module) {
        register(id, module);
        LOCAL.put(id, module);
        return module;
    }

    public static ClientModule get(Identifier id) {
        return TYPES.get(id);
    }

    public static Map<Identifier, ClientModule> local() {
        return Collections.unmodifiableMap(LOCAL);
    }
}
