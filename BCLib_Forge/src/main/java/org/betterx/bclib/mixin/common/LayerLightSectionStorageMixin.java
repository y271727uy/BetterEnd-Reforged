package org.betterx.bclib.mixin.common;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LayerLightSectionStorage.class)
public class LayerLightSectionStorageMixin {
    @WrapOperation(
            method = "getStoredLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/DataLayer;get(III)I")
    )
    private int bclib_lightFix(DataLayer layer, int x, int y, int z, Operation<Integer> original) {
        return layer == null ? 0 : original.call(layer, x, y, z);
    }
}
