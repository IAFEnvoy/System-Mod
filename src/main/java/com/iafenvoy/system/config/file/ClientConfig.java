package com.iafenvoy.system.config.file;

import com.iafenvoy.system.config.ConfigInstance;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.NonNull;

/**
 * Presentation preferences only; ApiConfig owns process-local credentials.
 */
public record ClientConfig(boolean simpleMode, String theme, boolean cardAnimations, boolean cardsOnOtherScreens,
                           WorldPanels worldPanels) {
    public static final String FILE_NAME = "system-client.json";
    public static final String DEFAULT_THEME = "t09-arwes-transparent";
    public static final Codec<ClientConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.lenientOptionalFieldOf("simpleMode", false).forGetter(ClientConfig::simpleMode),
            Codec.STRING.lenientOptionalFieldOf("theme", DEFAULT_THEME).forGetter(ClientConfig::theme),
            Codec.BOOL.lenientOptionalFieldOf("cardAnimations", true).forGetter(ClientConfig::cardAnimations),
            Codec.BOOL.lenientOptionalFieldOf("cardsOnOtherScreens", false).forGetter(ClientConfig::cardsOnOtherScreens),
            WorldPanels.CODEC.lenientOptionalFieldOf("worldPanels", WorldPanels.OFF).forGetter(ClientConfig::worldPanels)
    ).apply(i, ClientConfig::new));
    public static final ConfigInstance<ClientConfig> INSTANCE = ConfigInstance.of(FILE_NAME, CODEC, new ClientConfig(false, DEFAULT_THEME, true, false, WorldPanels.OFF));

    public enum WorldPanels implements StringRepresentable {
        OFF("off"), THIRD_PERSON("third_person"), FIRST_PERSON("first_person"), PUBLIC("public");

        public static final Codec<WorldPanels> CODEC = StringRepresentable.fromEnum(WorldPanels::values);
        private final String id;

        WorldPanels(String id) {
            this.id = id;
        }

        @Override
        public @NonNull String getSerializedName() {
            return this.id;
        }

        public boolean visible(boolean firstPerson) {
            return this == FIRST_PERSON || this == PUBLIC || this == THIRD_PERSON && !firstPerson;
        }
    }
}
