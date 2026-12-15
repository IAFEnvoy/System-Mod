package com.iafenvoy.system.api;

import com.iafenvoy.system.data.card.CardData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Attaches a stable per-player storage container to a card data type.
 */
public final class CardSlots {
    private static final Map<Identifier, Provider> PROVIDERS = new LinkedHashMap<>();

    private CardSlots() {
    }

    public static void register(Identifier id, Class<? extends CardData> type, Function<ServerPlayer, Container> container) {
        register(id, type, container, false);
    }

    /**
     * Return a fixed-size container for this menu session, or null when unavailable to this player.
     */
    public static synchronized void register(Identifier id, Class<? extends CardData> type, Function<ServerPlayer, Container> container, boolean allowBackpackShift) {
        Objects.requireNonNull(id);
        Objects.requireNonNull(type);
        Objects.requireNonNull(container);
        if (PROVIDERS.containsKey(id) || PROVIDERS.values().stream().anyMatch(provider -> provider.type() == type))
            throw new IllegalArgumentException("Duplicate card slot provider: " + id);
        PROVIDERS.put(id, new Provider(id, type, container, allowBackpackShift));
    }

    public static synchronized List<Provider> providers() {
        return List.copyOf(PROVIDERS.values());
    }

    public record Provider(Identifier id, Class<? extends CardData> type, Function<ServerPlayer, Container> container,
                           boolean allowBackpackShift) {
        public String group() {
            return "card_slots_" + this.id;
        }
    }
}
