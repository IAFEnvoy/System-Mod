package com.iafenvoy.system.network.payload;

import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.data.WorldPanelSnapshot;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public record WorldPanelC2SPayload(WorldPanelSnapshot snapshot) implements CustomPacketPayload {
    public static final Type<WorldPanelC2SPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "world_panel_c2s"));
    public static final StreamCodec<ByteBuf, WorldPanelC2SPayload> CODEC = WorldPanelSnapshot.CODEC.map(WorldPanelC2SPayload::new, WorldPanelC2SPayload::snapshot);

    @Override
    public @NonNull Type<WorldPanelC2SPayload> type() {
        return TYPE;
    }
}
