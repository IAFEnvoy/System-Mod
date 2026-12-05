package com.iafenvoy.system.module.builtin;

import com.iafenvoy.assistant.module.AgentModule;
import com.iafenvoy.assistant.tool.ToolRegistry;
import com.iafenvoy.saturn.data.cost.Cost;
import com.iafenvoy.saturn.util.codec.RegistryCodecs;
import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.assistant.tool.workshop.RepairConfirmTool;
import com.iafenvoy.system.assistant.tool.workshop.RepairQuoteTool;
import com.iafenvoy.system.assistant.workshop.Salvage;
import com.iafenvoy.system.assistant.workshop.Workshop;
import com.iafenvoy.system.command.WorkshopCommands;
import com.iafenvoy.system.data.card.CardUpdate;
import com.iafenvoy.system.data.catalog.SalvageRule;
import com.iafenvoy.system.data.catalog.UpgradeRule;
import com.iafenvoy.system.data.catalog.RepairRule;
import com.iafenvoy.system.data.input.SalvageConfirmInput;
import com.iafenvoy.system.data.input.SalvageQuoteInput;
import com.iafenvoy.system.data.input.UpgradeQuoteInput;
import com.iafenvoy.system.data.output.SalvageQuoteOutput;
import com.iafenvoy.system.data.output.SalvageReceiptOutput;
import com.iafenvoy.system.data.output.UpgradeQuoteOutput;
import com.iafenvoy.system.module.*;
import com.iafenvoy.system.module.builtin.storage.WorkshopDataStorage;
import com.iafenvoy.system.module.builtin.workshop.*;
import com.iafenvoy.system.registry.SystemResourceKeys;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.List;
import java.util.Optional;

public record WorkshopSystemModule(Optional<List<Cost>> costs,
                                   List<Either<ResourceKey<SalvageRule>, TagKey<SalvageRule>>> salvage,
                                   List<Either<ResourceKey<UpgradeRule>, TagKey<UpgradeRule>>> upgrades,
                                   Optional<List<Either<ResourceKey<RepairRule>, TagKey<RepairRule>>>> repairs) implements CatalogModule<SalvageRule> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "workshop");
    public static final ModuleStorage<WorkshopDataStorage> STORAGE = new ModuleStorage<>(ID, ID, WorkshopDataStorage.class, WorkshopDataStorage.CODEC, WorkshopDataStorage::new);
    public static final MapCodec<WorkshopSystemModule> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Cost.CODEC.listOf().optionalFieldOf("costs").forGetter(WorkshopSystemModule::costs),
            RegistryCodecs.keyOrTagList(SystemResourceKeys.SALVAGE_RULE).optionalFieldOf("salvage", List.of()).forGetter(WorkshopSystemModule::salvage),
            RegistryCodecs.keyOrTagList(SystemResourceKeys.UPGRADE_RULE).optionalFieldOf("upgrades", List.of()).forGetter(WorkshopSystemModule::upgrades),
            RegistryCodecs.keyOrTagList(SystemResourceKeys.REPAIR_RULE).optionalFieldOf("repairs").forGetter(WorkshopSystemModule::repairs)
    ).apply(i, WorkshopSystemModule::new));

    public WorkshopSystemModule {
        costs = costs.map(List::copyOf);
        salvage = List.copyOf(salvage);
        upgrades = List.copyOf(upgrades);
        repairs = repairs.map(List::copyOf);
    }

    public boolean allowsUpgrade(RegistryAccess registries, Identifier id) {
        return RegistryCodecs.matchesKeys(this.upgrades, registries.lookupOrThrow(SystemResourceKeys.UPGRADE_RULE), id);
    }

    @Override
    public ResourceKey<Registry<SalvageRule>> catalog() {
        return SystemResourceKeys.SALVAGE_RULE;
    }

    @Override
    public Optional<List<Either<ResourceKey<SalvageRule>, TagKey<SalvageRule>>>> options() {
        return Optional.of(this.salvage);
    }

    @Override
    public List<ModuleStorage<?>> storages() {
        return List.of(STORAGE);
    }

    @Override
    public void serverCommands(LiteralArgumentBuilder<CommandSourceStack> root) {
        WorkshopCommands.register(root);
    }

    @Override
    public MapCodec<WorkshopSystemModule> codec() {
        return CODEC;
    }

    private Workshop service(ModuleContext context) {
        return context.sharedRuntime(Workshop.class, () -> new Workshop(context.engine(), context.get(ContextTypes.GAME), this.salvage(context)));
    }

    private Salvage salvage(ModuleContext context) {
        return context.sharedRuntime(Salvage.class, () -> new Salvage(context.engine(), context.get(ContextTypes.GAME)));
    }

    @Override
    public PlayerModule runtime(ModuleContext context) {
        return this.service(context);
    }

    @Override
    public List<AgentModule<?, ExecutionContext, CardUpdate>> workflows(ModuleContext context) {
        Workshop workshop = this.service(context);
        Salvage salvage = this.salvage(context);
        ToolRegistry.Tool<SalvageQuoteInput, SalvageQuoteOutput, ExecutionContext> quote = context.tool(BuiltinTools.SALVAGE_QUOTE,
                () -> new ToolRegistry.Tool<SalvageQuoteInput, SalvageQuoteOutput, ExecutionContext>(BuiltinTools.SALVAGE_QUOTE, false, true, false, (execution, _) -> salvage.quote(execution, context.id(), this))
                        .forReasoning("Quote salvaging my single main-hand item. This only shows exact outputs; the player must click confirm to destroy it."));
        ToolRegistry.Tool<SalvageConfirmInput, SalvageReceiptOutput, ExecutionContext> confirm = context.tool(BuiltinTools.SALVAGE_CONFIRM,
                () -> new ToolRegistry.Tool<>(BuiltinTools.SALVAGE_CONFIRM, true, true, false, salvage::confirm));
        return List.of(new RepairQuoteModule(new RepairQuoteTool(workshop, context.id(), this).tool()),
                new RepairConfirmModule(new RepairConfirmTool(workshop).tool()), new SalvageQuoteModule(quote),
                new SalvageConfirmModule(confirm), new SalvageCancelModule(salvage), new SalvageHistoryModule(salvage),
                new UpgradeQuoteModule(new ToolRegistry.Tool<UpgradeQuoteInput, UpgradeQuoteOutput, ExecutionContext>(BuiltinTools.UPGRADE_QUOTE, false, true, false,
                        (execution, _) -> workshop.quoteUpgrade(execution, context.id(), this))
                        .forReasoning("Quote the next deterministic upgrade of held equipment. The player must confirm payment.")),
                new UpgradeConfirmModule(new ToolRegistry.Tool<>(BuiltinTools.UPGRADE_CONFIRM, true, true, false,
                        (execution, input) -> workshop.confirmUpgrade(execution, input.quote()))));
    }
}
