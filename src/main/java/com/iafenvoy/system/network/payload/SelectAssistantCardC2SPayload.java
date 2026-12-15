package com.iafenvoy.system.network.payload;

import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.data.card.CardReference;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

public record SelectAssistantCardC2SPayload(int menuId, Optional<CardReference> card) implements CustomPacketPayload {
    public static final Type<SelectAssistantCardC2SPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "select_assistant_card"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectAssistantCardC2SPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SelectAssistantCardC2SPayload::menuId,
            ByteBufCodecs.optional(CardReference.STREAM_CODEC), SelectAssistantCardC2SPayload::card,
            SelectAssistantCardC2SPayload::new);

    @Override
    public @NonNull Type<SelectAssistantCardC2SPayload> type() {
        return TYPE;
    }
}
