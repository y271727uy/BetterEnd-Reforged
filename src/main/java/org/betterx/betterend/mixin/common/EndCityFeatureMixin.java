package org.betterx.betterend.mixin.common;

import org.betterx.bclib.api.v2.generator.BCLChunkGenerator;
import org.betterx.bclib.api.v2.generator.BCLibEndBiomeSource;
import org.betterx.bclib.worlds.together.biomesource.BlueprintBiomeSourceCompat;
import org.betterx.betterend.world.generator.GeneratorOptions;

import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.structures.EndCityStructure;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(EndCityStructure.class)
public class EndCityFeatureMixin {
    @Inject(method = "findGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void be_findGenerationPoint(
            Structure.GenerationContext context,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> info
    ) {
        if (!GeneratorOptions.useNewGenerator()
                || !(context.chunkGenerator() instanceof BCLChunkGenerator)
                || !(BlueprintBiomeSourceCompat.unwrapOriginalSource(context.biomeSource()) instanceof BCLibEndBiomeSource)) {
            return;
        }
        int chance = GeneratorOptions.getEndCityFailChance();
        if (chance > 0 && context.random().nextInt(chance) != 0) {
            info.setReturnValue(Optional.empty());
        }
    }
}
