package org.betterx.bclib.mixin.common;

import org.betterx.bclib.interfaces.BiomeSourceAccessor;

import net.minecraft.world.level.biome.BiomeSource;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(BiomeSource.class)
public abstract class BiomeSourceMixin implements BiomeSourceAccessor {

    @Override
    public void bclRebuildFeatures() {
    }
}
