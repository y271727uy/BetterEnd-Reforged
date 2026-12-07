package org.betterx.betterend.mixin.common;

import org.betterx.betterend.config.Configs;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.function.Predicate;

@Mixin(Structure.class)
public abstract class StructureMixin {
    // Per-instance cache: a static map keyed by Structure kept every world's instances alive.
    @Unique
    private volatile Boolean be_enabled;

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void be_skipDisabledStructure(
            RegistryAccess registryAccess,
            ChunkGenerator chunkGenerator,
            BiomeSource biomeSource,
            RandomState randomState,
            StructureTemplateManager structureTemplateManager,
            long seed,
            ChunkPos chunkPos,
            int references,
            LevelHeightAccessor heightAccessor,
            Predicate<Holder<Biome>> validBiome,
            CallbackInfoReturnable<StructureStart> cir
    ) {
        Boolean enabled = be_enabled;
        if (enabled == null) {
            Optional<ResourceKey<Structure>> key = registryAccess
                    .registryOrThrow(Registries.STRUCTURE)
                    .getResourceKey((Structure) (Object) this);
            enabled = key.isEmpty() || Configs.isStructureEnabled(key.get().location());
            be_enabled = enabled;
        }
        if (!enabled) {
            cir.setReturnValue(StructureStart.INVALID_START);
        }
    }
}
