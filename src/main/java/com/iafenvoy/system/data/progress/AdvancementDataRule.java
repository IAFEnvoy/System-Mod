package com.iafenvoy.system.data.progress;

import com.iafenvoy.assistant.action.AgentAction;
import com.iafenvoy.saturn.data.trigger.Trigger;
import com.iafenvoy.saturn.data.trigger.builtin.AdvancementCompletedTrigger;
import com.iafenvoy.system.config.AdvancementRule;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

public record AdvancementDataRule(AdvancementCompletedTrigger trigger, AgentAction action, boolean enabled) {
    private static final Codec<AdvancementCompletedTrigger> TRIGGER = Trigger.CODEC.comapFlatMap(
            value -> value instanceof AdvancementCompletedTrigger trigger && trigger.advancement().isPresent()
                    ? DataResult.success(trigger)
                    : DataResult.error(() -> "Expected saturn:advancement_completed with an explicit advancement ID"),
            trigger -> trigger);

    public static final Codec<AdvancementDataRule> CODEC = RecordCodecBuilder.create(i -> i.group(
            TRIGGER.fieldOf("trigger").forGetter(AdvancementDataRule::trigger),
            AgentAction.CODEC.fieldOf("action").forGetter(AdvancementDataRule::action),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(AdvancementDataRule::enabled)
    ).apply(i, AdvancementDataRule::new));

    public AdvancementRule bind(Identifier id) {
        return new AdvancementRule(id, this.trigger.advancement().orElseThrow(), this.action);
    }
}
