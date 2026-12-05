package com.iafenvoy.system.data.catalog;

import com.iafenvoy.saturn.data.cost.Cost;
import com.iafenvoy.saturn.util.formula.NumberProvider;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.criterion.ItemPredicate;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record RepairRule(ItemPredicate item, List<Cost> costs, Optional<NumberProvider> restore, int order,
                         boolean enabled, EntryConditions conditions) implements ConditionalEntry {
    private static final Set<String> VARIABLES = Set.of("repair_damage", "repair_max_damage", "repair_durability");

    public static final Codec<RepairRule> CODEC = RecordCodecBuilder.<RepairRule>create(i -> i.group(
            ItemPredicate.CODEC.fieldOf("item").forGetter(RepairRule::item),
            Cost.LIST_CODEC.fieldOf("costs").forGetter(RepairRule::costs),
            NumberProvider.CODEC.optionalFieldOf("restore").forGetter(RepairRule::restore),
            Codec.INT.optionalFieldOf("order", 0).forGetter(RepairRule::order),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(RepairRule::enabled),
            EntryConditions.CODEC.forGetter(RepairRule::conditions)
    ).apply(i, RepairRule::new)).validate(rule -> {
        try {
            rule.restore().ifPresent(value -> SalvageNumbers.validate(value, VARIABLES));
            return DataResult.success(rule);
        } catch (IllegalArgumentException error) {
            return DataResult.error(error::getMessage);
        }
    });

    public RepairRule {
        costs = List.copyOf(costs);
    }
}
