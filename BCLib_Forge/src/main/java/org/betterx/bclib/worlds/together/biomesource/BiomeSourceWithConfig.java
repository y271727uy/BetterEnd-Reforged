package org.betterx.bclib.worlds.together.biomesource;

import org.betterx.bclib.worlds.together.biomesource.config.BiomeSourceConfig;

import net.minecraft.world.level.biome.BiomeSource;

public interface BiomeSourceWithConfig<B extends BiomeSource, C extends BiomeSourceConfig<B>> {
    C getTogetherConfig();
    void setTogetherConfig(C newConfig);
}
