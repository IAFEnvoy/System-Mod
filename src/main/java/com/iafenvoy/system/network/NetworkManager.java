package com.iafenvoy.system.network;

import com.iafenvoy.assistant.network.AssistantChannel;
import com.iafenvoy.system.SystemMod;
import com.iafenvoy.system.data.item.ItemSearchBatch;
import com.iafenvoy.system.network.payload.CloseAssistantC2SPayload;
import com.iafenvoy.system.network.payload.DisplayCardC2SPayload;
import com.iafenvoy.system.network.payload.OpenAssistantC2SPayload;
import com.iafenvoy.system.network.payload.SelectAssistantCardC2SPayload;
import com.iafenvoy.system.network.payload.DisplayCardsS2CPayload;
import com.iafenvoy.system.network.payload.TokenUsageRequestC2SPayload;
import com.iafenvoy.system.network.payload.TokenUsageResponseS2CPayload;
import com.iafenvoy.system.network.payload.WorldPanelC2SPayload;
import com.iafenvoy.system.network.payload.WorldPanelPolicyS2CPayload;
import com.iafenvoy.system.network.payload.WorldPanelS2CPayload;
import com.iafenvoy.system.screen.AssistantWorldPanels;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.MainThreadPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Wire registration only; processing and connection state belong to the side handlers.
 */
@EventBusSubscriber
public final class NetworkManager {
    public static final AssistantChannel<ItemSearchBatch> ASSISTANT = new AssistantChannel<>(SystemMod.MOD_ID, ItemSearchBatch.STREAM_CODEC);

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("9");
        ASSISTANT.register(registrar, ServerNetworkHandler::handleAssistantRequest, ServerNetworkHandler::assistantError);
        registrar
                .playToServer(CloseAssistantC2SPayload.TYPE, CloseAssistantC2SPayload.CODEC, new MainThreadPayloadHandler<>(ServerNetworkHandler::handleCloseAssistant))
                .playToServer(OpenAssistantC2SPayload.TYPE, OpenAssistantC2SPayload.CODEC, new MainThreadPayloadHandler<>(ServerNetworkHandler::handleOpenAssistant))
                .playToServer(SelectAssistantCardC2SPayload.TYPE, SelectAssistantCardC2SPayload.CODEC, new MainThreadPayloadHandler<>(ServerNetworkHandler::handleSelectAssistantCard))
                .playToServer(TokenUsageRequestC2SPayload.TYPE, TokenUsageRequestC2SPayload.CODEC, new MainThreadPayloadHandler<>(ServerNetworkHandler::handleTokenUsageRequest))
                .playToServer(DisplayCardC2SPayload.TYPE, DisplayCardC2SPayload.CODEC, new MainThreadPayloadHandler<>(ServerNetworkHandler::handleDisplayCard))
                .playToServer(WorldPanelC2SPayload.TYPE, WorldPanelC2SPayload.CODEC, new MainThreadPayloadHandler<>(ServerWorldPanels::receive))
                .playToClient(WorldPanelS2CPayload.TYPE, WorldPanelS2CPayload.CODEC)
                .playToClient(WorldPanelPolicyS2CPayload.TYPE, WorldPanelPolicyS2CPayload.CODEC)
                .playToClient(DisplayCardsS2CPayload.TYPE, DisplayCardsS2CPayload.CODEC)
                .playToClient(TokenUsageResponseS2CPayload.TYPE, TokenUsageResponseS2CPayload.CODEC);
    }

    /**
     * Resolve client handlers only on the physical client, keeping dedicated servers free of UI classes.
     */
    @EventBusSubscriber(Dist.CLIENT)
    public static final class ClientRegistration {
        @SubscribeEvent
        public static void register(RegisterClientPayloadHandlersEvent event) {
            ASSISTANT.registerClient(event, ClientNetworkHandler::handleAssistantResponse);
            event.register(DisplayCardsS2CPayload.TYPE, new MainThreadPayloadHandler<>(ClientNetworkHandler::handleDisplayCards));
            event.register(TokenUsageResponseS2CPayload.TYPE, new MainThreadPayloadHandler<>(ClientNetworkHandler::handleTokenUsageResponse));
            event.register(WorldPanelS2CPayload.TYPE, new MainThreadPayloadHandler<>((payload, _) -> AssistantWorldPanels.receive(payload)));
            event.register(WorldPanelPolicyS2CPayload.TYPE, new MainThreadPayloadHandler<>((payload, _) -> AssistantWorldPanels.publicAllowed(payload.allowed())));
        }
    }
}
