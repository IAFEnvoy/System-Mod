package com.iafenvoy.system.data.input;

import com.iafenvoy.assistant.action.AgentAction;
import com.iafenvoy.saturn.util.codec.schema.SchemaCodecs;
import com.iafenvoy.saturn.util.codec.schema.SchemaMapCodec;
import com.mojang.serialization.MapCodec;

public enum UpgradeQuoteInput implements AgentAction {
    INSTANCE;
    public static final SchemaMapCodec<UpgradeQuoteInput> CODEC = SchemaCodecs.unit(INSTANCE);

    @Override
    public MapCodec<UpgradeQuoteInput> codec() {
        return CODEC;
    }
}
