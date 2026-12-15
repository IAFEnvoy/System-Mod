package com.iafenvoy.system.assistant;

import com.iafenvoy.assistant.AgentResult;
import com.iafenvoy.system.agent.AgentException;
import com.iafenvoy.system.agent.AgentFailure;
import com.iafenvoy.system.data.card.CardData;
import com.iafenvoy.system.data.card.CardReference;
import com.iafenvoy.system.data.card.CardUpdate;

import java.util.*;

/**
 * Connection-scoped correlation only; workflows still validate ownership, module access and reward references.
 */
public final class ServerCards {
    private static final Map<UUID, Map<UUID, Version>> PLAYERS = new HashMap<>();

    private static final Map<UUID, UUID> LATEST = new HashMap<>();

    private static final class Version {
        long issued;
        long reserved;
        Class<? extends CardData> type;

        Version(long revision) {
            this.issued = this.reserved = revision;
        }
    }

    public record Ticket(UUID player, CardReference source, long revision, Object generation) {
    }

    private ServerCards() {
    }

    public static synchronized void clear(UUID player) {
        PLAYERS.remove(player);
        LATEST.remove(player);
    }

    public static synchronized void publish(UUID player, AgentResult<CardUpdate> result) {
        Map<UUID, Version> cards = PLAYERS.computeIfAbsent(player, _ -> new HashMap<>());
        for (CardUpdate update : result.cards()) {
            UUID id = update.ref().id();
            long revision = update.ref().revision();
            Version current = cards.get(id);
            if (current != null && current.issued >= revision) continue;
            if (update.mode() == CardUpdate.Mode.REMOVE) {
                cards.remove(id);
                LATEST.remove(player, id);
                continue;
            }
            if (current == null && update.mode() != CardUpdate.Mode.SHOW) continue;
            Version next = cards.computeIfAbsent(id, _ -> new Version(revision));
            next.issued = revision;
            next.reserved = Math.max(next.reserved, revision);
            update.data().ifPresent(data -> next.type = data.getClass());
            if (update.mode() == CardUpdate.Mode.SHOW && !result.silent()) LATEST.put(player, id);
        }
    }

    public static synchronized boolean latestType(UUID player, CardReference reference, Class<? extends CardData> type) {
        if (reference == null || !reference.id().equals(LATEST.get(player))) return false;
        Version version = PLAYERS.get(player).get(reference.id());
        return version != null && version.issued == reference.revision() && version.type == type;
    }

    public static synchronized boolean hasType(UUID player, Class<? extends CardData> type) {
        Map<UUID, Version> cards = PLAYERS.get(player);
        return cards != null && cards.values().stream().anyMatch(card -> card.type == type);
    }

    public static synchronized Ticket begin(UUID player, CardReference source) {
        Map<UUID, Version> cards = PLAYERS.get(player);
        Version version = cards == null ? null : cards.get(source.id());
        if (version == null || version.issued != source.revision())
            throw new AgentException(AgentFailure.STALE_REFERENCE);
        return new Ticket(player, source, ++version.reserved, version);
    }

    public static synchronized AgentResult<CardUpdate> finish(Ticket ticket, AgentResult<CardUpdate> result) {
        Map<UUID, Version> cards = PLAYERS.get(ticket.player());
        Version current = cards == null ? null : cards.get(ticket.source().id());
        if (current != ticket.generation() || current.reserved != ticket.revision())
            throw new AgentException(AgentFailure.CANCELLED);
        if (!result.silent() || !result.isSuccess()) return result;
        CardReference ref = new CardReference(ticket.source().id(), ticket.revision());
        List<CardUpdate> updates = new ArrayList<>();
        if (result.cards().isEmpty()) updates.add(new CardUpdate(ref, CardUpdate.Mode.REMOVE, Optional.empty()));
        else {
            updates.add(new CardUpdate(ref, CardUpdate.Mode.REPLACE, result.cards().getFirst().data()));
            updates.addAll(result.cards().subList(1, result.cards().size()));
        }
        return result.withPresentation(result.messageKey(), result.text(), updates, true);
    }
}
