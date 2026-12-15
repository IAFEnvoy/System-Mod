package com.iafenvoy.system.registry;

import com.iafenvoy.system.screen.gui.AssistantInputScreen;
import com.iafenvoy.system.screen.gui.AssistantScreen;
import com.iafenvoy.system.screen.gui.AssistantSimpleScreen;
import com.iafenvoy.system.screen.menu.AssistantMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(Dist.CLIENT)
public final class SystemRenderers {
    @SubscribeEvent
    public static void registerScreen(RegisterMenuScreensEvent event) {
        event.<AssistantMenu, AssistantInputScreen>register(SystemMenus.ASSISTANT.get(), (menu, inventory, title) ->
                menu.simple() ? new AssistantSimpleScreen(menu, inventory, title) : new AssistantScreen(menu, inventory, title));
    }
}
