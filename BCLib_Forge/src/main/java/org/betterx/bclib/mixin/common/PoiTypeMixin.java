package org.betterx.bclib.mixin.common;

import org.betterx.bclib.api.v2.poi.PoiTypeExtension;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PoiType.class)
public class PoiTypeMixin implements PoiTypeExtension {
    private TagKey<Block> bcl_tag = null;


    @ModifyReturnValue(method = "is", at = @At("RETURN"))
    private boolean bcl_is(boolean original, BlockState blockState) {
        return original || (bcl_tag != null && blockState.is(bcl_tag)
                && PoiTypesAccessor.bclib_getTypeByState().get(blockState) == (Object) this);
    }

    public void bcl_setTag(TagKey<Block> tag) {
        bcl_tag = tag;
    }

    public TagKey<Block> bcl_getTag() {
        return bcl_tag;
    }

}
