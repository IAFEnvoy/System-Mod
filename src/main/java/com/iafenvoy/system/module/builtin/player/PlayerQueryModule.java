package com.iafenvoy.system.module.builtin.player;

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
import com.iafenvoy.system.data.input.EmptyInput;
import com.iafenvoy.system.data.input.PlayerQueryInput;
import com.iafenvoy.system.data.output.PlayerSnapshotOutput;
import com.iafenvoy.system.module.builtin.BuiltinTools;

import java.util.List;

/**
 * Reads the current player snapshot through the registered game adapter.
 */
public final class PlayerQueryModule extends AbstractAgentModule<PlayerQueryInput> {
    public PlayerQueryModule(ToolRegistry.Tool<EmptyInput, PlayerSnapshotOutput, ExecutionContext> player) {
        super(PlayerQueryInput.CODEC, "Read my own current health, experience, dimension and standard player information.", List.of(player), true, false, ExecutionPolicy.quick(2, 0));
    }

    @Override
    public ModuleRouting<PlayerQueryInput> routing() {
        return ModuleRouting.<PlayerQueryInput>defaults()
                .directive(DirectiveRouting.literal(PlayerQueryInput.INSTANCE, List.of("状态", "玩家状态", "宿主状态", "血量", "生命值", "等级", "经验", "坐标", "位置", "维度"), List.of("player status", "stats", "status", "health", "level", "experience", "coordinates", "location", "dimension")))
                .button(_ -> PlayerQueryInput.INSTANCE)
                .command(AgentCommand.literal(PlayerQueryInput.INSTANCE, "player", "状态", "玩家"))
                .semantic(RoutingProfile.read(text -> PlayerQueryInput.INSTANCE,
                        List.of("查一下我的状态", "看看我当前的血量和等级", "我现在在哪个维度", "检测宿主状态", "查看我的血量", "查看我的等级", "查看我的位置", "查看血量", "查看维度"),
                        List.of("Show my current status", "Check my health and level", "Which dimension am I in?", "Scan my player stats", "Show my health", "Check my level", "Show my location", "Show health", "Show dimension")))
                .shortcut("system.action.view_player", PlayerQueryInput.INSTANCE);
    }

    @Override
    public AgentResult<CardUpdate> execute(ExecutionContext context, PlayerQueryInput input) throws Exception {
        return SystemResults.data("system.result.player", context.tool(BuiltinTools.PLAYER, "player", EmptyInput.INSTANCE));
    }
}
