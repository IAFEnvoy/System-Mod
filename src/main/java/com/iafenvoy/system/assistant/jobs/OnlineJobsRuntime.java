package com.iafenvoy.system.assistant.jobs;

import com.iafenvoy.assistant.storage.AgentStore;
import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.agent.execution.AgentEngine;
import com.iafenvoy.system.assistant.progress.PlayerFacts;
import com.iafenvoy.system.data.progress.PlayerFact;
import com.iafenvoy.system.data.store.OnlineJobRun;
import com.iafenvoy.system.data.store.PlayerData;
import com.iafenvoy.system.module.ModuleData;
import com.iafenvoy.system.module.PlayerModule;
import com.iafenvoy.system.module.builtin.OnlineJobsSystemModule;
import com.iafenvoy.system.module.builtin.storage.OnlineJobsDataStorage;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class OnlineJobsRuntime implements PlayerModule {
    private final AgentEngine engine;
    private final MinecraftServer server;
    private final Map<UUID, OnlineJobsDataStorage.Departure> pending = new ConcurrentHashMap<>();

    public OnlineJobsRuntime(AgentEngine engine, MinecraftServer server) {
        this.engine = engine;
        this.server = server;
    }

    @Override
    public Session login(ServerPlayer player) {
        UUID uuid = player.getUUID();
        long incarnation = this.engine.incarnation(uuid);
        AgentStore<PlayerData> store = this.engine.playerStore(uuid);
        long loginTick = this.server.overworld().getGameTime();
        return new Session() {
            @Override
            public void initialize(PlayerData data) {
                OnlineJobsDataStorage storage = ModuleData.get(data, OnlineJobsSystemModule.STORAGE);
                // Consume the captured departure under the same lock as the worker trying to save it.
                OnlineJobsDataStorage.Departure departure = OnlineJobsRuntime.this.pending.remove(uuid);
                if (departure != null) storage.suspend(departure);
                storage.resume(loginTick);
            }

            @Override
            public void tick() {
                if (OnlineJobsRuntime.this.server.overworld().getGameTime() % 20 == 0)
                    recordCompletions(player, store);
            }

            @Override
            public void logout() {
                if (!OnlineJobsRuntime.this.engine.current(uuid, incarnation)) return;
                long tick = OnlineJobsRuntime.this.server.overworld().getGameTime();
                store.readLoaded(uuid, data -> ModuleData.get(data, OnlineJobsSystemModule.STORAGE).departure(tick))
                        .flatMap(value -> value).ifPresent(value -> OnlineJobsRuntime.this.suspend(uuid, store, value));
            }
        };
    }

    private void suspend(UUID uuid, AgentStore<PlayerData> store, OnlineJobsDataStorage.Departure departure) {
        if (store.updateLoaded(uuid, data -> ModuleData.get(data, OnlineJobsSystemModule.STORAGE).suspend(departure))) return;
        this.pending.put(uuid, departure);
        this.engine.maintenance(() -> {
            store.update(uuid, data -> {
                if (departure.equals(this.pending.get(uuid)))
                    ModuleData.get(data, OnlineJobsSystemModule.STORAGE).suspend(departure);
                return null;
            });
            this.pending.remove(uuid, departure);
            return null;
        }).whenComplete((_, error) -> {
            if (error != null && departure.equals(this.pending.get(uuid)))
                SystemMod.LOGGER.warn("Unable to save offline job checkpoint for {}", uuid, error);
        });
    }

    private static void recordCompletions(ServerPlayer player, AgentStore<PlayerData> store) {
        UUID uuid = player.getUUID();
        List<OnlineJobRun> completed = store.readLoaded(uuid, data -> ModuleData.get(data, OnlineJobsSystemModule.STORAGE)
                .getRuns().stream().filter(OnlineJobRun::completionPending).toList()).orElse(List.of());
        for (OnlineJobRun run : completed) {
            Identifier job = run.job().id();
            PlayerFact fact = new PlayerFact(PlayerFacts.JOB_COMPLETED, job, job.toString(), run.id(), System.currentTimeMillis());
            List<PlayerFacts.Award> awards = PlayerFacts.prepare(player, fact);
            store.updateLoaded(uuid, data -> {
                OnlineJobsDataStorage storage = ModuleData.get(data, OnlineJobsSystemModule.STORAGE);
                Optional<OnlineJobRun> current = storage.lookup(run.id()).filter(OnlineJobRun::completionPending);
                if (current.isEmpty()) return false;
                PlayerFacts.record(data, fact, awards);
                storage.replace(current.orElseThrow().completionRecorded());
                return true;
            });
        }
    }

}
