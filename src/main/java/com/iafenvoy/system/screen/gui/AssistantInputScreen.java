package com.iafenvoy.system.screen.gui;

import com.iafenvoy.assistant.chat.ConversationMode;
import com.iafenvoy.assistant.speech.SpeechException;
import com.iafenvoy.system.api.CardSlots;
import com.iafenvoy.system.assistant.AssistantClient;
import com.iafenvoy.system.command.client.AssistantCommandSuggestions;
import com.iafenvoy.system.config.file.RecognitionConfig;
import com.iafenvoy.system.data.card.CardReference;
import com.iafenvoy.system.data.card.CardUpdate;
import com.iafenvoy.system.data.card.client.ClientCards;
import com.iafenvoy.system.module.client.ClientModuleCaches;
import com.iafenvoy.system.network.payload.CloseAssistantC2SPayload;
import com.iafenvoy.system.network.payload.SelectAssistantCardC2SPayload;
import com.iafenvoy.system.screen.AssistantCardDisplay;
import com.iafenvoy.system.screen.AssistantGeometry;
import com.iafenvoy.system.screen.AssistantPages;
import com.iafenvoy.system.screen.AssistantThemes;
import com.iafenvoy.system.screen.menu.AssistantMenu;
import com.iafenvoy.system.speech.asr.AssistantRecognition;
import com.iafenvoy.system.speech.tts.AssistantSpeech.Session;
import com.iafenvoy.system.speech.tts.AssistantSpeech;
import com.mojang.brigadier.CommandDispatcher;
import com.sighs.apricityui.container.SlotLayout;
import com.sighs.apricityui.element.AbstractText;
import com.sighs.apricityui.element.Container;
import com.sighs.apricityui.event.KeyEvent;
import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.layout.Position;
import com.sighs.apricityui.render.GeometryQueryScope;
import com.sighs.apricityui.screen.ApricityContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.IMEPreeditOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Shared single-line composer, local completions and native input-method lifecycle.
 */
public abstract class AssistantInputScreen extends ApricityContainerScreen<AssistantMenu> {
    protected String draft;
    private long chatModeRevision = -1;
    private ConversationModeSelector modeSelector;
    private @Nullable BackpackPanel backpack;
    private @Nullable AbstractText textInput;
    private @Nullable IMEPreeditOverlay preeditOverlay;
    private @Nullable InputArea inputArea;
    private @Nullable SuggestionState suggestionState;
    private @Nullable SuggestionArea suggestionArea;
    private List<AssistantCommandSuggestions.Suggestion> suggestions = List.of();
    private int selectedSuggestion;
    private @Nullable String dismissedDraft;
    private long compositionEnded;
    private boolean enterDown;
    private boolean pendingCaret;
    private @Nullable Session speech;
    private AssistantRecognition.@Nullable Session recognition;
    private String recognitionStatus = "idle";
    private String recognitionDraft = "";
    private String renderedRecognition = "";

    private record InputArea(int left, int top, int right, int bottom, int guiScale) {
    }

    private record SuggestionState(String value, int cursor, int selectionStart, int selectionEnd, long revision,
                                   boolean eligible, long commandRevision,
                                   @Nullable CommandDispatcher<?> serverCommands) {
    }

    private record SuggestionArea(int left, int bottom, int width, int maxHeight) {
    }

    private CardReference shiftTarget;
    private final Map<String, Element> cardSlotGrids = new LinkedHashMap<>();
    private Element hiddenCardSlots;

    public static void returnTo(@Nullable Screen parent) {
        if (parent instanceof AssistantInputScreen input && input.menu.containerId >= 0) {
            String page = parent instanceof AssistantScreen full ? full.page() : "chat";
            AssistantClient.open(AssistantClient.simpleMode(), input.draft, page);
        } else Minecraft.getInstance().setScreen(parent);
    }

    protected AssistantInputScreen(AssistantMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.draft = menu.draft().replace('\r', ' ').replace('\n', ' ');
    }

    protected AssistantInputScreen(String templatePath, String draft) {
        this(new AssistantMenu(Minecraft.getInstance().player.getInventory(), templatePath),
                Minecraft.getInstance().player.getInventory(), Component.empty());
        this.draft = draft;
    }

    public final Session speech() {
        if (this.speech == null) this.speech = new Session();
        return this.speech;
    }

    public final void stopSpeech() {
        if (this.speech != null) this.speech.close();
        this.speech = null;
    }

    @Override
    protected final void init() {
        AssistantPages.prepare(this.menu.getTemplatePath());
        super.init();
        Document document = this.getLinkedDocument();
        if (document == null) return;
        try (Document.ContextScope ignored = Document.withContext(document)) {
            AssistantThemes.apply(document);
            this.initPage(document);
        } catch (RuntimeException | Error error) {
            document.remove();
            throw error;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return false;
    }

    @Override
    public boolean isSlotPointerInteractable(Slot slot) {
        return this.isSlotBound(slot) && super.isSlotPointerInteractable(slot);
    }

    protected final void updateShiftTarget(List<CardUpdate> cards, boolean visible) {
        CardReference target = visible && !cards.isEmpty() ? cards.getLast().ref() : null;
        if (target != null && !ClientCards.active(target)) target = null;
        if (Objects.equals(this.shiftTarget, target)) return;
        this.shiftTarget = target;
        if (this.minecraft.getConnection() != null)
            this.minecraft.getConnection().send(new SelectAssistantCardC2SPayload(this.menu.containerId, Optional.ofNullable(target)));
    }

    protected final Element markCardSlots(Element element, CardUpdate card) {
        if (ClientCards.active(card.ref()) && card.data().isPresent())
            element.setAttribute("data-assistant-card-slots", card.ref().id().toString());
        return element;
    }

    protected final void mountCardSlots(Document document, Element list, List<CardUpdate> cards) {
        if (this.hiddenCardSlots == null || this.hiddenCardSlots.document != document || !this.hiddenCardSlots.isConnected()) {
            this.cardSlotGrids.clear();
            Element hidden = AssistantView.element(document, "div", "", "");
            hidden.setInlineStyleProperty("display", "none");
            this.hiddenCardSlots = document.body.appendChild(hidden);
            for (CardSlots.Provider provider : CardSlots.providers()) {
                SlotLayout.ContainerEntry layout = this.menu.getLayout().findContainer(provider.group());
                if (layout == null) continue;
                Container grid = BackpackPanel.container(document, provider.group(), "backpack_grid assistant_card_slots");
                this.hiddenCardSlots.appendChild(grid);
                BackpackPanel.addRows(document, grid, 0, layout.capacity(), List.of());
                this.cardSlotGrids.put(provider.group(), grid);
            }
        }
        LinkedHashMap<String, Element> targets = new LinkedHashMap<>();
        LinkedHashMap<String, Element> elements = new LinkedHashMap<>();
        List<CardSlots.Provider> providers = CardSlots.providers();
        for (Element node : list.querySelectorAll("[data-assistant-card-slots]"))
            elements.put(node.getAttribute("data-assistant-card-slots"), node);
        for (CardUpdate card : cards) {
            Element target = elements.get(card.ref().id().toString());
            if (target == null || !ClientCards.active(card.ref())) continue;
            for (CardSlots.Provider provider : providers) {
                if (card.data().filter(data -> data.getClass() == provider.type()).isPresent()
                        && this.menu.getLayout().findContainer(provider.group()) != null)
                    targets.put(provider.group(), target);
            }
        }
        // AUI 1.3.2 keeps its previous bindings when the total slot count is unchanged.
        this.cardSlotGrids.forEach((group, grid) -> {
            Element target = targets.getOrDefault(group, this.hiddenCardSlots);
            if (grid.parentElement != target) target.appendChild(grid);
        });
    }

    protected void initPage(Document document) {
        this.closePopups();
        this.stopRecognition();
        this.renderedRecognition = "";
        this.clearTextInputFocus();
        this.suggestionState = null;
        this.suggestionArea = null;
        this.suggestions = List.of();
        this.dismissedDraft = null;
        this.enterDown = false;
        this.pendingCaret = false;
        this.chatModeRevision = -1;
        this.modeSelector = document.getElementById("chat_mode_selector") == null ? null : new ConversationModeSelector(document);
        this.renderChatMode();
        Element backpackTrigger = document.getElementById("backpack_toggle");
        Element backpackPanel = document.getElementById("backpack_panel");
        if (backpackTrigger == null || backpackPanel == null) this.backpack = null;
        else if (this.backpack == null || !this.backpack.matches(backpackTrigger, backpackPanel))
            this.backpack = new BackpackPanel(document, backpackTrigger, backpackPanel, this.menu);
        for (Element input : document.querySelectorAll("input, textarea")) {
            input.addEventListener("focus", _ -> this.syncTextInputFocus());
            input.addEventListener("keydown", event -> {
                if (event instanceof KeyEvent key) this.inputKeyPressed(input, key);
            }, true);
        }
        document.addEventListener("keyup", event -> {
            if (event instanceof KeyEvent key && isEnter(key.keyCode)) this.enterDown = false;
        });
        Element message = document.getElementById("message");
        if (message == null) return;
        if (!message.getValue().equals(this.draft)) message.setValue(this.draft);
        // setSelectionRange measures the control and its ancestors in AUI. An empty composer already has cursor 0.
        this.pendingCaret = !this.draft.isEmpty();
        message.addEventListener("input", _ -> this.updateSuggestions());
        message.focus();
        AssistantView.bind(document, "asr_toggle", this::toggleRecognition);
        AssistantView.bind(document, "asr_cancel", this::stopRecognition);
        this.renderRecognition();
        // Blur fires before AUI commits the next focus; polling observes the completed transition.
        this.syncTextInputFocus();
    }

    protected void layoutReady(Document document) {
        if (this.backpack != null) this.backpack.position();
        if (!this.pendingCaret) return;
        if (!(document.getElementById("message") instanceof AbstractText message)
                || message.getLayout().getCommittedRectIfValid() == null) return;
        this.pendingCaret = false;
        if (message.getValue().equals(this.draft)
                && message.getCursor() == 0 && !message.hasSelection())
            try (GeometryQueryScope _ = GeometryQueryScope.open()) {
                message.setSelectionRange(this.draft.length(), this.draft.length());
            }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.recognition != null && !this.recognition.finished() && !this.minecraft.isWindowActive())
            this.stopRecognition();
        this.syncTextInputFocus();
        this.updateSuggestions();
        this.renderRecognition();
        this.renderChatMode();
    }

    private void renderChatMode() {
        Document document = this.getLinkedDocument();
        if (document == null || this.chatModeRevision == AssistantClient.revision()) return;
        this.chatModeRevision = AssistantClient.revision();
        Element hint = document.getElementById("ai_access_hint");
        if (hint != null) {
            String key = AssistantClient.state().aiAccessHint();
            AssistantView.text(hint, key.isEmpty() ? "" : AssistantView.tr(key));
            AssistantView.display(hint, key.isEmpty() ? "none" : "block");
        }
        if (this.modeSelector != null) this.modeSelector.update();
    }

    protected void sendMessage() {
        Document document = this.getLinkedDocument();
        if (document == null || this.imeOwnsKeys()) return;
        Element message = document.getElementById("message");
        if (message == null) return;
        this.stopRecognition();
        if (!AssistantClient.submitText(message.getValue())) return;
        this.draft = "";
        if (this.minecraft.screen != this) return;
        message.setValue("");
        if (message instanceof AbstractText text) text.setSelectionRange(0, 0);
        message.focus();
        this.updateSuggestions();
    }

    final void toggleRecognition() {
        Document document = this.getLinkedDocument();
        if (document == null || document.getElementById("message") == null) return;
        if (this.recognition != null && !this.recognition.finished()) {
            this.recognition.finish();
            return;
        }
        this.startRecognition();
    }

    public final boolean startRecognition() {
        Document document = this.getLinkedDocument();
        if (document == null || document.getElementById("message") == null || this.imeOwnsKeys()
                || AssistantClient.state().busy() || this.recognition != null && !this.recognition.finished())
            return false;
        if (!RecognitionConfig.INSTANCE.get().enabled()) {
            this.minecraft.setScreen(new AssistantSettingsScreen(this, AssistantSettingsScreen.Tab.VOICE));
            return false;
        }
        try {
            AssistantRecognition.validate();
        } catch (SpeechException error) {
            this.recognitionStatus = error.code();
            this.renderRecognition();
            return false;
        }
        this.stopRecognition();
        AssistantSpeech.stop();
        this.recognitionDraft = document.getElementById("message").getValue();
        this.recognition = new AssistantRecognition.Session(() -> this.minecraft.screen == this && this.minecraft.isWindowActive(), this::recognized);
        this.recognition.start();
        this.renderRecognition();
        return true;
    }

    public final AssistantRecognition.Session recognitionSession() {
        return this.recognition;
    }

    public final void recognitionCommand() {
        Document document = this.getLinkedDocument();
        if (document == null || document.getElementById("message") == null) return;
        document.getElementById("message").setValue("");
        this.draft = "";
        this.toggleRecognition();
    }

    private void recognized(String text) {
        Document document = this.getLinkedDocument();
        if (document == null || !(document.getElementById("message") instanceof AbstractText message)) return;
        // A delayed result must never overwrite a draft edited while recognition was in flight.
        if (!message.getValue().equals(this.recognitionDraft)) {
            this.recognitionStatus = "draft_changed";
            Element hint = document.getElementById("asr_status");
            if (hint != null) hint.setAttribute("title", text);
            return;
        }
        String value = (this.recognitionDraft.isBlank() ? "" : this.recognitionDraft + " ") + text.replace('\r', ' ').replace('\n', ' ');
        if (value.length() > 2000) {
            this.recognitionStatus = "length";
            return;
        }
        message.setValue(value);
        message.setSelectionRange(value.length(), value.length());
        message.focus();
        this.draft = value;
        this.recognitionStatus = "done";
        this.updateSuggestions();
        // Reuse normal submission so commands, pending requests and IME guards keep their behavior.
        if (RecognitionConfig.INSTANCE.get().autoSend() && this.minecraft.isWindowActive()) this.sendMessage();
    }

    public final void stopRecognition() {
        if (this.recognition != null) this.recognition.close();
        this.recognition = null;
        this.recognitionStatus = "idle";
        Document document = this.getLinkedDocument();
        if (document != null && document.getElementById("asr_status") != null)
            document.getElementById("asr_status").removeAttribute("title");
    }

    private void renderRecognition() {
        Document document = this.getLinkedDocument();
        if (document == null) return;
        Element toggle = document.getElementById("asr_toggle");
        if (toggle == null) return;
        boolean active = this.recognition != null && !this.recognition.finished();
        String status = this.recognitionStatus.equals("draft_changed") || this.recognitionStatus.equals("length")
                ? this.recognitionStatus : this.recognition == null ? this.recognitionStatus : this.recognition.status();
        boolean recognizing = active && status.equals("recognizing");
        boolean busy = AssistantClient.state().busy();
        String partial = this.recognition == null ? "" : this.recognition.intermediate();
        String rendered = status + ":" + active + ":" + busy + ":" + partial;
        if (rendered.equals(this.renderedRecognition)) return;
        this.renderedRecognition = rendered;
        boolean canFinish = active && !recognizing;
        String label = AssistantView.tr(recognizing ? "system.asr.status.recognizing"
                : canFinish ? "system.asr.ui.finish" : "system.asr.ui.record");
        toggle.setAttribute("title", label);
        toggle.setAttribute("aria-label", label);
        toggle.setAttribute("data-recording", Boolean.toString(canFinish && !busy));
        toggle.setDisabled(busy || recognizing);
        Element cancel = document.getElementById("asr_cancel");
        if (cancel != null) cancel.setInlineStyleProperty("display", active ? "block" : "none");
        Element hint = document.getElementById("asr_status");
        if (hint != null) {
            hint.setInlineStyleProperty("display", status.equals("idle") ? "none" : "block");
            AssistantView.text(hint, AssistantView.tr("system.asr.status." + status) + (active && !partial.isBlank() ? " · " + partial : ""));
        }
    }

    private static boolean isEnter(int key) {
        return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
    }

    private boolean imeOwnsKeys() {
        return this.preeditOverlay != null || this.compositionEnded != 0 && System.nanoTime() - this.compositionEnded < 150_000_000L;
    }

    private void inputKeyPressed(Element input, KeyEvent event) {
        if (this.minecraft.screen != this) return;
        boolean enter = isEnter(event.keyCode);
        boolean completionKey = event.keyCode == GLFW.GLFW_KEY_TAB || event.keyCode == GLFW.GLFW_KEY_UP || event.keyCode == GLFW.GLFW_KEY_DOWN;
        // Native IMEs process these keys first; never let AUI blur or submit while a candidate is confirmed.
        if (this.imeOwnsKeys() && (enter || completionKey || event.keyCode == GLFW.GLFW_KEY_ESCAPE)) {
            event.preventDefault();
            if (enter) this.enterDown = true;
            return;
        }
        if (enter) {
            event.preventDefault();
            if (this.enterDown) return;
            this.enterDown = true;
            Document document = this.getLinkedDocument();
            if (document == null) return;
            if (input == document.getElementById("message")) this.sendMessage();
            else {
                String buttonId = input.getAttribute("data-submit");
                Element button = buttonId == null || buttonId.isEmpty() ? null : document.getElementById(buttonId);
                if (button != null) button.click();
            }
            return;
        }
        Document document = this.getLinkedDocument();
        if (document == null || input != document.getElementById("message")) return;
        this.updateSuggestions();
        if (this.suggestions.isEmpty()) return;
        switch (event.keyCode) {
            case GLFW.GLFW_KEY_TAB -> {
                event.preventDefault();
                this.completeSuggestion(this.selectedSuggestion);
            }
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN -> {
                event.preventDefault();
                this.selectedSuggestion = Math.floorMod(this.selectedSuggestion + (event.keyCode == GLFW.GLFW_KEY_UP ? -1 : 1), this.suggestions.size());
                this.renderSuggestions();
            }
            case GLFW.GLFW_KEY_ESCAPE -> {
                event.preventDefault();
                this.dismissedDraft = input.getValue();
                this.suggestionState = null;
                this.updateSuggestions();
            }
        }
    }

    private void updateSuggestions() {
        Document document = this.getLinkedDocument();
        if (document == null || !(document.getElementById("message") instanceof AbstractText message)) return;
        this.draft = message.getValue();
        boolean eligible = (AssistantClient.state().mode() != ConversationMode.FREE || this.draft.stripLeading().startsWith("/"))
                && document.getFocusedElement() == message && !this.imeOwnsKeys();
        ClientPacketListener connection = this.minecraft.getConnection();
        SuggestionState state = new SuggestionState(this.draft, message.getCursor(), message.getSelectionStart(), message.getSelectionEnd(),
                AssistantClient.revision(), eligible, ClientModuleCaches.COMMAND.get().revision(), connection == null ? null : connection.getCommands());
        if (state.equals(this.suggestionState)) return;
        this.suggestionState = state;
        this.suggestions = List.of();
        boolean complete = eligible && message.getCursor() == this.draft.length() && !message.hasSelection() && !this.draft.equals(this.dismissedDraft);
        if (!this.draft.equals(this.dismissedDraft)) this.dismissedDraft = null;
        this.selectedSuggestion = 0;
        this.renderSuggestions();
        if (!complete) return;
        AssistantCommandSuggestions.find(this.draft, result -> this.minecraft.execute(() -> {
            // Server completions may arrive after editing, IME composition, reconnecting or rebuilding the page.
            if (this.minecraft.screen != this || this.getLinkedDocument() != document || this.minecraft.getConnection() != connection
                    || this.suggestionState != state || !message.getValue().equals(state.value())
                    || ClientModuleCaches.COMMAND.get().revision() != state.commandRevision()
                    || connection != null && connection.getCommands() != state.serverCommands()
                    || message.getCursor() != state.cursor() || message.hasSelection() || this.imeOwnsKeys()
                    || document.getFocusedElement() != message || AssistantClient.revision() != state.revision())
                return;
            if (this.suggestions.equals(result)) return;
            this.suggestions = result;
            this.selectedSuggestion = 0;
            this.renderSuggestions();
        }));
    }

    private void renderSuggestions() {
        Document document = this.getLinkedDocument();
        if (document == null) return;
        Element popup = document.getElementById("command_suggestions");
        if (popup == null) return;
        popup.setInnerHTML("");
        // Rebuild off-screen; the render phase anchors the independent overlay before showing it.
        this.showSuggestions(popup, false);
        this.suggestionArea = null;
        if (this.suggestions.isEmpty()) return;
        int start = Math.clamp(this.selectedSuggestion - 2, 0, Math.max(0, this.suggestions.size() - 6));
        for (int i = start; i < Math.min(start + 6, this.suggestions.size()); i++) {
            int index = i;
            Element row = AssistantView.element(document, "button", i == this.selectedSuggestion ? "command_option selected" : "command_option", this.suggestions.get(i).label());
            row.addEventListener("mousedown", event -> {
                event.preventDefault();
                // AUI focuses buttons before mousedown; restore the editor before the IME focus poll.
                document.getElementById("message").focus();
            });
            row.addEventListener("click", _ -> this.completeSuggestion(index));
            popup.appendChild(row);
        }
        popup.appendChild(AssistantView.element(document, "div", "command_hint", AssistantView.tr("system.ui.command_hint")));
    }

    private void positionSuggestions(Document document) {
        if (this.suggestions.isEmpty()) return;
        Element popup = document.getElementById("command_suggestions");
        Element message = document.getElementById("message");
        if (popup == null || message == null) return;
        Element.DOMRect bounds = AssistantGeometry.bounds(message);
        if (bounds == null) {
            this.showSuggestions(popup, false);
            this.suggestionArea = null;
            return;
        }
        int viewportWidth = document.getViewport().layoutWidth();
        int viewportHeight = document.getViewport().layoutHeight();
        int maxHeight = Math.max(0, (int) Math.floor(bounds.top - 12));
        if (document.getFocusedElement() != message || this.imeOwnsKeys() || bounds.width <= 0 || bounds.height <= 0 || maxHeight == 0) {
            this.showSuggestions(popup, false);
            this.suggestionArea = null;
            return;
        }
        int width = Math.clamp((int) Math.round(bounds.width), 1, Math.max(1, viewportWidth - 12));
        int left = Math.clamp((int) Math.floor(bounds.left), 6, Math.max(6, viewportWidth - width - 6));
        int bottom = Math.max(0, (int) Math.ceil(viewportHeight - bounds.top + 6));
        SuggestionArea area = new SuggestionArea(left, bottom, width, maxHeight);
        if (area.equals(this.suggestionArea)) return;
        this.suggestionArea = area;
        // All values use the owning document's CSS pixels, including after GUI scale or AUI zoom changes.
        popup.setInlineStyleProperty("left", left + "px");
        popup.setInlineStyleProperty("bottom", bottom + "px");
        popup.setInlineStyleProperty("width", width + "px");
        popup.setInlineStyleProperty("max-height", maxHeight + "px");
        this.showSuggestions(popup, true);
    }

    private void showSuggestions(Element popup, boolean shown) {
        popup.setInlineStyleProperty("display", shown ? "flex" : "none");
        popup.setTopLayer(shown);
        AssistantCardDisplay.suspend(this, shown);
    }

    private void closePopups() {
        if (this.backpack != null) this.backpack.close();
        if (this.modeSelector != null) {
            this.modeSelector.close();
            this.modeSelector = null;
        }
        Document document = this.getLinkedDocument();
        if (document != null && !document.isDisposed()) {
            Element popup = document.getElementById("command_suggestions");
            if (popup != null) this.showSuggestions(popup, false);
        }
        AssistantCardDisplay.suspend(this, false);
    }

    private void completeSuggestion(int index) {
        Document document = this.getLinkedDocument();
        if (document == null || this.imeOwnsKeys() || index < 0 || index >= this.suggestions.size()
                || !(document.getElementById("message") instanceof AbstractText message)) return;
        String value = this.suggestions.get(index).value();
        message.setRangeText(value, 0, message.getValue().length(), "end");
        message.focus();
        this.draft = message.getValue();
        this.dismissedDraft = null;
        this.suggestionState = null;
        this.updateSuggestions();
    }

    private void syncTextInputFocus() {
        Document document = this.getLinkedDocument();
        Element focused = document == null ? null : document.getFocusedElement();
        AbstractText next = focused instanceof AbstractText text && text.canEditText() ? text : null;
        if (next == this.textInput) return;
        boolean wasTyping = this.textInput != null;
        this.textInput = next;
        this.preeditOverlay = null;
        this.compositionEnded = 0;
        this.inputArea = null;
        // Moving between editable controls keeps the native IME session enabled.
        if (wasTyping == (next == null)) this.minecraft.onTextInputFocusChange(this, next != null);
    }

    private void clearTextInputFocus() {
        this.preeditOverlay = null;
        this.compositionEnded = 0;
        this.inputArea = null;
        if (this.textInput == null) return;
        this.textInput = null;
        this.minecraft.onTextInputFocusChange(this, false);
    }

    @Override
    public boolean preeditUpdated(@Nullable PreeditEvent event) {
        if (event == null && this.preeditOverlay != null) this.compositionEnded = System.nanoTime();
        this.preeditOverlay = event != null && this.textInput != null ? new IMEPreeditOverlay(event, this.font, this.font.lineHeight + 1) : null;
        this.updateSuggestions();
        return this.textInput != null || super.preeditUpdated(event);
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Document document = this.getLinkedDocument();
        if (document != null && !document.isDisposed()) {
            AssistantThemes.apply(document);
            if (!document.getLayout().needsInitialFullCommit() && !document.hasPendingRenderState())
                try (Document.ContextScope ignored = Document.withContext(document)) {
                    this.layoutReady(document);
                }
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.syncTextInputFocus();
        if (document == null) return;
        // Geometry queries can populate layout caches; always resolve them in this document's viewport.
        try (Document.ContextScope ignored = Document.withContext(document)) {
            this.positionSuggestions(document);
            AssistantItems.tooltip(document, graphics, mouseX, mouseY);
            if (this.textInput == null) return;
            Element.DOMRect bounds = AssistantGeometry.bounds(this.textInput);
            if (bounds == null || bounds.width <= 0 || bounds.height <= 0) return;
            Position start = document.documentToGuiPosition(new Position(bounds.left, bounds.top));
            Position end = document.documentToGuiPosition(new Position(bounds.right, bounds.bottom));
            int left = Math.clamp((int) Math.floor(start.x), 0, Math.max(0, this.width - 1));
            int top = Math.clamp((int) Math.floor(start.y), 0, Math.max(0, this.height - 1));
            int right = Math.clamp((int) Math.ceil(end.x), left + 1, Math.max(left + 1, this.width));
            int bottom = Math.clamp((int) Math.ceil(end.y), top + 1, Math.max(top + 1, this.height));
            if (this.preeditOverlay != null) {
                // The vanilla overlay sets its own hot area; a second rectangle here makes IMEs oscillate.
                this.inputArea = null;
                this.preeditOverlay.updateInputPosition(left, Math.max(top, bottom - this.font.lineHeight - 1));
                graphics.setPreeditOverlay(this.preeditOverlay);
            } else {
                InputArea area = new InputArea(left, top, right, bottom, this.minecraft.getWindow().getGuiScale());
                if (!area.equals(this.inputArea)) {
                    this.minecraft.textInputManager().setTextInputArea(left, top, right, bottom);
                    this.inputArea = area;
                }
            }
        }
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.@NonNull KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE && this.backpack != null && this.backpack.close()) return true;
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.closePopups();
        this.stopRecognition();
        this.stopSpeech();
        this.clearTextInputFocus();
        if (this.menu.containerId < 0) this.minecraft.setScreen(null);
        else super.onClose();
    }

    @Override
    public void removed() {
        Element message = this.getLinkedDocument() == null ? null : this.getLinkedDocument().getElementById("message");
        if (message != null) this.draft = message.getValue();
        if (this.minecraft.player != null && this.minecraft.player.containerMenu == this.menu) {
            ClientPacketListener connection = this.minecraft.getConnection();
            if (connection != null && connection.isAcceptingMessages())
                connection.send(new CloseAssistantC2SPayload(this.menu.containerId));
            this.minecraft.player.containerMenu = this.minecraft.player.inventoryMenu;
        }
        this.closePopups();
        this.backpack = null;
        this.stopRecognition();
        this.stopSpeech();
        this.clearTextInputFocus();
        super.removed();
    }
}
