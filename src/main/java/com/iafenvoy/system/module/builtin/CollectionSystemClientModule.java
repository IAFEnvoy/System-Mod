package com.iafenvoy.system.module.builtin;

import com.iafenvoy.assistant.command.AgentCommand;
import com.iafenvoy.system.assistant.AssistantClient;
import com.iafenvoy.system.data.input.CollectionQueryInput;
import com.iafenvoy.system.module.client.ClientModule;
import com.iafenvoy.system.module.client.ClientModuleContext;

import java.util.Optional;

/**
 * The server owns collection definitions; the client only provides the paired navigation entry.
 */
public final class CollectionSystemClientModule implements ClientModule {
    @Override
    public void register(ClientModuleContext module) {
        AgentCommand search = AgentCommand.argument("[query]", CollectionSystemClientModule::search, "collection_search", "查图鉴");
        search.names().forEach(name -> module.command(search.node().apply(name)));
        module.workspace("collection", "nav_collection", workspace -> {
            workspace.input("collection_query", "system.collection.search_placeholder", "collection_search");
            workspace.click("nav_collection", () -> {
                workspace.show("collection");
                AssistantClient.send(new CollectionQueryInput("", 0), "");
            });
            workspace.click("collection_search", () -> AssistantClient.send(search(workspace.query("collection_query")), ""));
        });
    }

    private static CollectionQueryInput search(String query) {
        return new CollectionQueryInput("", 0, query, false, Optional.empty());
    }
}
