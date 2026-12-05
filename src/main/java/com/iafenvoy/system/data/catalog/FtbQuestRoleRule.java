package com.iafenvoy.system.data.catalog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Locale;

/** FTB copies quest and chapter IDs as hexadecimal strings. The definition can load without FTB. */
public record FtbQuestRoleRule(Role role, List<Long> quests, List<Long> chapters, int order) {
    private static final Codec<Long> FTB_ID = Codec.STRING.comapFlatMap(value -> {
        if (value.matches("[0-9a-fA-F]{1,16}"))
            return DataResult.success(Long.parseUnsignedLong(value, 16));
        return DataResult.error(() -> "Expected a hexadecimal FTB quest or chapter ID");
    }, "%016x"::formatted);

    public static final Codec<FtbQuestRoleRule> CODEC = RecordCodecBuilder.<FtbQuestRoleRule>create(i -> i.group(
            Role.CODEC.fieldOf("role").forGetter(FtbQuestRoleRule::role),
            FTB_ID.listOf(0, 4096).optionalFieldOf("quests", List.of()).forGetter(FtbQuestRoleRule::quests),
            FTB_ID.listOf(0, 4096).optionalFieldOf("chapters", List.of()).forGetter(FtbQuestRoleRule::chapters),
            Codec.INT.optionalFieldOf("order", 0).forGetter(FtbQuestRoleRule::order)
    ).apply(i, FtbQuestRoleRule::new)).validate(rule -> rule.quests().isEmpty() && rule.chapters().isEmpty()
            ? DataResult.error(() -> "A quest role needs at least one quest or chapter ID") : DataResult.success(rule));

    public FtbQuestRoleRule {
        quests = List.copyOf(quests);
        chapters = List.copyOf(chapters);
    }

    public enum Role implements StringRepresentable {
        NORMAL, GUIDE, STARTER_GIFT, EXCLUDED;

        public static final Codec<Role> CODEC = StringRepresentable.fromEnum(Role::values);

        @Override
        public @NonNull String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
