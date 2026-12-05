package com.iafenvoy.system.data.catalog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;
import java.util.Optional;

public record IntelEntry(Map<String, Text> texts, int order, boolean enabled, EntryConditions conditions) implements ConditionalEntry {
    private static final Codec<String> LANGUAGE = Codec.STRING.validate(value -> value.matches("[a-z0-9_]{2,16}")
            ? DataResult.success(value) : DataResult.error(() -> "Expected a locale ID or default"));
    private static final Codec<Map<String, Text>> TEXTS = Codec.unboundedMap(LANGUAGE, Text.CODEC).validate(values ->
            !values.isEmpty() && values.size() <= 32 ? DataResult.success(values) : DataResult.error(() -> "Expected 1–32 translations"));
    public static final Codec<IntelEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
            TEXTS.fieldOf("texts").forGetter(IntelEntry::texts),
            Codec.INT.optionalFieldOf("order", 0).forGetter(IntelEntry::order),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(IntelEntry::enabled),
            EntryConditions.CODEC.forGetter(IntelEntry::conditions)
    ).apply(i, IntelEntry::new));

    public IntelEntry {
        texts = Map.copyOf(texts);
    }

    public Optional<Text> text(String language) {
        Text text = this.texts.get(language);
        if (text == null) text = this.texts.get("default");
        if (text == null) text = this.texts.get("en_us");
        return Optional.ofNullable(text);
    }

    public record Text(String title, String category, String body) {
        public static final Codec<Text> CODEC = RecordCodecBuilder.create(i -> i.group(
                bounded("title", 128, false).fieldOf("title").forGetter(Text::title),
                bounded("category", 80, true).optionalFieldOf("category", "").forGetter(Text::category),
                bounded("body", 6000, false).fieldOf("body").forGetter(Text::body)
        ).apply(i, Text::new));

        private static Codec<String> bounded(String field, int max, boolean allowBlank) {
            return Codec.STRING.validate(value -> value.length() <= max && (allowBlank || !value.isBlank())
                    ? DataResult.success(value) : DataResult.error(() -> "Invalid intel " + field));
        }
    }
}
