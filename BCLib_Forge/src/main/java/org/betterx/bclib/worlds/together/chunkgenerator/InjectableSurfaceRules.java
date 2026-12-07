package org.betterx.bclib.worlds.together.chunkgenerator;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;

public interface InjectableSurfaceRules<G extends ChunkGenerator> {
    /**
     * Called when the Surface Rules for this BiomeSource need to be
     *
     * @param dimensionKey The Dimension for which this injection is performed
     */
    void injectSurfaceRules(ResourceKey<LevelStem> dimensionKey);
}
