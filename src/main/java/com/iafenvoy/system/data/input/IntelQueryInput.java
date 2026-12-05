package com.iafenvoy.system.data.input;

import com.iafenvoy.assistant.action.AgentAction;
import com.iafenvoy.saturn.util.codec.schema.SchemaCodecs;
import com.iafenvoy.saturn.util.codec.schema.SchemaMapCodec;
import com.mojang.serialization.MapCodec;

public record IntelQueryInput(String entry, String query, int offset) implements AgentAction {
    public static final SchemaMapCodec<IntelQueryInput> CODEC = SchemaCodecs.record((i, f) -> i.group(
            f.optional("entry", SchemaCodecs.string(0, 512), "").forGetter(IntelQueryInput::entry),
            f.optional("query", SchemaCodecs.string(0, 128), "").forGetter(IntelQueryInput::query),
            f.optional("offset", SchemaCodecs.NON_NEGATIVE_INT, 0).forGetter(IntelQueryInput::offset)
    ).apply(i, IntelQueryInput::new));

    @Override
    public MapCodec<IntelQueryInput> codec() {
        return CODEC;
    }
}
