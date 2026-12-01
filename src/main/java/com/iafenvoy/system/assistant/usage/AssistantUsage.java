package com.iafenvoy.system.assistant.usage;

import com.iafenvoy.assistant.search.SearchGateway;
import com.iafenvoy.system.agent.AgentException;
import com.iafenvoy.system.agent.AgentFailure;
import com.iafenvoy.system.agent.execution.AgentEngine;
import com.iafenvoy.system.agent.model.ModelClient;
import com.iafenvoy.system.config.file.SearchPricingConfig;
import com.iafenvoy.system.data.usage.TokenUsageSnapshot;
import com.iafenvoy.system.network.ServerNetworkHandler;
import com.iafenvoy.system.network.payload.TokenUsageRequestC2SPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * World usage queries and accounting; model workers enqueue records and the server thread updates SavedData.
 */
public final class AssistantUsage {
    private final TokenUsageData tokenUsage;
    private final Queue<UsageRecord> pendingUsage = new ConcurrentLinkedQueue<>();
    private final Queue<SearchRecord> pendingSearch = new ConcurrentLinkedQueue<>();
    private final Map<UUID, String> usageNames = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastUsageRequest = new HashMap<>();

    public AssistantUsage(MinecraftServer server, AgentEngine engine, SearchGateway search) {
        this.tokenUsage = server.getDataStorage().computeIfAbsent(TokenUsageData.TYPE);
        engine.onModelUsage((player, usage, successful, time) -> this.pendingUsage.add(new UsageRecord(
                player, this.usageNames.getOrDefault(player, player.toString()), usage, successful, time)));
        search.onUsage((player, operation) -> {
            boolean fetch = operation == SearchGateway.Operation.FETCH;
            long price = SearchPricingConfig.INSTANCE.get().nanoYuan(fetch);
            return usage -> this.pendingSearch.add(new SearchRecord(player, this.usageNames.getOrDefault(player, player.toString()),
                    fetch, usage.successful(), usage.billable(), usage.unknown(), usage.billable() ? price : 0, usage.time()));
        });
    }

    private record UsageRecord(UUID player, String name, ModelClient.Usage usage, boolean successful, long time) {
    }

    private record SearchRecord(UUID player, String name, boolean fetch, boolean successful, boolean billable,
                                boolean unknown, long nanoYuan, long time) {
    }

    public void rememberPlayer(ServerPlayer player) {
        String name = player.getGameProfile().name();
        this.usageNames.put(player.getUUID(), name);
        this.tokenUsage.rename(player.getUUID(), name);
    }

    public void drain() {
        // Model workers enqueue immutable records; only the server thread mutates and dirties SavedData.
        UsageRecord record;
        while ((record = this.pendingUsage.poll()) != null)
            this.tokenUsage.record(record.player(), this.usageNames.getOrDefault(record.player(), record.name()), record.usage(), record.successful(), record.time());
        SearchRecord search;
        while ((search = this.pendingSearch.poll()) != null)
            this.tokenUsage.recordSearch(search.player(), this.usageNames.getOrDefault(search.player(), search.name()), search.fetch(),
                    search.successful(), search.billable(), search.unknown(), search.nanoYuan(), search.time());
    }

    private TokenUsageSnapshot usageSnapshot(ServerPlayer player, boolean all, int offset) {
        boolean canViewAll = player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
        if (all && !canViewAll) throw new AgentException(AgentFailure.NOT_AUTHORIZED);
        if (offset < 0 || offset > Integer.MAX_VALUE - TokenUsageData.PAGE_SIZE)
            throw new AgentException(AgentFailure.INVALID_INPUT);
        this.drain();
        return this.tokenUsage.snapshot(player.getUUID(), player.getGameProfile().name(), all, canViewAll, offset);
    }

    public void openUsage(ServerPlayer player, boolean all) {
        this.requestUsage(player, new TokenUsageRequestC2SPayload(UUID.randomUUID().toString(), all, 0), true);
    }

    public void requestUsage(ServerPlayer player, TokenUsageRequestC2SPayload request) {
        this.requestUsage(player, request, false);
    }

    private void requestUsage(ServerPlayer player, TokenUsageRequestC2SPayload request, boolean open) {
        long now = System.currentTimeMillis();
        if (now - this.lastUsageRequest.getOrDefault(player.getUUID(), 0L) < 350) {
            ServerNetworkHandler.replyUsageError(player, request.id(), AgentFailure.RATE_LIMITED, open);
            return;
        }
        this.lastUsageRequest.put(player.getUUID(), now);
        this.rememberPlayer(player);
        ServerNetworkHandler.replyUsage(player, request.id(), this.usageSnapshot(player, request.all(), request.offset()), open);
    }

    public void disconnected(UUID player) {
        this.lastUsageRequest.remove(player);
    }
}
