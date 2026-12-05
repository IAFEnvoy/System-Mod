package com.iafenvoy.system.module.builtin.workshop;

import com.iafenvoy.assistant.AgentResult;
import com.iafenvoy.assistant.execution.ExecutionPolicy;
import com.iafenvoy.assistant.routing.ModuleRouting;
import com.iafenvoy.assistant.tool.ToolRegistry;
import com.iafenvoy.system.agent.SystemResults;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.agent.module.AbstractAgentModule;
import com.iafenvoy.system.data.card.CardUpdate;
import com.iafenvoy.system.data.input.UpgradeConfirmInput;
import com.iafenvoy.system.data.output.ItemInspectionOutput;
import com.iafenvoy.system.module.builtin.BuiltinTools;

import java.util.List;

public final class UpgradeConfirmModule extends AbstractAgentModule<UpgradeConfirmInput> {
    public UpgradeConfirmModule(ToolRegistry.Tool<UpgradeConfirmInput, ItemInspectionOutput, ExecutionContext> tool) {
        super(UpgradeConfirmInput.CODEC, "Apply the player's confirmed equipment upgrade quote.", List.of(tool), true, false, ExecutionPolicy.quick(0, 1));
    }

    @Override
    public ModuleRouting<UpgradeConfirmInput> routing() {
        return ModuleRouting.<UpgradeConfirmInput>defaults().button(a -> new UpgradeConfirmInput(a.required("quote"))).structuredOnly();
    }

    @Override
    public AgentResult<CardUpdate> execute(ExecutionContext context, UpgradeConfirmInput input) throws Exception {
        context.requirePlayerAction(input);
        return SystemResults.data("system.result.upgraded", context.tool(BuiltinTools.UPGRADE_CONFIRM, "confirm", input));
    }
}
