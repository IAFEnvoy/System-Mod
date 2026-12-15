package com.iafenvoy.system.config.file;

import com.iafenvoy.system.config.ConfigInstance;
import com.mojang.serialization.Codec;

public final class WorldPanelConfig {
    public static final ConfigInstance<Boolean> ALLOW_PUBLIC = ConfigInstance.of("system-world-panels.json",
            Codec.BOOL.optionalFieldOf("allowPublicWorldPanels", true).codec(), true);

    private WorldPanelConfig() {
    }
}
