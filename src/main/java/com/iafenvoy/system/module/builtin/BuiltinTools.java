package com.iafenvoy.system.module.builtin;

import com.iafenvoy.assistant.search.SearchProvider;
import com.iafenvoy.assistant.tool.ToolRegistry;
import com.iafenvoy.system.data.input.*;
import com.iafenvoy.system.data.output.*;

import java.util.List;

/**
 * Stable typed keys shared by workflows and platform implementations; no game classes are referenced.
 */
public final class BuiltinTools {
    public static final ToolRegistry.Type<AnchorListInput, AnchorListOutput> ANCHOR_LIST = new ToolRegistry.Type<>("anchor.list", AnchorListInput.CODEC, AnchorListOutput.CODEC.codec());
    public static final ToolRegistry.Type<AnchorSaveInput, AnchorListOutput> ANCHOR_SAVE = new ToolRegistry.Type<>("anchor.save", AnchorSaveInput.CODEC, AnchorListOutput.CODEC.codec());
    public static final ToolRegistry.Type<AnchorDeleteInput, AnchorListOutput> ANCHOR_DELETE = new ToolRegistry.Type<>("anchor.delete", AnchorDeleteInput.CODEC, AnchorListOutput.CODEC.codec());
    public static final ToolRegistry.Type<AnchorRenameInput, AnchorListOutput> ANCHOR_RENAME = new ToolRegistry.Type<>("anchor.rename", AnchorRenameInput.CODEC, AnchorListOutput.CODEC.codec());
    public static final ToolRegistry.Type<AnchorTeleportInput, AnchorListOutput> ANCHOR_TELEPORT = new ToolRegistry.Type<>("anchor.teleport", AnchorTeleportInput.CODEC, AnchorListOutput.CODEC.codec());
    public static final ToolRegistry.Type<SpaceInput, SpaceOutput> SPACE_QUERY = new ToolRegistry.Type<>("space.query", SpaceInput.CODEC, SpaceOutput.CODEC.codec());
    public static final ToolRegistry.Type<SpaceTakeInput, SpaceOutput> SPACE_TAKE = new ToolRegistry.Type<>("space.take", SpaceTakeInput.CODEC, SpaceOutput.CODEC.codec());
    public static final ToolRegistry.Type<SpaceInventoryInput, SpaceInventoryOutput> SPACE_INVENTORY = new ToolRegistry.Type<>("space.inventory", SpaceInventoryInput.CODEC, SpaceInventoryOutput.CODEC.codec());
    public static final ToolRegistry.Type<SpaceDepositInput, SpaceInventoryOutput> SPACE_DEPOSIT = new ToolRegistry.Type<>("space.deposit", SpaceDepositInput.CODEC, SpaceInventoryOutput.CODEC.codec());
    public static final ToolRegistry.Type<RewardChoiceInput, RewardChoiceOutput> REWARD_CHOICE = new ToolRegistry.Type<>("reward.choose", RewardChoiceInput.CODEC, RewardChoiceOutput.CODEC.codec());
    public static final ToolRegistry.Type<BalanceInput, WalletOutput> BALANCE = new ToolRegistry.Type<>("economy.balance", BalanceInput.CODEC, WalletOutput.CODEC.codec());
    public static final ToolRegistry.Type<ItemInspectInput, ItemInspectionOutput> ITEM_INSPECT = new ToolRegistry.Type<>("game.item_inspect", ItemInspectInput.CODEC, ItemInspectionOutput.CODEC.codec());
    public static final ToolRegistry.Type<RepairQuoteInput, RepairQuoteOutput> REPAIR_QUOTE = new ToolRegistry.Type<>("game.repair.quote", RepairQuoteInput.CODEC, RepairQuoteOutput.CODEC.codec());
    public static final ToolRegistry.Type<RepairConfirmInput, ItemInspectionOutput> REPAIR_CONFIRM = new ToolRegistry.Type<>("game.repair.confirm", RepairConfirmInput.CODEC, ItemInspectionOutput.CODEC.codec());
    public static final ToolRegistry.Type<UpgradeQuoteInput, UpgradeQuoteOutput> UPGRADE_QUOTE = new ToolRegistry.Type<>("game.upgrade.quote", UpgradeQuoteInput.CODEC, UpgradeQuoteOutput.CODEC.codec());
    public static final ToolRegistry.Type<UpgradeConfirmInput, ItemInspectionOutput> UPGRADE_CONFIRM = new ToolRegistry.Type<>("game.upgrade.confirm", UpgradeConfirmInput.CODEC, ItemInspectionOutput.CODEC.codec());
    public static final ToolRegistry.Type<SalvageQuoteInput, SalvageQuoteOutput> SALVAGE_QUOTE = new ToolRegistry.Type<>("game.salvage.quote", SalvageQuoteInput.CODEC, SalvageQuoteOutput.CODEC.codec());
    public static final ToolRegistry.Type<SalvageConfirmInput, SalvageReceiptOutput> SALVAGE_CONFIRM = new ToolRegistry.Type<>("game.salvage.confirm", SalvageConfirmInput.CODEC, SalvageReceiptOutput.CODEC.codec());
    public static final ToolRegistry.Type<OnlineJobsInput, OnlineJobsOutput> ONLINE_JOBS = new ToolRegistry.Type<>("jobs.query", OnlineJobsInput.CODEC, OnlineJobsOutput.CODEC.codec());
    public static final ToolRegistry.Type<JobStartInput, OnlineJobsOutput> JOB_START = new ToolRegistry.Type<>("jobs.start", JobStartInput.CODEC, OnlineJobsOutput.CODEC.codec());
    public static final ToolRegistry.Type<JobClaimInput, RewardOutput> JOB_CLAIM = new ToolRegistry.Type<>("jobs.claim", JobClaimInput.CODEC, RewardOutput.CODEC.codec());
    public static final ToolRegistry.Type<JobCancelInput, OnlineJobsOutput> JOB_CANCEL = new ToolRegistry.Type<>("jobs.cancel", JobCancelInput.CODEC, OnlineJobsOutput.CODEC.codec());
    public static final ToolRegistry.Type<DatabaseQueryInput, DatabaseQueryOutput> DATABASE_QUERY = new ToolRegistry.Type<>("database.query", DatabaseQueryInput.CODEC, DatabaseQueryOutput.CODEC);
    public static final ToolRegistry.Type<SearchProvider.Request, SearchProvider.Response> WEB_SEARCH = new ToolRegistry.Type<>("web.search", SearchProvider.Request.MAP_CODEC, SearchProvider.Response.CODEC);
    public static final ToolRegistry.Type<SearchProvider.FetchRequest, SearchProvider.Page> WEB_FETCH = new ToolRegistry.Type<>("web.fetch", SearchProvider.FetchRequest.MAP_CODEC, SearchProvider.Page.CODEC);
    public static final ToolRegistry.Type<CommercePreviewInput, List<CommercePreviewOutput>> COMMERCE_PREVIEW = new ToolRegistry.Type<>("game.commerce.preview", CommercePreviewInput.CODEC, CommercePreviewOutput.CODEC.listOf());
    public static final ToolRegistry.Type<EmptyInput, PlayerSnapshotOutput> PLAYER = new ToolRegistry.Type<>("game.player", EmptyInput.CODEC, PlayerSnapshotOutput.CODEC.codec());
    public static final ToolRegistry.Type<ItemQueryInput, ItemPageOutput> ITEMS = new ToolRegistry.Type<>("game.items", ItemQueryInput.CODEC, ItemPageOutput.CODEC.codec());
    public static final ToolRegistry.Type<ItemSourceQueryInput, ItemSourceOutput> ITEM_SOURCES = new ToolRegistry.Type<>("game.item_sources", ItemSourceQueryInput.CODEC, ItemSourceOutput.CODEC.codec());
    public static final ToolRegistry.Type<EntitlementInput, StateOutput> DELIVER = new ToolRegistry.Type<>("game.deliver", EntitlementInput.CODEC, StateOutput.CODEC.codec());
    public static final ToolRegistry.Type<SignInCreditInput, RewardOutput> SIGN_IN_CREDIT = new ToolRegistry.Type<>("signin.credit", SignInCreditInput.CODEC, RewardOutput.CODEC.codec());
    public static final ToolRegistry.Type<RewardCreditInput, CreditReceiptOutput> REWARD_CREDIT = new ToolRegistry.Type<>("reward.credit", RewardCreditInput.CODEC, CreditReceiptOutput.CODEC.codec());
    public static final ToolRegistry.Type<FeatureInput, FeatureOutput> FEATURE_UNLOCK = new ToolRegistry.Type<>("feature.unlock", FeatureInput.CODEC, FeatureOutput.CODEC);
    public static final ToolRegistry.Type<ShopPurchaseInput, PurchaseReceiptOutput> SHOP_PURCHASE = new ToolRegistry.Type<>("game.shop.purchase", ShopPurchaseInput.CODEC, PurchaseReceiptOutput.CODEC.codec());
    public static final ToolRegistry.Type<LotteryDrawInput, PurchaseReceiptOutput> LOTTERY_DRAW = new ToolRegistry.Type<>("game.lottery.draw", LotteryDrawInput.CODEC, PurchaseReceiptOutput.CODEC.codec());
    public static final ToolRegistry.Type<QuestLifecycleInput, QuestOutput> QUEST_LIFECYCLE = new ToolRegistry.Type<>("quest.lifecycle", QuestLifecycleInput.CODEC, QuestOutput.CODEC.codec());
    public static final ToolRegistry.Type<QuestQueryInput, List<QuestBriefOutput>> QUEST_QUERY = new ToolRegistry.Type<>("quest.query", QuestQueryInput.CODEC, QuestBriefOutput.CODEC.listOf());
    public static final ToolRegistry.Type<QuestFindInput, List<QuestBriefOutput>> QUEST_FIND = new ToolRegistry.Type<>("quest.find", QuestFindInput.CODEC, QuestBriefOutput.CODEC.listOf());
    public static final ToolRegistry.Type<QuestGuideInput, QuestGuideOutput> QUEST_GUIDE = new ToolRegistry.Type<>("quest.guide", QuestGuideInput.CODEC, QuestGuideOutput.CODEC.codec());
    public static final ToolRegistry.Type<QuestDetailInput, QuestOutput> QUEST_DETAIL = new ToolRegistry.Type<>("quest.detail", QuestDetailInput.CODEC, QuestOutput.CODEC.codec());
    public static final ToolRegistry.Type<QuestClaimInput, QuestClaimOutput> QUEST_CLAIM = new ToolRegistry.Type<>("quest.claim", QuestClaimInput.CODEC, QuestClaimOutput.CODEC.codec());
    public static final ToolRegistry.Type<StarterGiftInput, StarterGiftOutput> STARTER_GIFT = new ToolRegistry.Type<>("quest.starter_gift", StarterGiftInput.CODEC, StarterGiftOutput.CODEC.codec());
    public static final ToolRegistry.Type<EmptyInput, StarterGiftOutput> STARTER_GIFTS = new ToolRegistry.Type<>("quest.starter_gifts", EmptyInput.CODEC, StarterGiftOutput.CODEC.codec());
    public static final ToolRegistry.Type<QuestSubmitInput, QuestSubmitOutput> QUEST_SUBMIT = new ToolRegistry.Type<>("quest.submit", QuestSubmitInput.CODEC, QuestSubmitOutput.CODEC.codec());
    public static final ToolRegistry.Type<RecordQueryInput, RecordRewardsOutput> RECORD_QUERY = new ToolRegistry.Type<>("progress.records", RecordQueryInput.CODEC, RecordRewardsOutput.CODEC.codec());
    public static final ToolRegistry.Type<RecordClaimInput, RecordRewardsOutput> RECORD_CLAIM = new ToolRegistry.Type<>("progress.claim", RecordClaimInput.CODEC, RecordRewardsOutput.CODEC.codec());
    public static final ToolRegistry.Type<CollectionQueryInput, CollectionOutput> COLLECTION_QUERY = new ToolRegistry.Type<>("collection.query", CollectionQueryInput.CODEC, CollectionOutput.CODEC.codec());
    public static final ToolRegistry.Type<CollectionRegisterInput, CollectionOutput> COLLECTION_REGISTER = new ToolRegistry.Type<>("collection.register", CollectionRegisterInput.CODEC, CollectionOutput.CODEC.codec());

    public static final ToolRegistry.Type<AchievementQueryInput, AchievementsOutput> ACHIEVEMENTS = new ToolRegistry.Type<>("progress.achievements", AchievementQueryInput.CODEC, AchievementsOutput.CODEC.codec());

    private BuiltinTools() {
    }
}
