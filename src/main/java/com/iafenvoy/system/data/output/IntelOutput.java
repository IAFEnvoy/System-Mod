package com.iafenvoy.system.data.output;

import com.iafenvoy.system.data.card.CardBuilder;
import com.iafenvoy.system.data.card.CardButton;
import com.iafenvoy.system.data.card.CardData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public record IntelOutput(List<Row> rows, Optional<Row> detail, String body, String query, int offset, boolean more) implements CardData {
    public static final int PAGE_SIZE = 10;
    private static final Identifier ID = Identifier.parse("system:intel");
    public static final MapCodec<IntelOutput> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Row.CODEC.listOf(0, PAGE_SIZE).fieldOf("rows").forGetter(IntelOutput::rows),
            Row.CODEC.optionalFieldOf("detail").forGetter(IntelOutput::detail),
            Codec.STRING.optionalFieldOf("body", "").forGetter(IntelOutput::body),
            Codec.STRING.optionalFieldOf("query", "").forGetter(IntelOutput::query),
            Codec.INT.fieldOf("offset").forGetter(IntelOutput::offset),
            Codec.BOOL.fieldOf("more").forGetter(IntelOutput::more)
    ).apply(i, IntelOutput::new));

    public record Row(Identifier id, String title, String category) {
        public static final Codec<Row> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Row::id),
                Codec.STRING.fieldOf("title").forGetter(Row::title),
                Codec.STRING.fieldOf("category").forGetter(Row::category)
        ).apply(i, Row::new));

        Component label() {
            return Component.literal(this.category.isBlank() ? this.title : this.category + " · " + this.title);
        }
    }

    @Override
    public MapCodec<IntelOutput> codec() {
        return CODEC;
    }

    @Override
    public CardBuilder buildCard() {
        CardBuilder builder = CardBuilder.template(ID).title("system.ui.nav_intel")
                .summary(this.detail.map(Row::label).orElseGet(() -> Component.translatable("system.ui.nav_intel")))
                .enable("detail", this.detail.isPresent()).enable("empty", this.detail.isEmpty() && this.rows.isEmpty());
        this.detail.ifPresent(row -> builder.put("title", row.label()).put("body", Component.literal(this.body)));
        for (Row row : this.rows)
            builder.serverButton("open." + row.id(), "system.intel.open", ID, this.args(row.id().toString(), this.offset),
                            CardButton.Placement.BODY, CardButton.Behavior.REPLACE)
                    .actionParameter("label", row.label());
        if (this.detail.isPresent())
            builder.serverButton("back", "system.action.back", ID, this.args("", this.offset));
        else {
            if (this.offset > 0)
                builder.serverButton("previous", "system.action.previous", ID, this.args("", Math.max(0, this.offset - PAGE_SIZE)));
            if (this.more)
                builder.serverButton("next", "system.action.more_items", ID, this.args("", this.offset + PAGE_SIZE));
        }
        return builder;
    }

    private Map<String, String> args(String entry, int offset) {
        return Map.of("entry", entry, "query", this.query, "offset", Integer.toString(offset));
    }
}
