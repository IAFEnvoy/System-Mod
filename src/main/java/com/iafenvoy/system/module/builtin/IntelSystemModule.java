package com.iafenvoy.system.module.builtin;

import com.iafenvoy.assistant.module.AgentModule;
import com.iafenvoy.saturn.util.codec.RegistryCodecs;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.assistant.knowledge.IntelCatalog;
import com.iafenvoy.system.data.card.CardUpdate;
import com.iafenvoy.system.data.catalog.IntelEntry;
import com.iafenvoy.system.module.CatalogModule;
import com.iafenvoy.system.module.ModuleContext;
import com.iafenvoy.system.module.builtin.knowledge.IntelModule;
import com.iafenvoy.system.registry.SystemResourceKeys;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.List;
import java.util.Optional;

public record IntelSystemModule(Optional<List<Either<ResourceKey<IntelEntry>, TagKey<IntelEntry>>>> entries) implements CatalogModule<IntelEntry> {
    public static final MapCodec<IntelSystemModule> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RegistryCodecs.keyOrTagList(SystemResourceKeys.INTEL_ENTRY).optionalFieldOf("entries").forGetter(IntelSystemModule::entries)
    ).apply(i, IntelSystemModule::new));

    public IntelSystemModule {
        entries = entries.map(List::copyOf);
    }

    @Override
    public MapCodec<IntelSystemModule> codec() {
        return CODEC;
    }

    @Override
    public ResourceKey<Registry<IntelEntry>> catalog() {
        return SystemResourceKeys.INTEL_ENTRY;
    }

    @Override
    public Optional<List<Either<ResourceKey<IntelEntry>, TagKey<IntelEntry>>>> options() {
        return this.entries;
    }

    @Override
    public List<AgentModule<?, ExecutionContext, CardUpdate>> workflows(ModuleContext context) {
        return List.of(new IntelModule(IntelCatalog.service(context)));
    }
}
