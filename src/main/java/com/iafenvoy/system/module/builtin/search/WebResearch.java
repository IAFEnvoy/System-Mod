package com.iafenvoy.system.module.builtin.search;

import com.iafenvoy.assistant.AgentResult;
import com.iafenvoy.assistant.model.ModelClient;
import com.iafenvoy.assistant.search.SearchProvider;
import com.iafenvoy.assistant.search.SearchResearch;
import com.iafenvoy.assistant.tool.ToolContext;
import com.iafenvoy.saturn.runtime.resulting.Failure;
import com.iafenvoy.system.agent.AgentFailure;
import com.iafenvoy.system.agent.SystemResults;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.agent.react.SystemReAct;
import com.iafenvoy.system.data.card.CardUpdate;
import com.iafenvoy.system.data.output.WebSearchOutput;
import com.iafenvoy.system.data.prompt.SystemPrompts;
import com.iafenvoy.system.module.builtin.BuiltinTools;
import com.mojang.serialization.Codec;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Supplies System prompts, authorized tool scope and result cards to the shared search workflow.
 */
public final class WebResearch {
    private WebResearch() {
    }

    public static AgentResult<CardUpdate> nativeAnswer(ExecutionContext context, String question) throws Exception {
        return result(SearchResearch.nativeAnswer(() -> context.model(context.prompt(SystemPrompts.WEB_SEARCH_NATIVE),
                        Codec.STRING.fieldOf("question"), question, List.of(), ModelClient.Options.WEB_SEARCH, value -> value),
                () -> context.requireExternalTools(BuiltinTools.WEB_SEARCH, BuiltinTools.WEB_FETCH)));
    }

    public static AgentResult<CardUpdate> answer(ExecutionContext context, String question) throws Exception {
        context.requireExternalTools(BuiltinTools.WEB_SEARCH, BuiltinTools.WEB_FETCH);
        ToolContext<ExecutionContext> tools = context.tools(BuiltinTools.WEB_SEARCH, BuiltinTools.WEB_FETCH);
        Set<Failure> recoverable = new HashSet<>(SystemReAct.MODEL_FAILURES);
        recoverable.addAll(Set.of(AgentFailure.SEARCH_INVALID_REQUEST, AgentFailure.SEARCH_TIMEOUT, AgentFailure.SEARCH_UNAVAILABLE,
                AgentFailure.SEARCH_HTTP_ERROR, AgentFailure.SEARCH_INVALID_RESPONSE));
        return result(SearchResearch.answer(context,
                context.prompt(SystemPrompts.WEB_SEARCH) + "\n\n" + context.prompt(SystemPrompts.TOOL_CALL), question,
                new SearchResearch.Access() {
                    @Override
                    public SearchProvider.Response search(SearchProvider.Request request) throws Exception {
                        return tools.call(BuiltinTools.WEB_SEARCH, request);
                    }

                    @Override
                    public SearchProvider.Page fetch(SearchProvider.FetchRequest request) throws Exception {
                        return tools.call(BuiltinTools.WEB_FETCH, request);
                    }
                }, () -> {
                    tools.check();
                    context.requireExternalTools(BuiltinTools.WEB_SEARCH, BuiltinTools.WEB_FETCH);
                }, AgentFailure.ITERATION_LIMIT, error -> SystemReAct.recoverableFailure(error, recoverable), SystemReAct::terminalFailure));
    }

    private static AgentResult<CardUpdate> result(SearchResearch.Result result) {
        return SystemResults.data("system.result.web_search", new WebSearchOutput(result.answer(), result.sources(), result.incomplete()));
    }
}
