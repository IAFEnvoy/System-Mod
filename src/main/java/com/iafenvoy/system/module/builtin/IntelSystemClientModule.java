package com.iafenvoy.system.module.builtin;

import com.iafenvoy.system.assistant.AssistantClient;
import com.iafenvoy.system.data.input.IntelQueryInput;
import com.iafenvoy.system.module.client.ClientModule;
import com.iafenvoy.system.module.client.ClientModuleContext;

public final class IntelSystemClientModule implements ClientModule {
    @Override
    public void register(ClientModuleContext module) {
        module.workspace("intel", "nav_intel", workspace -> {
            workspace.input("intel_query", "system.intel.search_placeholder", "intel_search");
            workspace.click("nav_intel", () -> {
                workspace.show("intel");
                AssistantClient.send(new IntelQueryInput("", "", 0), "");
            });
            workspace.click("intel_search", () -> AssistantClient.send(new IntelQueryInput("", workspace.query("intel_query"), 0), ""));
        });
    }
}
