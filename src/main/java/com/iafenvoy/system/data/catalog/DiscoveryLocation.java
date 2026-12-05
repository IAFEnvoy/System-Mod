package com.iafenvoy.system.data.catalog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public record DiscoveryLocation(ResourceKey<Level> dimension, BlockPos position, double radius,
                                boolean enabled, EntryConditions conditions) implements ConditionalEntry {
    public static final Codec<DiscoveryLocation> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(DiscoveryLocation::dimension),
            BlockPos.CODEC.fieldOf("position").forGetter(DiscoveryLocation::position),
            Codec.doubleRange(0.5, 4096).fieldOf("radius").forGetter(DiscoveryLocation::radius),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(DiscoveryLocation::enabled),
            EntryConditions.CODEC.forGetter(DiscoveryLocation::conditions)
    ).apply(i, DiscoveryLocation::new));

    public boolean contains(ServerPlayer player) {
        return player.level().dimension().equals(this.dimension)
                && player.position().distanceToSqr(Vec3.atCenterOf(this.position)) <= this.radius * this.radius;
    }
}
