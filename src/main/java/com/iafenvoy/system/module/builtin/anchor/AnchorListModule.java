package com.iafenvoy.system.module.builtin.anchor;

import com.iafenvoy.assistant.AgentResult;
import com.iafenvoy.assistant.command.AgentCommand;
import com.iafenvoy.assistant.execution.ExecutionPolicy;
import com.iafenvoy.assistant.routing.DirectiveRouting;
import com.iafenvoy.assistant.routing.ModuleRouting;
import com.iafenvoy.assistant.routing.RoutingProfile;
import com.iafenvoy.assistant.tool.ToolRegistry;
import com.iafenvoy.system.agent.SystemResults;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.agent.module.AbstractAgentModule;
import com.iafenvoy.system.data.card.CardUpdate;
import com.iafenvoy.system.data.input.AnchorListInput;
import com.iafenvoy.system.data.output.AnchorListOutput;
import com.iafenvoy.system.module.builtin.BuiltinTools;

import java.util.List;

public final class AnchorListModule extends AbstractAgentModule<AnchorListInput> {
    public AnchorListModule(ToolRegistry.Tool<AnchorListInput, AnchorListOutput, ExecutionContext> query) {
        super(AnchorListInput.CODEC, "List my personal saved teleport anchors, exact IDs, unlocked capacity and cooldown without teleporting.",
                List.of(query), true, false, ExecutionPolicy.quick(0, 0));
    }

    @Override
    public ModuleRouting<AnchorListInput> routing() {
        return ModuleRouting.<AnchorListInput>defaults()
                .directive(DirectiveRouting.literal(AnchorListInput.INSTANCE, List.of("锚点", "传送锚点", "锚点列表", "传送锚点列表"), List.of("anchors", "teleport anchors", "waypoints", "saved waypoints"))).button(_ -> AnchorListInput.INSTANCE)
                .command(AgentCommand.literal(AnchorListInput.INSTANCE, "anchors", "锚点", "传送锚点列表"))
                .semantic(RoutingProfile.read(_ -> AnchorListInput.INSTANCE,
                        List.of("查看传送锚点", "我的锚点列表", "还有几个锚点位置"),
                        List.of("Show my teleport anchors", "List saved waypoints", "How many anchor slots do I have?")))
                .shortcut("system.ui.nav_anchor", AnchorListInput.INSTANCE);
    }

    @Override
    public AgentResult<CardUpdate> execute(ExecutionContext context, AnchorListInput input) throws Exception {
        return SystemResults.data("system.result.anchor_list", context.tool(BuiltinTools.ANCHOR_LIST, "anchors", input));
    }
}
