package com.iafenvoy.system.config.file;

import com.iafenvoy.assistant.search.DeepSeekSearchClient;
import com.iafenvoy.assistant.search.SearchSettings;
import com.iafenvoy.saturn.util.codec.MiscCodecs;
import com.iafenvoy.system.config.ConfigInstance;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.net.URI;

/**
 * Search owns its endpoint and response budget; API management may share credentials with chat.
 */
public record SearchConfig(String baseUrl, int maxResponseBytes) {
    public static final String FILE_NAME = "system-search.json";
    public static final Codec<SearchConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.comapFlatMap(value -> MiscCodecs.mapOrError(() -> {
                new SearchSettings(value, 1);
                return value;
            }), value -> value).lenientOptionalFieldOf("baseUrl", DeepSeekSearchClient.DEFAULT_BASE_URL).forGetter(SearchConfig::baseUrl),
            MiscCodecs.checked(Codec.INT, value1 -> value1 > 0).lenientOptionalFieldOf("maxResponseBytes", 4194304).forGetter(SearchConfig::maxResponseBytes)
    ).apply(i, SearchConfig::new));
    public static final ConfigInstance<SearchConfig> INSTANCE = ConfigInstance.of(FILE_NAME, CODEC,
            new SearchConfig(DeepSeekSearchClient.DEFAULT_BASE_URL, 4194304));

    public SearchSettings settings() {
        return new SearchSettings(this.baseUrl, this.maxResponseBytes);
    }

    public URI searchEndpoint() {
        return this.settings().searchEndpoint();
    }

    public URI fetchEndpoint() {
        return this.settings().fetchEndpoint();
    }
}
