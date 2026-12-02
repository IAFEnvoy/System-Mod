package com.iafenvoy.system.module.builtin.quest;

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
import com.iafenvoy.system.data.input.QuestGuideInput;
import com.iafenvoy.system.data.output.QuestGuideOutput;
import com.iafenvoy.system.module.builtin.BuiltinTools;

import java.util.List;

/**
 * Deterministic local source retrieval; uncertain natural-language intent still uses the normal router.
 */
public final class QuestGuideModule extends AbstractAgentModule<QuestGuideInput> {
    public QuestGuideModule(ToolRegistry.Tool<QuestGuideInput, QuestGuideOutput, ExecutionContext> search) {
        super(QuestGuideInput.CODEC, "Search authorized local instruction/manual text from enabled quest sources by topic or question. Each source decides which explanatory tasks are eligible. Returns authorized source passages and originals, not invented instructions. Does not complete quests or claim rewards. Use this for pack guidance, not active quest progress or web research.",
                List.of(search), true, false, ExecutionPolicy.quick(2, 0));
    }

    @Override
    public ModuleRouting<QuestGuideInput> routing() {
        return ModuleRouting.<QuestGuideInput>defaults()
                .directive(DirectiveRouting.query(QuestGuideInput.CODEC, QuestGuideInput::new, List.of("说明书", "本地指南", "任务说明书", "整合包指南"), List.of("manual", "local manual", "quest guide", "modpack guide")))
                .button(a -> new QuestGuideInput(a.required("query")))
                .command(AgentCommand.argument("<query>", QuestGuideInput::new, "guide", "说明书", "查说明"))
                .semantic(RoutingProfile.read(QuestGuideInput::new,
                                List.of("查一下说明书", "搜索任务里的说明", "查找整合包指南", "说明书里灵力怎么恢复", "在本地指南里查找机器使用方法"),
                                List.of("Search the local manual", "Find instructions in the quest book", "Look up modpack guidance", "How do I restore energy according to the guide?"))
                        .choice("system.action.view_guide"));
    }

    @Override
    public AgentResult<CardUpdate> execute(ExecutionContext context, QuestGuideInput input) throws Exception {
        return SystemResults.data("system.result.quest_guide", context.tool(BuiltinTools.QUEST_GUIDE, "guide", input));
    }
}
