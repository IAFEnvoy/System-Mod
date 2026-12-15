package com.iafenvoy.system.screen.menu;

import com.iafenvoy.assistant.storage.AgentStore;
import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.api.CardSlots;
import com.iafenvoy.system.assistant.AssistantServer;
import com.iafenvoy.system.assistant.ServerCards;
import com.iafenvoy.system.data.output.SpaceOutput;
import com.iafenvoy.system.data.store.PlayerData;
import com.iafenvoy.system.module.ModuleData;
import com.iafenvoy.system.module.builtin.SpaceSystemModule;
import com.iafenvoy.system.module.builtin.storage.SpaceDataStorage;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

/**
 * The manually managed slots displayed on the system-space card.
 */
public final class SpaceCardInventory extends SimpleContainer {
    private final AssistantServer server;
    private final ServerPlayer owner;
    private final UUID playerId;
    private final long incarnation;
    private final AgentStore<PlayerData> store;
    private boolean loaded;

    private SpaceCardInventory(AssistantServer server, ServerPlayer player) {
        super(SpaceDataStorage.MANUAL_SLOT_COUNT);
        this.server = server;
        this.owner = player;
        this.playerId = player.getUUID();
        this.incarnation = server.engine().incarnation(this.playerId);
        this.store = server.engine().playerStore(this.playerId, this.incarnation);
    }

    public static void register() {
        CardSlots.register(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "space"), SpaceOutput.class, player -> {
            AssistantServer server = AssistantServer.get(player.level().getServer());
            if (server == null) return null;
            SpaceCardInventory inventory = new SpaceCardInventory(server, player);
            inventory.loadIfReady();
            return inventory;
        }, true);
    }

    @Override
    public boolean stillValid(@NonNull Player player) {
        return player == this.owner && this.loaded && this.enabled();
    }

    void loadIfReady() {
        if (this.loaded || !this.enabled()) return;
        this.store.readLoaded(this.playerId, data -> ModuleData.get(data, SpaceSystemModule.STORAGE).manualItems())
                .ifPresent(items -> {
                    for (int slot = 0; slot < items.size(); slot++) this.setItem(slot, items.get(slot));
                    this.loaded = true;
                });
    }

    private boolean enabled() {
        return this.server.engine().current(this.playerId, this.incarnation)
                && this.server.engine().moduleEnabled(this.playerId, SpaceSystemModule.ID);
    }

    boolean active() {
        return this.stillValid(this.owner) && ServerCards.hasType(this.playerId, SpaceOutput.class);
    }

    boolean click(Runnable action) {
        // Acquire the player transaction before changing any slot, inventory stack, or cursor stack.
        boolean[] handled = {false};
        boolean changed = this.store.updateLoaded(this.playerId, data -> {
            SpaceDataStorage space = ModuleData.get(data, SpaceSystemModule.STORAGE);
            action.run();
            handled[0] = true;
            return space.setManualItems(this.getItems());
        });
        if (changed) this.server.moduleManager().flush(this.playerId);
        return handled[0];
    }
}
