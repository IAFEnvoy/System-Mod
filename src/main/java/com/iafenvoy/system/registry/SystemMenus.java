package com.iafenvoy.system.registry;

import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.screen.menu.AssistantMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SystemMenus {
    public static final DeferredRegister<MenuType<?>> REGISTRY = DeferredRegister.create(Registries.MENU, SystemMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<AssistantMenu>> ASSISTANT = REGISTRY.register("assistant", () -> IMenuTypeExtension.create(AssistantMenu::new));
}
