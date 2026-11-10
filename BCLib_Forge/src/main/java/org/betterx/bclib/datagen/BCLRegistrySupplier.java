package org.betterx.bclib.datagen;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.api.v2.levelgen.biomes.BCLBiomeRegistry;
import org.betterx.bclib.api.v2.levelgen.biomes.BiomeData;
import org.betterx.bclib.api.v3.datagen.RegistrySupplier;
import org.betterx.bclib.datagen.preset.WorldPresetDataProvider;
import org.betterx.bclib.datagen.worldgen.BiomeDatagenProvider;
import org.betterx.bclib.datagen.worldgen.NoiseTypesDataProvider;
import org.betterx.bclib.datagen.worldgen.VanillaBCLBiomesDataProvider;
import org.betterx.bclib.worlds.together.WorldsTogether;
import org.betterx.bclib.worlds.together.surfaceRules.AssignedSurfaceRule;
import org.betterx.bclib.worlds.together.surfaceRules.SurfaceRuleRegistry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.presets.WorldPreset;


import java.util.List;
import org.jetbrains.annotations.Nullable;

public class BCLRegistrySupplier extends RegistrySupplier {
    public static final BCLRegistrySupplier INSTANCE = new BCLRegistrySupplier();

    private BCLRegistrySupplier() {
        super(List.of(
                BCLib.MOD_ID,
                WorldsTogether.MOD_ID
        ));
    }

    @Override
    protected List<RegistryInfo<?>> initializeRegistryList(@Nullable List<String> modIDs) {
        InfoList registries = new InfoList();

        registries.addUnfiltered(
                BCLBiomeRegistry.BCL_BIOMES_REGISTRY,
                BiomeData.CODEC,
                VanillaBCLBiomesDataProvider::bootstrap
        );
        registries.addUnfiltered(SurfaceRuleRegistry.SURFACE_RULES_REGISTRY, AssignedSurfaceRule.CODEC);

        registries.add(Registries.BIOME, Biome.DIRECT_CODEC, BiomeDatagenProvider::bootstrap);

        registries.add(
                Registries.NOISE_SETTINGS,
                NoiseGeneratorSettings.DIRECT_CODEC,
                NoiseTypesDataProvider::bootstrap
        );
        registries.add(Registries.WORLD_PRESET, WorldPreset.DIRECT_CODEC, WorldPresetDataProvider::bootstrap);

        return registries;
    }
}
