package com.iafenvoy.system.network.payload;

import com.iafenvoy.system.SystemMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public record CloseAssistantC2SPayload(int menuId) implements CustomPacketPayload {
    public static final Type<CloseAssistantC2SPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "close_assistant"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CloseAssistantC2SPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CloseAssistantC2SPayload::menuId,
            CloseAssistantC2SPayload::new);

    @Override
    public @NonNull Type<CloseAssistantC2SPayload> type() {
        return TYPE;
    }
}
