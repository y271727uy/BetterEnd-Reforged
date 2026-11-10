package org.betterx.bclib.worlds.together.biomesource.config;

import net.minecraft.world.level.biome.BiomeSource;

public interface BiomeSourceConfig<B extends BiomeSource> {
    boolean couldSetWithoutRepair(BiomeSourceConfig<?> input);
    boolean sameConfig(BiomeSourceConfig<?> input);
}
