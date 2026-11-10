package org.betterx.bclib.mixin.client;

import org.betterx.bclib.worlds.together.worldPreset.client.WorldPresetsClient;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@OnlyIn(Dist.CLIENT)
@Mixin(WorldCreationUiState.class)
public abstract class WorldCreationUIStateMixin {
    @Shadow
    public abstract WorldCreationUiState.WorldTypeEntry getWorldType();

    @ModifyReturnValue(method = "getPresetEditor", at = @At("RETURN"))
    private PresetEditor bclib_getPresetEditor(PresetEditor original) {
        return original != null ? original : WorldPresetsClient.getSetupScreenForPreset(this.getWorldType().preset());
    }
}
