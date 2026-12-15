package com.iafenvoy.system.data;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.regex.Pattern;

/** Read-only display text. No input values, actions, or markup cross the network. */
public record WorldPanelSnapshot(boolean simple, String panel, String notification, String pins) {
    public static final int RANGE = 16;
    public static final int MAX_PANEL = 480;
    public static final int MAX_CARD = 240;
    private static final Pattern CONTROLS = Pattern.compile("[\\p{Cc}\\p{Cf}&&[^\\n]]");
    public static final WorldPanelSnapshot EMPTY = new WorldPanelSnapshot(false, "", "", "");
    public static final StreamCodec<ByteBuf, WorldPanelSnapshot> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WorldPanelSnapshot::simple,
            ByteBufCodecs.stringUtf8(MAX_PANEL), WorldPanelSnapshot::panel,
            ByteBufCodecs.stringUtf8(MAX_CARD), WorldPanelSnapshot::notification,
            ByteBufCodecs.stringUtf8(MAX_CARD), WorldPanelSnapshot::pins,
            WorldPanelSnapshot::new);

    public WorldPanelSnapshot {
        panel = limit(panel, MAX_PANEL);
        notification = limit(notification, MAX_CARD);
        pins = limit(pins, MAX_CARD);
        simple = simple && !panel.isEmpty();
    }

    public boolean isEmpty() {
        return this.panel.isEmpty() && this.notification.isEmpty() && this.pins.isEmpty();
    }

    public static String limit(String text, int length) {
        String clean = CONTROLS.matcher(text).replaceAll("").strip();
        if (clean.length() <= length) return clean;
        int end = length - 1;
        if (Character.isHighSurrogate(clean.charAt(end - 1))) end--;
        return clean.substring(0, end).stripTrailing() + "…";
    }
}
