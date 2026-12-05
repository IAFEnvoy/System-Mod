package com.iafenvoy.system.registry;

import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.data.card.CardData;
import com.iafenvoy.system.data.card.data.BindingCardData;
import com.iafenvoy.system.data.card.data.SelectionCardData;
import com.iafenvoy.system.data.card.data.TextCardData;
import com.iafenvoy.system.data.output.*;
import com.iafenvoy.system.data.result.QuestList;
import com.iafenvoy.system.data.result.QuestNotice;
import com.iafenvoy.system.data.result.ShopOrder;
import com.iafenvoy.system.data.result.SignInStatus;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Shared card codecs are owned by their data implementations; rendering is client-only.
 */
@SuppressWarnings("unused")
public final class SystemCardDataTypes {
    public static final DeferredRegister<MapCodec<? extends CardData>> REGISTRY = DeferredRegister.create(SystemResourceKeys.CARD_DATA_TYPE, SystemMod.MOD_ID);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<AnchorListOutput>> ANCHOR_LIST = REGISTRY.register("anchor_list", () -> AnchorListOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<SpaceOutput>> SPACE = REGISTRY.register("space", () -> SpaceOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<SpaceInventoryOutput>> SPACE_INVENTORY = REGISTRY.register("space_inventory", () -> SpaceInventoryOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<RewardChoiceOutput>> REWARD_CHOICE = REGISTRY.register("reward_choice", () -> RewardChoiceOutput.CODEC);

    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestPinOutput>> QUEST_PIN = REGISTRY.register("quest_pin", () -> QuestPinOutput.CODEC);

    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<TextCardData>> TEXT = REGISTRY.register("text", () -> TextCardData.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<ChatOutput>> CHAT = REGISTRY.register("chat", () -> ChatOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<WebSearchOutput>> WEB_SEARCH = REGISTRY.register("web_search", () -> WebSearchOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<KnowledgeAnswerOutput>> KNOWLEDGE_ANSWER = REGISTRY.register("knowledge_answer", () -> KnowledgeAnswerOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<SelectionCardData>> SELECTION = REGISTRY.register("selection", () -> SelectionCardData.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<BindingCardData>> BINDING = REGISTRY.register("binding", () -> BindingCardData.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<ShopOfferOutput>> SHOP_OFFER = REGISTRY.register("shop_offer", () -> ShopOfferOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<ShopCatalogOutput>> SHOP_CATALOG = REGISTRY.register("shop_catalog", () -> ShopCatalogOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<ShopQuoteOutput>> SHOP_QUOTE = REGISTRY.register("shop_quote", () -> ShopQuoteOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<PlayerSnapshotOutput>> PLAYER = REGISTRY.register("player", () -> PlayerSnapshotOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<ItemPageOutput>> ITEMS = REGISTRY.register("items", () -> ItemPageOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<WalletOutput>> WALLET = REGISTRY.register("wallet", () -> WalletOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<ItemInspectionOutput>> ITEM_INSPECTION = REGISTRY.register("item_inspection", () -> ItemInspectionOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<RepairQuoteOutput>> REPAIR_QUOTE = REGISTRY.register("repair_quote", () -> RepairQuoteOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<UpgradeQuoteOutput>> UPGRADE_QUOTE = REGISTRY.register("upgrade_quote", () -> UpgradeQuoteOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<SalvageQuoteOutput>> SALVAGE_QUOTE = REGISTRY.register("salvage_quote", () -> SalvageQuoteOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<SalvageReceiptOutput>> SALVAGE_RECEIPT = REGISTRY.register("salvage_receipt", () -> SalvageReceiptOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<SalvageHistoryOutput>> SALVAGE_HISTORY = REGISTRY.register("salvage_history", () -> SalvageHistoryOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<OnlineJobsOutput>> ONLINE_JOBS = REGISTRY.register("online_jobs", () -> OnlineJobsOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<ItemSourceOutput>> ITEM_SOURCES = REGISTRY.register("item_sources", () -> ItemSourceOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<StateOutput>> DELIVERY_STATE = REGISTRY.register("delivery_state", () -> StateOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<RewardOutput>> REWARD = REGISTRY.register("reward", () -> RewardOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<CreditReceiptOutput>> ENTITLEMENT = REGISTRY.register("entitlement", () -> CreditReceiptOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<PurchaseReceiptOutput>> PURCHASE = REGISTRY.register("purchase", () -> PurchaseReceiptOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestOutput>> QUEST = REGISTRY.register("quest", () -> QuestOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestGuideOutput>> QUEST_GUIDE = REGISTRY.register("quest_guide", () -> QuestGuideOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestClaimOutput>> CLAIM = REGISTRY.register("claim", () -> QuestClaimOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<SignInStatus>> SIGN_IN_STATUS = REGISTRY.register("sign_in_status", () -> SignInStatus.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<ShopOrder>> SHOP_ORDER = REGISTRY.register("shop_order", () -> ShopOrder.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<LotteryCatalogOutput>> LOTTERY_CATALOG = REGISTRY.register("lottery_catalog", () -> LotteryCatalogOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<LotteryPoolOutput>> LOTTERY_POOL = REGISTRY.register("lottery_pool", () -> LotteryPoolOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<LotteryHistoryOutput>> LOTTERY_HISTORY = REGISTRY.register("lottery_history", () -> LotteryHistoryOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<LotteryPrizeOutput>> LOTTERY_PRIZE = REGISTRY.register("lottery_prize", () -> LotteryPrizeOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestList>> QUEST_LIST = REGISTRY.register("quest_list", () -> QuestList.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestUnlockedOutput>> QUEST_UNLOCKED = REGISTRY.register("quest_unlocked", () -> QuestUnlockedOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestNotice>> QUEST_NOTICE = REGISTRY.register("quest_notice", () -> QuestNotice.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestStartupOutput>> QUEST_STARTUP = REGISTRY.register("quest_startup", () -> QuestStartupOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<StarterGiftOutput>> STARTER_GIFT = REGISTRY.register("starter_gift", () -> StarterGiftOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<QuestSubmitOutput>> QUEST_SUBMIT = REGISTRY.register("quest_submit", () -> QuestSubmitOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<AchievementsOutput>> ACHIEVEMENTS = REGISTRY.register("achievements", () -> AchievementsOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<RecordRewardsOutput>> RECORDS = REGISTRY.register("records", () -> RecordRewardsOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<CollectionOutput>> COLLECTION = REGISTRY.register("collection", () -> CollectionOutput.CODEC);
    public static final DeferredHolder<MapCodec<? extends CardData>, MapCodec<IntelOutput>> INTEL = REGISTRY.register("intel", () -> IntelOutput.CODEC);
}
