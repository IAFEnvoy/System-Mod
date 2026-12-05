package com.iafenvoy.system.data.output;

import com.iafenvoy.system.data.card.CardBuilder;
import com.iafenvoy.system.data.card.CardData;
import com.iafenvoy.system.data.catalog.CommerceCatalog;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.Map;

public record UpgradeQuoteOutput(String quote, Component label, ItemStackTemplate before, ItemStackTemplate after,
                                 int level, CommerceCatalog.Price price) implements CardData {
    public static final MapCodec<UpgradeQuoteOutput> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("quote").forGetter(UpgradeQuoteOutput::quote),
            ComponentSerialization.CODEC.fieldOf("label").forGetter(UpgradeQuoteOutput::label),
            ItemStackTemplate.CODEC.fieldOf("before").forGetter(UpgradeQuoteOutput::before),
            ItemStackTemplate.CODEC.fieldOf("after").forGetter(UpgradeQuoteOutput::after),
            Codec.INT.fieldOf("level").forGetter(UpgradeQuoteOutput::level),
            CommerceCatalog.Price.CODEC.fieldOf("price").forGetter(UpgradeQuoteOutput::price)
    ).apply(i, UpgradeQuoteOutput::new));

    @Override
    public MapCodec<UpgradeQuoteOutput> codec() {
        return CODEC;
    }

    @Override
    public CardBuilder buildCard() {
        return CardBuilder.template(Identifier.parse("system:upgrade_quote"))
                .title("system.workshop.upgrade").summary(this.label)
                .put("item_name", this.label)
                .put("before", ItemPreviewOutput.of(this.before)).put("after", ItemPreviewOutput.of(this.after))
                .put("upgrade_info", Component.translatable("system.workshop.upgrade_level", this.level - 1, this.level))
                .price(this.price)
                .serverButton("upgrade", "system.action.upgrade_confirm", Identifier.parse("system:upgrade_confirm"), Map.of("quote", this.quote));
    }
}
