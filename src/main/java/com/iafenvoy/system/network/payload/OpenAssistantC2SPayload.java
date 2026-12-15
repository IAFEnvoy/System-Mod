package com.iafenvoy.system.network.payload;

import com.iafenvoy.system.SystemMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public record OpenAssistantC2SPayload(boolean simple, String draft, String page) implements CustomPacketPayload {
    public static final Type<OpenAssistantC2SPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "open_assistant"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenAssistantC2SPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OpenAssistantC2SPayload::simple,
            ByteBufCodecs.stringUtf8(4000), OpenAssistantC2SPayload::draft,
            ByteBufCodecs.stringUtf8(128), OpenAssistantC2SPayload::page,
            OpenAssistantC2SPayload::new);

    @Override
    public @NonNull Type<OpenAssistantC2SPayload> type() {
        return TYPE;
    }
}
