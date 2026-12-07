package org.betterx.bclib.mixin.common;

import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SurfaceRules.Context.class)
public interface SurfaceRulesContextAccessor {
    @Accessor("blockX")
    int getBlockX();

    @Accessor("blockY")
    int getBlockY();

    @Accessor("blockZ")
    int getBlockZ();

    @Accessor("lastUpdateY")
    long getLastUpdateY();

    @Accessor("lastUpdateXZ")
    long getLastUpdateXZ();

    @Accessor("randomState")
    RandomState getRandomState();
}
