package com.iafenvoy.system.data.condition;

import com.iafenvoy.saturn.data.condition.EntityCondition;
import com.iafenvoy.saturn.data.context.condition.EntityConditionContext;
import com.iafenvoy.system.assistant.AssistantServer;
import com.iafenvoy.system.module.ModuleStorage;
import com.iafenvoy.system.module.builtin.AdvancementSystemModule;
import com.iafenvoy.system.module.builtin.storage.AdvancementDataStorage;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public record HasFeatureCondition(Identifier feature) implements EntityCondition {
    public static final MapCodec<HasFeatureCondition> CODEC = Identifier.CODEC.fieldOf("feature")
            .xmap(HasFeatureCondition::new, HasFeatureCondition::feature);

    @Override
    public @NonNull MapCodec<HasFeatureCondition> codec() {
        return CODEC;
    }

    @Override
    public boolean test(EntityConditionContext context) {
        if (!(context.entity() instanceof ServerPlayer player)) return false;
        AssistantServer runtime = AssistantServer.get(player.level().getServer());
        if (runtime == null) return false;
        UUID uuid = player.getUUID();
        ModuleStorage<AdvancementDataStorage> storage = AdvancementSystemModule.STORAGE;
        return runtime.engine().playerStore(uuid).readLoaded(uuid, data -> data.bound()
                && data.moduleData.get(storage.owner(), storage.type())
                .map(value -> value.hasUnlocked(this.feature.toString())).orElse(false)).orElse(false);
    }
}
