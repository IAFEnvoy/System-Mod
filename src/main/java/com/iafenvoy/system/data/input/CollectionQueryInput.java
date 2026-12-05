package com.iafenvoy.system.data.input;

import com.iafenvoy.saturn.util.codec.schema.SchemaCodecs;
import com.iafenvoy.saturn.util.codec.schema.SchemaMapCodec;
import com.iafenvoy.system.data.item.ItemSearchQuery;
import com.mojang.serialization.MapCodec;

import java.util.Optional;

public record CollectionQueryInput(String collection, int offset, String query, boolean missingOnly,
                                   Optional<String> searchRef) implements ItemSearchQuery {
    public static final SchemaMapCodec<CollectionQueryInput> CODEC = SchemaCodecs.record((i, f) -> i.group(
            f.optional("collection", SchemaCodecs.STRING.described("An observed collection ID. Empty lists available collections."), "").forGetter(CollectionQueryInput::collection),
            f.optional("offset", SchemaCodecs.NON_NEGATIVE_INT, 0).forGetter(CollectionQueryInput::offset),
            f.optional("query", SchemaCodecs.string(0, 128), "").forGetter(CollectionQueryInput::query),
            f.optional("missing_only", SchemaCodecs.BOOL, false).forGetter(CollectionQueryInput::missingOnly),
            f.optional("search_ref", SchemaCodecs.string(36, 36)).forGetter(CollectionQueryInput::searchRef)
    ).apply(i, CollectionQueryInput::new));

    public CollectionQueryInput(String collection, int offset) {
        this(collection, offset, "", false, Optional.empty());
    }

    @Override
    public int searchOffset() {
        return 0;
    }

    @Override
    public CollectionQueryInput withSearchRef(String reference) {
        return new CollectionQueryInput(this.collection, this.offset, this.query, this.missingOnly, Optional.of(reference));
    }

    @Override
    public MapCodec<CollectionQueryInput> codec() {
        return CODEC;
    }
}
