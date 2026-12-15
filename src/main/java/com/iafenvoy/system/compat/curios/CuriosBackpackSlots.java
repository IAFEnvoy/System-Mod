package com.iafenvoy.system.compat.curios;

import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.api.BackpackSlots;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;
import top.theillusivec4.curios.common.inventory.CurioSlot;

import java.util.ArrayList;
import java.util.List;

/** Loaded from the common entrypoint when Curios is installed. */
public final class CuriosBackpackSlots {
    private CuriosBackpackSlots() {
    }

    public static void register() {
        BackpackSlots.register(Identifier.fromNamespaceAndPath(SystemMod.MOD_ID, "curios"), CuriosBackpackSlots::slots);
    }

    private static List<BackpackSlots.Entry> slots(ServerPlayer player) {
        List<BackpackSlots.Entry> slots = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> inventory.getCurios().forEach((id, handler) -> {
            if (!handler.isVisible()) return;
            Component label = Component.translatableWithFallback("curios.identifier." + id, id);
            Component cosmetic = Component.translatable("system.backpack.cosmetic", label);
            int size = handler.getSlots();
            for (int index = 0; index < size; index++)
                slots.add(new BackpackSlots.Entry(label, new BackpackCurioSlot(player, handler, id, index, false)));
            if (handler.hasCosmetic())
                for (int index = 0; index < size; index++)
                    slots.add(new BackpackSlots.Entry(cosmetic, new BackpackCurioSlot(player, handler, id, index, true)));
        }));
        return slots;
    }

    private static final class BackpackCurioSlot extends CurioSlot {
        private final ServerPlayer player;
        private final ICurioStacksHandler group;
        private final IDynamicStackHandler storage;
        private final String id;
        private final int localIndex;
        private final boolean cosmetic;

        private BackpackCurioSlot(ServerPlayer player, ICurioStacksHandler group, String id, int localIndex, boolean cosmetic) {
            super(player, cosmetic ? group.getCosmeticStacks() : group.getStacks(), localIndex,
                    id, 0, 0, group.getRenders(), group.getActiveStates(), group.canToggleRendering(), cosmetic);
            this.player = player;
            this.group = group;
            this.storage = cosmetic ? group.getCosmeticStacks() : group.getStacks();
            this.id = id;
            this.localIndex = localIndex;
            this.cosmetic = cosmetic;
        }

        @Override
        public boolean isActive() {
            return CuriosApi.getCuriosInventory(this.player).map(inventory -> inventory.getCurios().get(this.id) == this.group).orElse(false)
                    && this.group.isVisible() && this.localIndex < this.group.getSlots()
                    && this.localIndex < this.storage.getSlots()
                    && (this.cosmetic ? this.group.hasCosmetic() && this.group.getCosmeticStacks() == this.storage : this.group.getStacks() == this.storage);
        }

        @Override
        public SlotContext getSlotContext() {
            return new SlotContext(this.id, this.player, this.localIndex, this.cosmetic, this.cosmetic || this.getRenderStatus());
        }

        @Override
        public @NonNull ItemStack getItem() {
            return this.isActive() ? super.getItem() : ItemStack.EMPTY;
        }

        @Override
        public boolean mayPickup(@NonNull Player player) {
            return this.isActive() && super.mayPickup(player);
        }

        @Override
        public boolean mayPlace(@NonNull ItemStack stack) {
            return this.isActive() && super.mayPlace(stack);
        }
    }
}
