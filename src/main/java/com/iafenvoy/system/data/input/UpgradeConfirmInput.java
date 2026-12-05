package com.iafenvoy.system.data.input;

import com.iafenvoy.assistant.action.AgentAction;
import com.iafenvoy.saturn.util.codec.schema.SchemaCodecs;
import com.iafenvoy.saturn.util.codec.schema.SchemaMapCodec;
import com.mojang.serialization.MapCodec;

public record UpgradeConfirmInput(String quote) implements AgentAction {
    public static final SchemaMapCodec<UpgradeConfirmInput> CODEC = SchemaCodecs.record((i, f) -> i.group(
            f.required("quote", SchemaCodecs.STRING).forGetter(UpgradeConfirmInput::quote)
    ).apply(i, UpgradeConfirmInput::new));

    @Override
    public MapCodec<UpgradeConfirmInput> codec() {
        return CODEC;
    }
}
