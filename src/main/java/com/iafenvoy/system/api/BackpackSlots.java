package com.iafenvoy.system.api;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** Server-side slots contributed to the assistant's backpack. */
public final class BackpackSlots {
    private static final Map<Identifier, Function<ServerPlayer, List<Entry>>> PROVIDERS = new LinkedHashMap<>();

    private BackpackSlots() {
    }

    /** Registers a provider evaluated once when the server opens the assistant menu. */
    public static synchronized void register(Identifier id, Function<ServerPlayer, List<Entry>> provider) {
        if (PROVIDERS.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(provider)) != null)
            throw new IllegalArgumentException("Duplicate backpack provider: " + id);
    }

    public static List<Entry> collect(ServerPlayer player) {
        List<Function<ServerPlayer, List<Entry>>> providers;
        synchronized (BackpackSlots.class) {
            providers = List.copyOf(PROVIDERS.values());
        }
        List<Entry> slots = new ArrayList<>();
        for (Function<ServerPlayer, List<Entry>> provider : providers) slots.addAll(provider.apply(player));
        return slots;
    }

    /** Supply fresh vanilla Slots backed by the player's actual storage. */
    public record Entry(Component label, Slot slot, boolean allowCardShift) {
        public Entry {
            Objects.requireNonNull(label);
            Objects.requireNonNull(slot);
        }

        public Entry(Component label, Slot slot) {
            this(label, slot, false);
        }
    }
}
