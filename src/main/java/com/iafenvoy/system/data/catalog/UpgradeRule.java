package com.iafenvoy.system.data.catalog;

import com.iafenvoy.saturn.data.cost.Cost;
import com.iafenvoy.saturn.util.codec.MiscCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.criterion.ItemPredicate;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.List;

public record UpgradeRule(Component label, ItemPredicate item, List<Level> levels, int order,
                          boolean enabled, EntryConditions conditions) implements ConditionalEntry {
    public static final Codec<UpgradeRule> CODEC = RecordCodecBuilder.create(i -> i.group(
            MiscCodecs.TRANSLATABLE_COMPONENT.fieldOf("label").forGetter(UpgradeRule::label),
            ItemPredicate.CODEC.fieldOf("item").forGetter(UpgradeRule::item),
            Level.CODEC.listOf(1, 32).fieldOf("levels").forGetter(UpgradeRule::levels),
            Codec.INT.optionalFieldOf("order", 0).forGetter(UpgradeRule::order),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(UpgradeRule::enabled),
            EntryConditions.CODEC.forGetter(UpgradeRule::conditions)
    ).apply(i, UpgradeRule::new));

    public record Level(List<Cost> costs, List<Bonus> bonuses) {
        public static final Codec<Level> CODEC = RecordCodecBuilder.create(i -> i.group(
                Cost.LIST_CODEC.fieldOf("costs").forGetter(Level::costs),
                Bonus.CODEC.listOf(1, 16).fieldOf("bonuses").forGetter(Level::bonuses)
        ).apply(i, Level::new));
    }

    public record Bonus(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation,
                        EquipmentSlotGroup slot) {
        public static final Codec<Bonus> CODEC = RecordCodecBuilder.create(i -> i.group(
                Attribute.CODEC.fieldOf("attribute").forGetter(Bonus::attribute),
                Codec.doubleRange(-1024, 1024).fieldOf("amount").forGetter(Bonus::amount),
                AttributeModifier.Operation.CODEC.optionalFieldOf("operation", AttributeModifier.Operation.ADD_VALUE).forGetter(Bonus::operation),
                EquipmentSlotGroup.CODEC.fieldOf("slot").forGetter(Bonus::slot)
        ).apply(i, Bonus::new));
    }
}
