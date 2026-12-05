package com.iafenvoy.system.registry;

import com.iafenvoy.assistant.action.AgentAction;
import com.iafenvoy.assistant.credential.Credential;
import com.iafenvoy.assistant.registry.AssistantResourceKeys;
import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.data.LotteryPool;
import com.iafenvoy.system.data.SystemDefinition;
import com.iafenvoy.system.data.card.CardData;
import com.iafenvoy.system.data.catalog.*;
import com.iafenvoy.system.data.emotion.EmotionDefinition;
import com.iafenvoy.system.data.module.SystemModule;
import com.iafenvoy.system.data.progress.AchievementDefinition;
import com.iafenvoy.system.data.progress.AdvancementDataRule;
import com.iafenvoy.system.data.progress.FactRewardRule;
import com.iafenvoy.system.data.progression.ProgressionProfile;
import com.iafenvoy.system.data.space.SpaceContentType;
import com.iafenvoy.system.module.ServerModule;
import com.iafenvoy.system.screen.card.CardNode;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

@SuppressWarnings("unused")
public final class SystemResourceKeys {
    // Builtin
    public static final ResourceKey<Registry<SpaceContentType<?>>> SPACE_CONTENT_TYPE = create("space_content_type");
    public static final ResourceKey<Registry<MapCodec<? extends ServerModule>>> SERVER_MODULE = create("server_module");
    public static final ResourceKey<Registry<MapCodec<? extends CardData>>> CARD_DATA_TYPE = create("card_data_type");
    public static final ResourceKey<Registry<MapCodec<? extends CardNode>>> CARD_NODE_TYPE = create("card_node_type");
    public static final ResourceKey<Registry<MapCodec<? extends AgentAction>>> ACTION_TYPE = AssistantResourceKeys.ACTION_TYPE;
    public static final ResourceKey<Registry<MapCodec<? extends Credential>>> CREDENTIAL_TYPE = AssistantResourceKeys.CREDENTIAL_TYPE;
    // Datapack
    public static final ResourceKey<Registry<AchievementDefinition>> ACHIEVEMENT = create("achievement");
    public static final ResourceKey<Registry<AdvancementDataRule>> ADVANCEMENT_RULE = create("advancement_rule");
    public static final ResourceKey<Registry<TeleportDestination>> TELEPORT_DESTINATION = create("teleport_destination");
    public static final ResourceKey<Registry<EmotionDefinition>> EMOTION = create("emotion");
    public static final ResourceKey<Registry<CurrencyDefinition>> CURRENCY = create("currency");
    public static final ResourceKey<Registry<CommissionDefinition>> COMMISSION = create("commission");
    public static final ResourceKey<Registry<OnlineJobEntry>> ONLINE_JOB = create("online_job");
    public static final ResourceKey<Registry<SystemModule>> SYSTEM_MODULE = create("system_module");
    public static final ResourceKey<Registry<SystemDefinition>> SYSTEM = create("system");
    public static final ResourceKey<Registry<SignInRewardEntry>> SIGNIN_REWARD = create("signin_reward");
    public static final ResourceKey<Registry<ShopOfferEntry>> SHOP_OFFER = create("shop_offer");
    public static final ResourceKey<Registry<LotteryPool>> LOTTERY_POOL = create("lottery_pool");
    public static final ResourceKey<Registry<FactRewardRule>> FACT_REWARD = create("fact_reward");
    public static final ResourceKey<Registry<CollectionDefinition>> COLLECTION = create("collection");
    public static final ResourceKey<Registry<SalvageRule>> SALVAGE_RULE = create("salvage_rule");
    public static final ResourceKey<Registry<DiscoveryLocation>> DISCOVERY_LOCATION = create("discovery_location");
    public static final ResourceKey<Registry<ProgressionProfile>> PROGRESSION_PROFILE = create("progression_profile");
    public static final ResourceKey<Registry<UpgradeRule>> UPGRADE_RULE = create("upgrade_rule");
    public static final ResourceKey<Registry<RepairRule>> REPAIR_RULE = create("repair_rule");
    public static final ResourceKey<Registry<FtbQuestRoleRule>> FTB_QUEST_ROLE = create("ftb_quest_role");
    public static final ResourceKey<Registry<ItemSourceDefinition>> ITEM_SOURCE = create("item_source");
    public static final ResourceKey<Registry<IntelEntry>> INTEL_ENTRY = create("intel_entry");

    private static <T> ResourceKey<Registry<T>> create(String id) {
        return ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, id));
    }
}
