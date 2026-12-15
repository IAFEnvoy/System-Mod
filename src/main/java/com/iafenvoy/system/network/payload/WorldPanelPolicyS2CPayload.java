package com.iafenvoy.system.network.payload;

import com.iafenvoy.system.SystemMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public record WorldPanelPolicyS2CPayload(boolean allowed) implements CustomPacketPayload {
    public static final Type<WorldPanelPolicyS2CPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "world_panel_policy"));
    public static final StreamCodec<ByteBuf, WorldPanelPolicyS2CPayload> CODEC = ByteBufCodecs.BOOL.map(WorldPanelPolicyS2CPayload::new, WorldPanelPolicyS2CPayload::allowed);

    @Override
    public @NonNull Type<WorldPanelPolicyS2CPayload> type() {
        return TYPE;
    }
}
