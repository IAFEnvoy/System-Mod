package com.iafenvoy.system.screen;

import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.assistant.AssistantClient;
import com.iafenvoy.system.assistant.AssistantClientState;
import com.iafenvoy.system.config.file.ClientConfig;
import com.iafenvoy.system.data.WorldPanelSnapshot;
import com.iafenvoy.system.network.payload.WorldPanelC2SPayload;
import com.iafenvoy.system.network.payload.WorldPanelS2CPayload;
import com.iafenvoy.system.registry.SystemHudEntries;
import com.iafenvoy.system.screen.card.CardTemplates;
import com.iafenvoy.system.screen.gui.AssistantScreen;
import com.iafenvoy.system.screen.gui.AssistantSimpleScreen;
import com.iafenvoy.system.screen.gui.AssistantView;
import com.sighs.apricityui.ApricityUI;
import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.parser.HTML;
import com.sighs.apricityui.world.WorldWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(Dist.CLIENT)
public final class AssistantWorldPanels {
    private static final String TEMPLATE = "system/assistant-world.html";
    private static final double PANEL_DISTANCE = 3.0;
    private static final double PANEL_ELEVATION = 0.4;
    private static final double FOLLOW_TIME_NANOS = 100_000_000.0;
    private static final double SNAP_DISTANCE_SQUARED = 36.0;
    private static final int REQUEST_PREVIEW_LENGTH = 120;
    private static final Panel OWN = new Panel();
    private static final Map<UUID, WorldPanelSnapshot> RECEIVED = new HashMap<>();
    private static final Map<UUID, Panel> REMOTE = new HashMap<>();
    private static ClientLevel level;
    private static boolean publicAllowed;
    private static WorldPanelSnapshot sent = WorldPanelSnapshot.EMPTY;
    private static int heartbeat;
    private static long failedTemplates = -1;
    private static long panelRevision = -1;
    private static long panelTemplateRevision = -1;
    private static boolean panelSimple;
    private static String panelText = "";

    private AssistantWorldPanels() {
    }

    public static boolean publicAllowed() {
        return publicAllowed;
    }

    public static void publicAllowed(boolean allowed) {
        publicAllowed = allowed;
        if (!allowed) {
            clearRemote();
            sent = WorldPanelSnapshot.EMPTY;
        }
    }

    public static void receive(WorldPanelS2CPayload payload) {
        updateLevel(Minecraft.getInstance().level);
        if (payload.snapshot().isEmpty()) removeRemote(payload.owner());
        else if (publicAllowed && level != null) RECEIVED.put(payload.owner(), payload.snapshot());
    }

    public static boolean showingPins() {
        return OWN.active() && !OWN.snapshot.pins().isEmpty();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        updateLevel(minecraft.level);
        if (level == null || minecraft.player == null) return;
        boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
        ClientConfig settings = ClientConfig.INSTANCE.get();
        ClientConfig.WorldPanels mode = settings.worldPanels();
        boolean visible = !minecraft.options.hideGui && minecraft.player.isAlive();
        boolean enabled = visible && mode.visible(firstPerson);
        boolean sharePublic = enabled && publicAllowed && mode == ClientConfig.WorldPanels.PUBLIC;
        boolean playing = minecraft.screen == null;
        boolean simpleOpen = minecraft.screen instanceof AssistantSimpleScreen;
        boolean assistantOpen = simpleOpen || minecraft.screen instanceof AssistantScreen;
        WorldPanelSnapshot openPanel = enabled && assistantOpen && (!firstPerson || sharePublic)
                ? new WorldPanelSnapshot(simpleOpen, panelText(simpleOpen), "", "") : WorldPanelSnapshot.EMPTY;

        WorldPanelSnapshot snapshot = firstPerson ? WorldPanelSnapshot.EMPTY : openPanel;
        if (enabled && playing) snapshot = capture(settings.simpleMode(), firstPerson);
        OWN.update(minecraft.player, snapshot);
        AssistantMessages.showInWorld(OWN.active() && !snapshot.notification().isEmpty());
        if (showingPins()) AssistantCardDisplay.hideOverlay();

        WorldPanelSnapshot publicSnapshot = WorldPanelSnapshot.EMPTY;
        if (sharePublic) {
            if (assistantOpen) publicSnapshot = openPanel;
            else if (OWN.active()) publicSnapshot = snapshot.notification().isEmpty()
                    ? new WorldPanelSnapshot(false, "", "", snapshot.pins()) : snapshot;
        }
        share(minecraft, publicSnapshot);
        REMOTE.entrySet().removeIf(entry -> {
            Player player = level.getPlayerByUUID(entry.getKey());
            if (visible && player != null && !player.isInvisibleTo(minecraft.player) && player.isAlive()) return false;
            entry.getValue().close();
            return true;
        });
        if (!visible) return;
        RECEIVED.forEach((owner, value) -> {
            Player player = level.getPlayerByUUID(owner);
            if (player != null && player != minecraft.player && player.isAlive() && !player.isInvisibleTo(minecraft.player))
                REMOTE.computeIfAbsent(owner, _ -> new Panel()).update(player, value);
        });
    }

    private static WorldPanelSnapshot capture(boolean simple, boolean firstPerson) {
        String notification = SystemHudEntries.NOTIFICATIONS.visible() ? AssistantMessages.worldText() : "";
        String pins = SystemHudEntries.DISPLAY_CARDS.visible() ? AssistantCardDisplay.worldText() : "";
        String panel = firstPerson || !notification.isBlank() ? panelText(simple) : "";
        return new WorldPanelSnapshot(simple, panel, notification, pins);
    }

    private static String panelText(boolean simple) {
        if (panelRevision != AssistantClient.revision() || panelTemplateRevision != CardTemplates.revision() || panelSimple != simple) {
            AssistantClientState state = AssistantClient.state();
            panelText = "";
            if (state.serverState().system().isPresent()) {
                panelText = conversationText(state, simple);
                if (panelText.isBlank()) panelText = AssistantView.tr(AssistantClient.system().description());
            }
            panelRevision = AssistantClient.revision();
            panelTemplateRevision = CardTemplates.revision();
            panelSimple = simple;
        }
        return panelText;
    }

    private static String conversationText(AssistantClientState state, boolean simple) {
        AssistantClientState.ChatEntry entry = state.current();
        String request = "";
        if (!simple) {
            List<AssistantClientState.ChatEntry> entries = state.entries();
            if (entries.isEmpty()) return "";
            entry = entries.getLast();
            if (entry.result() != null && entries.size() > 1) {
                AssistantClientState.ChatEntry previous = entries.get(entries.size() - 2);
                if (previous.player()) request = previous.text();
            }
        }
        if (entry == null) return "";
        if (!entry.text().isBlank()) request = entry.text();
        if (entry.result() == null) return request;
        String response = AssistantMessages.summary(entry.result());
        if (request.isBlank()) return response;
        return WorldPanelSnapshot.limit(request, REQUEST_PREVIEW_LENGTH) + "\n" + response;
    }

    private static void share(Minecraft minecraft, WorldPanelSnapshot snapshot) {
        if (minecraft.getConnection() == null) return;
        if (!snapshot.equals(sent) || !snapshot.isEmpty() && ++heartbeat >= 20) {
            minecraft.getConnection().send(new WorldPanelC2SPayload(snapshot));
            sent = snapshot;
            heartbeat = 0;
        }
    }

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != level || level == null || minecraft.player == null) return;
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long frameTime = System.nanoTime();
        OWN.position(minecraft.player, partialTick, frameTime);
        REMOTE.forEach((owner, panel) -> {
            Player player = level.getPlayerByUUID(owner);
            if (player != null) panel.position(player, partialTick, frameTime);
        });
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        updateLevel(null);
        publicAllowed(false);
    }

    private static void updateLevel(ClientLevel next) {
        if (level == next) return;
        level = next;
        OWN.close();
        clearRemote();
        sent = WorldPanelSnapshot.EMPTY;
        heartbeat = 0;
    }

    private static void removeRemote(UUID owner) {
        RECEIVED.remove(owner);
        Panel panel = REMOTE.remove(owner);
        if (panel != null) panel.close();
    }

    private static void clearRemote() {
        RECEIVED.clear();
        REMOTE.values().forEach(Panel::close);
        REMOTE.clear();
    }

    private static final class Panel {
        private WorldWindow window;
        private WorldPanelSnapshot snapshot = WorldPanelSnapshot.EMPTY;
        private long generation = -1;
        private Vec3 worldOffset;
        private Vec3 followPosition;
        private long lastFrame;

        private boolean active() {
            return this.window != null && this.window.document != null && !this.window.document.isDisposed();
        }

        private void update(Player owner, WorldPanelSnapshot next) {
            if (next.isEmpty()) {
                this.close();
                return;
            }
            if (!this.active()) {
                this.close();
                if (failedTemplates == CardTemplates.revision()) return;
                try {
                    AssistantPages.prepare(TEMPLATE);
                    if (HTML.getTemple(TEMPLATE) == null)
                        throw new IllegalStateException("Missing assistant world panel template");
                    // Place the panel in front of its owner once, then follow translation in world coordinates.
                    float yaw = owner.getViewYRot(1);
                    this.worldOffset = Vec3.directionFromRotation(0, yaw).scale(PANEL_DISTANCE).add(0, PANEL_ELEVATION, 0);
                    this.window = ApricityUI.createWorldWindow(TEMPLATE, owner.getEyePosition().add(this.worldOffset), WorldPanelSnapshot.RANGE);
                    this.window.setRotation(yaw, 0);
                    this.window.setMaxDisplayDistance(WorldPanelSnapshot.RANGE);
                    this.window.setScale(0.0035f);
                    if (this.window.document.getElementById("world_panels") == null)
                        throw new IllegalStateException("Missing world_panels root");
                } catch (RuntimeException error) {
                    failedTemplates = CardTemplates.revision();
                    this.close();
                    SystemMod.LOGGER.warn("Unable to create assistant world panel", error);
                    return;
                }
            }
            Document document = this.window.document;
            if (next.equals(this.snapshot) && this.generation == document.getRefreshGeneration()) return;
            this.snapshot = next;
            this.generation = document.getRefreshGeneration();
            try (Document.ContextScope ignored = Document.withContext(document)) {
                section(document, "world_panel", next.simple() ? "system.ui.settings_mode_simple" : "system.ui.settings_mode_full", next.panel());
                section(document, "world_notification", "system.hud.notifications", next.notification());
                section(document, "world_pins", "system.hud.cards", next.pins());
            }
        }

        private void position(Player owner, float partialTick, long frameTime) {
            if (!this.active()) return;
            Vec3 target = owner.getEyePosition(partialTick).add(this.worldOffset);
            if (this.followPosition == null || this.followPosition.distanceToSqr(target) > SNAP_DISTANCE_SQUARED) {
                this.followPosition = target;
            } else {
                double step = -Math.expm1(-(frameTime - this.lastFrame) / FOLLOW_TIME_NANOS);
                this.followPosition = this.followPosition.lerp(target, step);
            }
            this.lastFrame = frameTime;
            this.window.setPosition(this.followPosition);
        }

        private void close() {
            if (this.window != null && this.window.document != null && !this.window.document.isDisposed()) ApricityUI.removeWorldWindow(this.window);
            this.window = null;
            this.snapshot = WorldPanelSnapshot.EMPTY;
            this.generation = -1;
            this.followPosition = null;
        }
    }

    private static void section(Document document, String id, String label, String content) {
        Element section = document.getElementById(id);
        if (section == null || section.children.size() < 2) return;
        section.setInlineStyleProperty("display", content.isBlank() ? "none" : "block");
        section.children.getFirst().setTextContent(Component.translatable(label).getString());
        section.children.getLast().setTextContent(content);
    }
}
