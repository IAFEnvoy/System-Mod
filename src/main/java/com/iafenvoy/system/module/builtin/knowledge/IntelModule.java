package com.iafenvoy.system.module.builtin.knowledge;

import com.iafenvoy.assistant.AgentResult;
import com.iafenvoy.assistant.command.AgentCommand;
import com.iafenvoy.assistant.execution.ExecutionPolicy;
import com.iafenvoy.assistant.routing.ModuleRouting;
import com.iafenvoy.system.agent.SystemResults;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.agent.module.AbstractAgentModule;
import com.iafenvoy.system.assistant.knowledge.IntelCatalog;
import com.iafenvoy.system.data.card.CardUpdate;
import com.iafenvoy.system.data.input.IntelQueryInput;

import java.util.List;

public final class IntelModule extends AbstractAgentModule<IntelQueryInput> {
    private final IntelCatalog catalog;

    public IntelModule(IntelCatalog catalog) {
        super(IntelQueryInput.CODEC, "Browse authorized data pack intel and local guides.", List.of(), true, false, ExecutionPolicy.quick(0, 0));
        this.catalog = catalog;
    }

    @Override
    public ModuleRouting<IntelQueryInput> routing() {
        return ModuleRouting.<IntelQueryInput>defaults()
                .button(a -> new IntelQueryInput(a.text("entry"), a.text("query"), a.number(0, "offset")))
                .command(AgentCommand.argument("[query]", text -> new IntelQueryInput("", text, 0), "intel", "情报"));
    }

    @Override
    public AgentResult<CardUpdate> execute(ExecutionContext context, IntelQueryInput input) {
        return SystemResults.data("system.ui.nav_intel", this.catalog.browse(context, input));
    }
}
