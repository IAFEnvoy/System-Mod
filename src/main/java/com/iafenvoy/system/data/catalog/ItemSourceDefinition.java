package com.iafenvoy.system.data.catalog;

import com.iafenvoy.saturn.util.codec.MiscCodecs;
import com.iafenvoy.system.itemsource.ItemSource;
import com.iafenvoy.system.itemsource.ItemSourceSlot;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Optional;

public record ItemSourceDefinition(Component label, Component description, List<Identifier> stations,
                                   List<ItemSourceSlot> inputs, List<ItemSourceSlot> outputs, int width,
                                   boolean enabled, EntryConditions conditions) implements ConditionalEntry {
    private static final Codec<ItemSourceSlot> SLOT = ItemSourceSlot.CODEC.validate(slot ->
            slot.items().size() <= 8 && slot.count() <= 9999 ? DataResult.success(slot)
                    : DataResult.error(() -> "Source slot supports at most eight alternatives and 9999 items"));
    private static final Codec<ItemSourceSlot> OUTPUT = SLOT.validate(slot -> slot.items().isEmpty()
            ? DataResult.error(() -> "Source output cannot be empty") : DataResult.success(slot));

    public static final Codec<ItemSourceDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            MiscCodecs.TRANSLATABLE_COMPONENT.fieldOf("label").forGetter(ItemSourceDefinition::label),
            MiscCodecs.TRANSLATABLE_COMPONENT.optionalFieldOf("description", Component.empty()).forGetter(ItemSourceDefinition::description),
            Identifier.CODEC.listOf(0, 8).optionalFieldOf("stations", List.of()).forGetter(ItemSourceDefinition::stations),
            SLOT.listOf(0, 36).optionalFieldOf("inputs", List.of()).forGetter(ItemSourceDefinition::inputs),
            OUTPUT.listOf(1, 16).fieldOf("outputs").forGetter(ItemSourceDefinition::outputs),
            Codec.intRange(0, 6).optionalFieldOf("width", 0).forGetter(ItemSourceDefinition::width),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(ItemSourceDefinition::enabled),
            EntryConditions.CODEC.forGetter(ItemSourceDefinition::conditions)
    ).apply(i, ItemSourceDefinition::new));

    public ItemSourceDefinition {
        label = label.copy();
        description = description.copy();
        stations = List.copyOf(stations);
        inputs = List.copyOf(inputs);
        outputs = List.copyOf(outputs);
    }

    public boolean produces(Item item) {
        return this.outputs.stream().anyMatch(slot -> slot.items().stream().anyMatch(stack -> stack.item().value() == item));
    }

    public ItemSource snapshot(Identifier id) {
        return new ItemSource("pack", id.toString(), "", this.stations.stream().map(Identifier::toString).toList(),
                this.inputs, this.outputs, List.of(), this.width, Optional.of(this.label), this.description);
    }
}
