package com.iafenvoy.system.network.payload;

import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.data.WorldPanelSnapshot;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public record WorldPanelS2CPayload(UUID owner, WorldPanelSnapshot snapshot) implements CustomPacketPayload {
    public static final Type<WorldPanelS2CPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "world_panel_s2c"));
    public static final StreamCodec<ByteBuf, WorldPanelS2CPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, WorldPanelS2CPayload::owner,
            WorldPanelSnapshot.CODEC, WorldPanelS2CPayload::snapshot,
            WorldPanelS2CPayload::new);

    @Override
    public @NonNull Type<WorldPanelS2CPayload> type() {
        return TYPE;
    }
}
