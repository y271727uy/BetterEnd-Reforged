package org.betterx.bclib.mixin.common;

import org.betterx.bclib.api.v2.DiggerItemSpeed;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DiggerItem.class)
public class DiggerItemMixin {
    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float bclib_modifyDestroySpeed(float speed, ItemStack stack, BlockState state) {
        if (DiggerItemSpeed.modifiers.isEmpty()) {
            return speed;
        }
        return DiggerItemSpeed.getModifiedSpeed(stack, state, speed).orElse(speed);
    }
}
