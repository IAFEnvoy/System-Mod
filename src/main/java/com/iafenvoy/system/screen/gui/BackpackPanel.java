package com.iafenvoy.system.screen.gui;

import com.iafenvoy.system.screen.AssistantCardDisplay;
import com.iafenvoy.system.screen.AssistantGeometry;
import com.iafenvoy.system.screen.menu.AssistantMenu;
import com.sighs.apricityui.dom.SlotContentRules;
import com.sighs.apricityui.element.Container;
import com.sighs.apricityui.element.Slot;
import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.layout.Position;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static com.iafenvoy.system.screen.gui.AssistantView.display;
import static com.iafenvoy.system.screen.gui.AssistantView.element;
import static com.iafenvoy.system.screen.gui.AssistantView.tr;

/** Positions the assistant menu's inventory slots above the composer. */
final class BackpackPanel {
    private static final int COLUMNS = 9;
    private static final int PANEL_WIDTH = 380;
    private static final int EDGE = 6;

    private final Document document;
    private final Element trigger;
    private final Element panel;
    private boolean open;
    private Area area;

    BackpackPanel(Document document, Element trigger, Element panel, AssistantMenu menu) {
        this.document = document;
        this.trigger = trigger;
        this.panel = panel;
        Element other = document.getElementById(AssistantMenu.OTHER);
        Element inventory = document.getElementById("backpack_inventory");
        Element hotbar = document.getElementById("backpack_hotbar");
        addRows(document, other, 0, menu.labels().size(), menu.labels());
        int hotbarSize = Inventory.getSelectionSize();
        addRows(document, inventory, hotbarSize, Inventory.INVENTORY_SIZE - hotbarSize, List.of());
        addRows(document, hotbar, 0, hotbarSize, List.of());
        String label = tr("system.backpack.open");
        trigger.setAttribute("title", label);
        trigger.setAttribute("aria-label", label);
        panel.setAttribute("aria-label", label);
        trigger.addEventListener("click", _ -> {
            if (this.open) this.close();
            else if (Minecraft.getInstance().player != null) {
                this.open = true;
                this.trigger.setAttribute("aria-expanded", "true");
                this.position();
            }
        });
        document.addEventListener("click", event -> {
            if (this.open && event.target instanceof Element target
                    && !this.trigger.contains(target) && !this.panel.contains(target)) this.close();
        });
    }

    boolean matches(Element trigger, Element panel) {
        return this.trigger == trigger && this.panel == panel;
    }

    void position() {
        if (!this.open) return;
        Element.DOMRect bounds = AssistantGeometry.bounds(this.trigger);
        if (bounds == null) return;
        int width = Math.min(PANEL_WIDTH, Math.max(1, this.document.getViewport().layoutWidth() - 2 * EDGE));
        int left = Math.clamp((int) Math.floor(bounds.right) - width, EDGE,
                Math.max(EDGE, this.document.getViewport().layoutWidth() - width - EDGE));
        int bottom = (int) Math.ceil(this.document.getViewport().layoutHeight() - bounds.top + EDGE);
        int maxHeight = Math.max(1, (int) Math.floor(bounds.top - 2 * EDGE));
        Area next = new Area(left, bottom, width, maxHeight);
        if (next.equals(this.area)) return;
        this.area = next;
        this.panel.setInlineStyleProperty("left", left + "px");
        this.panel.setInlineStyleProperty("bottom", bottom + "px");
        this.panel.setInlineStyleProperty("width", width + "px");
        this.panel.setInlineStyleProperty("max-height", maxHeight + "px");
        display(this.panel, "block");
        this.panel.setTopLayer(true);
        AssistantCardDisplay.suspend(this, true);
    }

    boolean close() {
        if (!this.open) return false;
        this.open = false;
        this.area = null;
        if (!this.document.isDisposed()) {
            this.trigger.setAttribute("aria-expanded", "false");
            display(this.panel, "none");
            this.panel.setTopLayer(false);
        }
        AssistantCardDisplay.suspend(this, false);
        return true;
    }

    static Container container(Document document, String id, String css) {
        Container container = new Container(document);
        container.setAttribute("id", id);
        container.setClassName(css);
        return container;
    }

    static void addRows(Document document, Element group, int first, int size, List<Component> labels) {
        if (group == null) return;
        group.setInnerHTML("");
        for (int start = 0; start < size; start += COLUMNS) {
            Element row = group.appendChild(element(document, "div", "backpack_row", ""));
            for (int index = start; index < Math.min(size, start + COLUMNS); index++) {
                Slot slot = new InventorySlot(document);
                slot.setAttribute("index", Integer.toString(first + index));
                slot.setAttribute("interactive", "true");
                slot.setClassName("backpack_slot");
                if (index < labels.size()) slot.setAttribute("title", labels.get(index).getString());
                row.appendChild(slot);
                SlotContentRules.ensureDirectItem(slot);
            }
        }
    }

    private static final class InventorySlot extends Slot {
        private InventorySlot(Document document) {
            super(document);
        }

        @Override
        public boolean containsSlotPoint(double mouseX, double mouseY) {
            // AUI's menu bounds can also match slots clipped by scrolling or covered by the backpack.
            return super.containsSlotPoint(mouseX, mouseY)
                    && this.document.hitTest(new Position(mouseX, mouseY)) == this;
        }
    }

    private record Area(int left, int bottom, int width, int maxHeight) {
    }
}
