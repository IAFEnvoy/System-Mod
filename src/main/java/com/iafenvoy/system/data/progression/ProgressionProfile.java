package com.iafenvoy.system.data.progression;

import com.iafenvoy.saturn.data.condition.EntityCondition;
import com.iafenvoy.saturn.util.formula.FormulaContext;
import com.iafenvoy.system.event.PlayerProgressionEvent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public record ProgressionProfile(ProgressionSettings settings, List<Stage> stages) {
    public static final Codec<ProgressionProfile> CODEC = RecordCodecBuilder.create(i -> i.group(
            ProgressionSettings.CODEC.optionalFieldOf("settings", ProgressionSettings.DEFAULT).forGetter(ProgressionProfile::settings),
            Stage.CODEC.listOf(0, 64).optionalFieldOf("stages", List.of()).forGetter(ProgressionProfile::stages)
    ).apply(i, ProgressionProfile::new));

    public ProgressionProfile {
        stages = List.copyOf(stages);
    }

    public ProgressionProfile(ProgressionSettings settings) {
        this(settings, List.of());
    }

    public ProgressionProfile withUpperFactor(double upper) {
        return new ProgressionProfile(new ProgressionSettings(this.settings.percentile(),
                Math.min(this.settings.lowerFactor(), upper), upper, this.settings.recipes()), this.stages);
    }

    public void calibrate(ServerPlayer player, PlayerProgressionEvent event) {
        if (this.stages.isEmpty()) return;
        FormulaContext context = FormulaContext.of(player);
        for (Stage stage : this.stages)
            if (stage.condition().test(player, context)) {
                event.calibrate(stage.scale(), stage.minimum(), stage.maximum());
                return;
            }
    }

    public record Stage(EntityCondition condition, double scale, double minimum, double maximum) {
        public static final Codec<Stage> CODEC = RecordCodecBuilder.<Stage>create(i -> i.group(
                EntityCondition.optionalCodec("condition").forGetter(Stage::condition),
                Codec.doubleRange(Double.MIN_NORMAL, Double.MAX_VALUE).optionalFieldOf("scale", 1.0).forGetter(Stage::scale),
                Codec.doubleRange(0, Double.MAX_VALUE).optionalFieldOf("minimum", 0.0).forGetter(Stage::minimum),
                Codec.doubleRange(0, Double.MAX_VALUE).optionalFieldOf("maximum", Double.MAX_VALUE).forGetter(Stage::maximum)
        ).apply(i, Stage::new)).validate(stage -> stage.minimum() <= stage.maximum() ? DataResult.success(stage)
                : DataResult.error(() -> "Progression stage minimum must not exceed its maximum"));
    }
}
