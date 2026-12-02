package com.iafenvoy.system.module.builtin.jobs;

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
import com.iafenvoy.system.data.input.OnlineJobsInput;
import com.iafenvoy.system.data.output.OnlineJobsOutput;
import com.iafenvoy.system.module.builtin.BuiltinTools;

import java.util.List;

public final class OnlineJobsModule extends AbstractAgentModule<OnlineJobsInput> {
    public OnlineJobsModule(ToolRegistry.Tool<OnlineJobsInput, OnlineJobsOutput, ExecutionContext> query) {
        super(OnlineJobsInput.CODEC, "Browse online gathering/production jobs and current progress.", List.of(query), true, false, ExecutionPolicy.quick(1, 0));
    }

    @Override
    public ModuleRouting<OnlineJobsInput> routing() {
        return ModuleRouting.<OnlineJobsInput>defaults()
                .directive(DirectiveRouting.literal(new OnlineJobsInput(0), List.of("作业", "挂机作业", "作业队列", "在线生产", "采集进度"), List.of("jobs", "online jobs", "job queue", "production progress", "gathering jobs"))).button(a -> new OnlineJobsInput(a.number(0, "offset")))
                .command(AgentCommand.literal(new OnlineJobsInput(0), "jobs", "作业"))
                .semantic(RoutingProfile.read(_ -> new OnlineJobsInput(0), List.of("查看挂机作业", "当前采集进度", "有哪些在线生产项目"),
                                List.of("Show online jobs", "Check my production progress", "List available gathering jobs"))
                        .choice("system.action.job_refresh"));
    }

    @Override
    public AgentResult<CardUpdate> execute(ExecutionContext context, OnlineJobsInput input) throws Exception {
        return SystemResults.data("system.result.online_jobs", context.tool(BuiltinTools.ONLINE_JOBS, "jobs", input));
    }
}
