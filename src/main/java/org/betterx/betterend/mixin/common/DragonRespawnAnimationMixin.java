package org.betterx.betterend.mixin.common;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.betterx.bclib.worlds.together.world.WorldConfig;
import org.betterx.betterend.BetterEnd;
import org.betterx.betterend.world.generator.GeneratorOptions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.feature.SpikeFeature.EndSpike;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The SUMMONING_PILLARS enum constant implements its own tick method.
@Mixin(targets = "net.minecraft.world.level.dimension.end.DragonRespawnAnimation$3")
public class DragonRespawnAnimationMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/SpikeFeature$EndSpike;getHeight()I"))
    private int be_getRespawnSpikeHeight(EndSpike spike, Operation<Integer> original, ServerLevel level) {
        int height = original.call(spike);
        if (!GeneratorOptions.hasPillars() || !GeneratorOptions.replacePillars() || !GeneratorOptions.isBetterXEnd(level)) {
            return height;
        }

        String pillarId = spike.getCenterX() + "_" + spike.getCenterZ();
        CompoundTag pillars = WorldConfig.getCompoundTag(BetterEnd.MOD_ID, "pillars");
        int surfaceY = pillars.contains(pillarId) ? pillars.getInt(pillarId) : 65;
        // Preserve the rebuild clearance above the placed top (surfaceY + height - 64).
        return surfaceY + height - 64 + 10;
    }
}
