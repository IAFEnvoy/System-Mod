package com.iafenvoy.system.network;

import com.iafenvoy.system.config.file.WorldPanelConfig;
import com.iafenvoy.system.data.WorldPanelSnapshot;
import com.iafenvoy.system.network.payload.WorldPanelC2SPayload;
import com.iafenvoy.system.network.payload.WorldPanelPolicyS2CPayload;
import com.iafenvoy.system.network.payload.WorldPanelS2CPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.*;

/** Publishes a player's opt-in text projection to nearby observers from the server thread. */
@EventBusSubscriber
public final class ServerWorldPanels {
    private static final Map<UUID, Share> SHARES = new HashMap<>();
    private static boolean allowed;

    private ServerWorldPanels() {
    }

    private static final class Share {
        private final Set<UUID> viewers = new HashSet<>();
        private WorldPanelSnapshot pending = WorldPanelSnapshot.EMPTY;
        private WorldPanelSnapshot published = WorldPanelSnapshot.EMPTY;
        private int lastUpdate;
    }

    public static void receive(WorldPanelC2SPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !WorldPanelConfig.ALLOW_PUBLIC.get()) return;
        MinecraftServer server = player.level().getServer();
        if (server.getPlayerList().getPlayer(player.getUUID()) != player) return;
        if (payload.snapshot().isEmpty()) {
            remove(server, player.getUUID());
            return;
        }
        Share share = SHARES.computeIfAbsent(player.getUUID(), _ -> new Share());
        share.pending = payload.snapshot();
        share.lastUpdate = server.getTickCount();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            player.connection.send(new WorldPanelPolicyS2CPayload(WorldPanelConfig.ALLOW_PUBLIC.get()));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            remove(player.level().getServer(), player.getUUID());
            SHARES.values().forEach(share -> share.viewers.remove(player.getUUID()));
        }
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            remove(player.level().getServer(), player.getUUID());
            SHARES.values().forEach(share -> share.viewers.remove(player.getUUID()));
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        boolean policy = WorldPanelConfig.ALLOW_PUBLIC.get();
        if (policy != allowed) {
            allowed = policy;
            if (!allowed) SHARES.clear();
            WorldPanelPolicyS2CPayload packet = new WorldPanelPolicyS2CPayload(policy);
            server.getPlayerList().getPlayers().forEach(player -> player.connection.send(packet));
        }
        if (!allowed || server.getTickCount() % 5 != 0) return;
        Iterator<Map.Entry<UUID, Share>> iterator = SHARES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Share> entry = iterator.next();
            Share share = entry.getValue();
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            if (owner == null || server.getTickCount() - share.lastUpdate > 100) {
                clearViewers(server, entry.getKey(), share.viewers);
                iterator.remove();
            } else publish(server, owner, share);
        }
    }

    private static void publish(MinecraftServer server, ServerPlayer owner, Share share) {
        Set<UUID> next = new HashSet<>();
        WorldPanelS2CPayload update = new WorldPanelS2CPayload(owner.getUUID(), share.pending);
        boolean changed = !share.pending.equals(share.published);
        for (ServerPlayer viewer : owner.level().players()) {
            if (viewer == owner || owner.distanceToSqr(viewer) > WorldPanelSnapshot.RANGE * WorldPanelSnapshot.RANGE
                    || !owner.broadcastToPlayer(viewer) || owner.isInvisibleTo(viewer)) continue;
            next.add(viewer.getUUID());
            if (changed || !share.viewers.contains(viewer.getUUID())) viewer.connection.send(update);
        }
        share.viewers.removeAll(next);
        clearViewers(server, owner.getUUID(), share.viewers);
        share.viewers.clear();
        share.viewers.addAll(next);
        share.published = share.pending;
    }

    private static void clearViewers(MinecraftServer server, UUID owner, Set<UUID> viewers) {
        WorldPanelS2CPayload clear = new WorldPanelS2CPayload(owner, WorldPanelSnapshot.EMPTY);
        for (UUID id : viewers) {
            ServerPlayer viewer = server.getPlayerList().getPlayer(id);
            if (viewer != null) viewer.connection.send(clear);
        }
    }

    private static void remove(MinecraftServer server, UUID owner) {
        Share share = SHARES.remove(owner);
        if (share != null) clearViewers(server, owner, share.viewers);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        SHARES.clear();
        allowed = false;
    }
}
