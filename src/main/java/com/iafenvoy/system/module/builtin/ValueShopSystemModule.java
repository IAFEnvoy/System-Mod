package com.iafenvoy.system.module.builtin;

import com.iafenvoy.system.assistant.commerce.ShopContribution;
import com.iafenvoy.system.assistant.commerce.ValueShopContribution;
import com.iafenvoy.system.data.catalog.ShopTrade;
import com.iafenvoy.system.data.catalog.ValueCommerceSettings;
import com.iafenvoy.system.data.progression.ProgressionProfile;
import com.iafenvoy.system.data.progression.ProgressionSettings;
import com.iafenvoy.system.module.ContextTypes;
import com.iafenvoy.system.module.MergeableModule;
import com.iafenvoy.system.module.ModuleContext;
import com.iafenvoy.system.module.SharedModule;
import com.iafenvoy.system.module.builtin.shop.ShopMergeRuntime;
import com.iafenvoy.system.module.merge.MergeType;
import com.iafenvoy.system.registry.SystemResourceKeys;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * Infinite system sales, bounded by the player's P90; stock is expanded only by a search.
 */
public record ValueShopSystemModule(ValueCommerceSettings settings,
                                    Optional<Double> ceilingMultiplier,
                                    Optional<Identifier> progressionProfile) implements SharedModule, MergeableModule<ShopContribution> {
    public static final MapCodec<ValueShopSystemModule> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ValueCommerceSettings.CODEC.forGetter(ValueShopSystemModule::settings),
            ValueCommerceSettings.MULTIPLIER.optionalFieldOf("ceiling_multiplier").forGetter(ValueShopSystemModule::ceilingMultiplier),
            Identifier.CODEC.optionalFieldOf("progression_profile").forGetter(ValueShopSystemModule::progressionProfile)
    ).apply(i, ValueShopSystemModule::new));

    @Override
    public MapCodec<ValueShopSystemModule> codec() {
        return CODEC;
    }

    @Override
    public MergeType<ShopContribution> mergeType() {
        return ShopMergeRuntime.TYPE;
    }

    @Override
    public ShopContribution contribution(ModuleContext context) {
        ProgressionProfile profile = this.progressionProfile
                .map(id -> context.get(ContextTypes.GAME).server().registryAccess().lookupOrThrow(SystemResourceKeys.PROGRESSION_PROFILE)
                        .getOptional(id).orElseThrow(() -> new IllegalArgumentException("Unknown progression profile " + id + " for " + context.id())))
                .orElseGet(() -> new ProgressionProfile(ProgressionSettings.DEFAULT));
        if (this.ceilingMultiplier.isPresent()) profile = profile.withUpperFactor(this.ceilingMultiplier.orElseThrow());
        return new ValueShopContribution(context.id(), this.settings, ShopTrade.PURCHASE, Optional.of(profile), context.get(ContextTypes.ITEM_SEARCH));
    }
}
