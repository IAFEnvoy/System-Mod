package com.iafenvoy.system.itemsource;

import com.iafenvoy.system.assistant.catalog.CatalogAccess;
import com.iafenvoy.system.registry.SystemResourceKeys;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.util.List;

final class PackItemSourceProvider implements ItemSourceProvider {
    @Override
    public Identifier id() {
        return Identifier.parse("system:pack");
    }

    @Override
    public List<ItemSource> find(ServerLevel level, Item item) {
        // This provider requires a requester to evaluate its conditions.
        return List.of();
    }

    @Override
    public List<ItemSource> find(ServerPlayer player, Item item) {
        return player.registryAccess().lookupOrThrow(SystemResourceKeys.ITEM_SOURCE).listElements()
                .filter(holder -> holder.value().produces(item))
                .filter(holder -> CatalogAccess.visible(player, holder.value()) && CatalogAccess.usable(player, holder.value()))
                .map(holder -> holder.value().snapshot(holder.key().identifier())).toList();
    }
}
