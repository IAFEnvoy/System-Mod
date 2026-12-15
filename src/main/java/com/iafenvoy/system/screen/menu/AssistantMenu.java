package com.iafenvoy.system.screen.menu;

import com.iafenvoy.system.api.BackpackSlots;
import com.iafenvoy.system.api.CardSlots;
import com.iafenvoy.system.assistant.ServerCards;
import com.iafenvoy.system.data.card.CardReference;
import com.iafenvoy.system.data.output.SpaceOutput;
import com.iafenvoy.system.registry.SystemMenus;
import com.sighs.apricityui.container.SlotLayout;
import com.sighs.apricityui.container.bind.ContainerBindType;
import com.sighs.apricityui.container.datasource.ContainerDataSource;
import com.sighs.apricityui.container.filter.FilterUtil;
import com.sighs.apricityui.screen.ApricityContainerMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AssistantMenu extends ApricityContainerMenu {
    public static final String OTHER = "backpack_other";
    public static final String PLAYER = "backpack_player";
    private static final List<String> EQUIPMENT = List.of("head", "chest", "legs", "feet", "offhand");
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Component>> LABELS = ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list());
    private final List<Component> labels;
    private final List<BackpackSlots.Entry> other;
    private final List<CardBank> cards;
    private final String draft;
    private final String page;
    private final Selection selection;
    private final @Nullable SpaceCardInventory space;
    private final int inventoryStart;
    private @Nullable Slot pickupAllSource;
    private boolean quickCraftIncludesSpace;

    public AssistantMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(id, inventory, buf);
        this.draft = buf.readUtf(4000);
        this.page = buf.readUtf(128);
        this.labels = LABELS.decode(buf);
        this.other = List.of();
        this.cards = List.of();
        this.selection = new Selection();
        this.space = null;
        this.inventoryStart = this.slots.size() - Inventory.INVENTORY_SIZE;
    }

    public AssistantMenu(Inventory inventory, String template) {
        super(-1, inventory, SlotLayout.createUiOnly(template));
        this.draft = "";
        this.page = "";
        this.labels = List.of();
        this.other = List.of();
        this.cards = List.of();
        this.selection = new Selection();
        this.space = null;
        this.inventoryStart = 0;
    }

    public AssistantMenu(int id, ServerPlayer player, boolean simple, String draft, String page) {
        this(id, player, draft, page, prepare(player, simple));
    }

    private AssistantMenu(int id, ServerPlayer player, String draft, String page, Setup setup) {
        super(id, player.getInventory(), setup.layout, setup.sources, Map.of(), player);
        this.draft = draft;
        this.page = page;
        this.other = setup.other;
        this.labels = this.other.stream().map(BackpackSlots.Entry::label).toList();
        this.cards = setup.cards;
        this.selection = setup.selection;
        this.space = setup.space;
        this.inventoryStart = this.slots.size() - Inventory.INVENTORY_SIZE;
    }

    @Override
    public @NonNull MenuType<?> getType() {
        return SystemMenus.ASSISTANT.get();
    }

    public void write(RegistryFriendlyByteBuf buf) {
        this.getLayout().write(buf);
        buf.writeUtf(this.draft, 4000);
        buf.writeUtf(this.page, 128);
        LABELS.encode(buf, this.labels);
    }

    public String draft() {
        return this.draft;
    }

    public String page() {
        return this.page;
    }

    public boolean simple() {
        return this.getTemplatePath().equals("system/assistant-simple.html");
    }

    public List<Component> labels() {
        return this.labels;
    }

    public void select(@Nullable CardReference reference) {
        this.selection.reference = reference;
        this.resetQuickCraft();
        this.quickCraftIncludesSpace = false;
    }

    @Override
    public void broadcastChanges() {
        if (this.space != null) this.space.loadIfReady();
        super.broadcastChanges();
    }

    @Override
    public void clicked(int index, int button, @NonNull ContainerInput input, @NonNull Player player) {
        // Inactive banks can receive stale clicks while a new reply is being displayed.
        if (index >= 0 && (index >= this.slots.size() || !this.getSlot(index).isActive())) return;
        boolean changesSpace = this.space != null && this.mayChangeSpace(index, button, input, player);
        if (this.space != null && changesSpace && this.space.active()) {
            if (!this.space.click(() -> this.clickSlot(index, button, input, player))) this.resetQuickCraft();
        } else this.clickSlot(index, button, input, player);
    }

    private boolean mayChangeSpace(int index, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.QUICK_CRAFT && getQuickcraftHeader(button) == 1) {
            this.quickCraftIncludesSpace |= index >= 0 && this.getSlot(index).container == this.space;
            return false;
        }
        boolean draggedToSpace = this.quickCraftIncludesSpace;
        this.quickCraftIncludesSpace = false;
        if (input == ContainerInput.QUICK_CRAFT) return getQuickcraftHeader(button) == 2 && draggedToSpace;
        if (index < 0) return false;
        if (this.getSlot(index).container == this.space) return true;
        return input == ContainerInput.QUICK_MOVE && !this.isCardSlot(index)
                && ServerCards.latestType(player.getUUID(), this.selection.reference, SpaceOutput.class);
    }

    private void clickSlot(int index, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.PICKUP_ALL && index >= 0) {
            this.pickupAllSource = this.getSlot(index);
            try {
                super.clicked(index, button, input, player);
            } finally {
                this.pickupAllSource = null;
            }
        } else super.clicked(index, button, input, player);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.isActive() && super.canDragTo(slot);
    }

    @Override
    public boolean canTakeItemForPickAll(@NonNull ItemStack stack, Slot slot) {
        if (!slot.isActive() || !super.canTakeItemForPickAll(stack, slot)) return false;
        if (this.pickupAllSource == null) return true;
        if (this.isCardSlot(this.pickupAllSource.index)) return this.pickupAllSource.container == slot.container;
        return !this.isCardSlot(slot.index);
    }

    private boolean isCardSlot(int index) {
        return index >= this.labels.size() && index < this.inventoryStart;
    }

    @Override
    public @NonNull ItemStack quickMoveStack(@NonNull Player player, int index) {
        if (!(player instanceof ServerPlayer) || index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
        Slot source = this.getSlot(index);
        if (!source.isActive() || !source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack original = source.getItem().copy();
        ItemStack remainder = original.copy();
        if (this.isCardSlot(index)) {
            int hotbarStart = this.inventoryStart + Inventory.INVENTORY_SIZE - Inventory.getSelectionSize();
            remainder = insert(remainder, this.slots.subList(hotbarStart, this.slots.size()));
            remainder = insert(remainder, this.slots.subList(this.inventoryStart, hotbarStart));
            List<Slot> extras = this.other.stream().filter(BackpackSlots.Entry::allowCardShift).map(BackpackSlots.Entry::slot).toList();
            remainder = insert(remainder, extras);
        } else {
            for (CardBank card : this.cards) {
                if (!card.provider.allowBackpackShift() || !ServerCards.latestType(player.getUUID(), this.selection.reference, card.provider.type()))
                    continue;
                remainder = insert(remainder, this.slots.subList(card.start, card.end));
                break;
            }
        }
        if (remainder.getCount() == original.getCount()) return ItemStack.EMPTY;
        source.setByPlayer(remainder, original);
        source.onTake(player, original.copyWithCount(original.getCount() - remainder.getCount()));
        return original;
    }

    private static ItemStack insert(ItemStack stack, List<Slot> destinations) {
        for (boolean fillEmpty : new boolean[]{false, true}) {
            for (Slot slot : destinations) {
                if (stack.isEmpty()) return ItemStack.EMPTY;
                if (slot.isActive() && slot.getItem().isEmpty() == fillEmpty) stack = slot.safeInsert(stack);
            }
        }
        return stack;
    }

    private static Setup prepare(ServerPlayer player, boolean simple) {
        List<BackpackSlots.Entry> other = new ArrayList<>();
        for (int i = 0; i < EQUIPMENT.size(); i++) {
            int index = i == EQUIPMENT.size() - 1 ? InventoryMenu.SHIELD_SLOT : InventoryMenu.ARMOR_SLOT_START + i;
            Slot vanilla = player.inventoryMenu.getSlot(index);
            other.add(new BackpackSlots.Entry(Component.translatable("system.backpack.slot." + EQUIPMENT.get(i)), new EquipmentSlot(vanilla)));
        }
        other.addAll(BackpackSlots.collect(player));
        List<SlotLayout.ContainerEntry> layout = new ArrayList<>();
        Map<String, ContainerDataSource> sources = new LinkedHashMap<>();
        List<CardBank> cards = new ArrayList<>();
        Selection selection = new Selection();
        SpaceCardInventory space = null;
        addPool(layout, sources, OTHER, 0, other.stream().map(BackpackSlots.Entry::slot).toList());
        int next = other.size();
        for (CardSlots.Provider provider : CardSlots.providers()) {
            Container container = provider.container().apply(player);
            if (container == null || container.getContainerSize() == 0) continue;
            if (container instanceof SpaceCardInventory spaceInventory) space = spaceInventory;
            List<Slot> bank = new ArrayList<>();
            for (int i = 0; i < container.getContainerSize(); i++)
                bank.add(new CardSlot(container, i, player, provider));
            addPool(layout, sources, provider.group(), next, bank);
            cards.add(new CardBank(provider, next, next + bank.size()));
            next += bank.size();
        }
        layout.add(new SlotLayout.ContainerEntry(PLAYER, ContainerBindType.PLAYER, next, Inventory.INVENTORY_SIZE, false));
        return new Setup(new SlotLayout(simple ? "system/assistant-simple.html" : "system/assistant.html", layout), sources, other, cards, selection, space);
    }

    private static void addPool(List<SlotLayout.ContainerEntry> layout, Map<String, ContainerDataSource> sources, String id, int start, List<Slot> slots) {
        layout.add(new SlotLayout.ContainerEntry(id, ContainerBindType.SAVED_DATA, start, slots.size(), false));
        sources.put(id, new ContainerDataSource() {
            @Override
            public ContainerBindType bindType() {
                return ContainerBindType.SAVED_DATA;
            }

            @Override
            public int capacity() {
                return slots.size();
            }

            @Override
            public Slot createSlot(int index, int x, int y, FilterUtil filter) {
                return slots.get(index);
            }
        });
    }

    private static final class Selection {
        private @Nullable CardReference reference;
    }

    private record Setup(SlotLayout layout, Map<String, ContainerDataSource> sources, List<BackpackSlots.Entry> other,
                         List<CardBank> cards, Selection selection, @Nullable SpaceCardInventory space) {
    }

    private record CardBank(CardSlots.Provider provider, int start, int end) {
    }

    private static final class CardSlot extends Slot {
        private final ServerPlayer player;
        private final CardSlots.Provider provider;

        private CardSlot(Container container, int index, ServerPlayer player, CardSlots.Provider provider) {
            super(container, index, 0, 0);
            this.player = player;
            this.provider = provider;
        }

        @Override
        public boolean isActive() {
            return this.container.stillValid(this.player) && ServerCards.hasType(this.player.getUUID(), this.provider.type());
        }

        @Override
        public boolean mayPickup(@NonNull Player player) {
            return this.isActive() && super.mayPickup(player);
        }

        @Override
        public boolean mayPlace(@NonNull ItemStack stack) {
            return this.isActive() && this.container.canPlaceItem(this.getContainerSlot(), stack);
        }
    }

    private static final class EquipmentSlot extends Slot {
        private final Slot original;

        private EquipmentSlot(Slot original) {
            super(original.container, original.getContainerSlot(), 0, 0);
            this.original = original;
        }

        @Override
        public boolean mayPickup(@NonNull Player player) {
            return this.original.mayPickup(player);
        }

        @Override
        public boolean mayPlace(@NonNull ItemStack stack) {
            return this.original.mayPlace(stack);
        }

        @Override
        public int getMaxStackSize(@NonNull ItemStack stack) {
            return this.original.getMaxStackSize(stack);
        }

        @Override
        public void setByPlayer(@NonNull ItemStack stack, @NonNull ItemStack previous) {
            this.original.setByPlayer(stack, previous);
        }
    }
}
