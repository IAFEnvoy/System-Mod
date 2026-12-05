package com.iafenvoy.system.module.builtin.workshop;

import com.iafenvoy.assistant.AgentResult;
import com.iafenvoy.assistant.command.AgentCommand;
import com.iafenvoy.assistant.execution.ExecutionPolicy;
import com.iafenvoy.assistant.routing.ModuleRouting;
import com.iafenvoy.assistant.routing.RoutingProfile;
import com.iafenvoy.assistant.tool.ToolRegistry;
import com.iafenvoy.system.agent.SystemResults;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.agent.module.AbstractAgentModule;
import com.iafenvoy.system.data.card.CardUpdate;
import com.iafenvoy.system.data.input.UpgradeQuoteInput;
import com.iafenvoy.system.data.output.UpgradeQuoteOutput;
import com.iafenvoy.system.module.builtin.BuiltinTools;

import java.util.List;

public final class UpgradeQuoteModule extends AbstractAgentModule<UpgradeQuoteInput> {
    public UpgradeQuoteModule(ToolRegistry.Tool<UpgradeQuoteInput, UpgradeQuoteOutput, ExecutionContext> tool) {
        super(UpgradeQuoteInput.CODEC, "Quote an upgrade of the held equipment.", List.of(tool), true, false, ExecutionPolicy.quick(0, 0));
    }

    @Override
    public ModuleRouting<UpgradeQuoteInput> routing() {
        return ModuleRouting.<UpgradeQuoteInput>defaults().button(_ -> UpgradeQuoteInput.INSTANCE)
                .command(AgentCommand.literal(UpgradeQuoteInput.INSTANCE, "upgrade", "强化"))
                .semantic(RoutingProfile.read(_ -> UpgradeQuoteInput.INSTANCE,
                                List.of("强化主手装备", "这个装备升级要多少钱"), List.of("Upgrade my held equipment", "How much is the next equipment upgrade?"))
                        .choice("system.action.upgrade_quote"));
    }

    @Override
    public AgentResult<CardUpdate> execute(ExecutionContext context, UpgradeQuoteInput input) throws Exception {
        return SystemResults.data("system.workshop.upgrade", context.tool(BuiltinTools.UPGRADE_QUOTE, "quote", input));
    }
}
