package org.betterx.bclib.worlds.together.mixin.client;

import org.betterx.bclib.worlds.together.WorldsTogether;
import org.betterx.bclib.worlds.together.world.event.WorldBootstrap;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMixin {

    @Shadow
    @Final
    private LevelStorageSource levelSource;

    @Shadow
    protected abstract void doLoadLevel(Screen screen, String levelID, boolean safeMode, boolean canAskForBackup);

    @Inject(method = "loadLevel", cancellable = true, at = @At("HEAD"))
    private void wt_prepareWorldLoad(Screen screen, String levelID, CallbackInfo ci) {
        WorldBootstrap.InGUI.setupLoadedWorld(levelID, this.levelSource);
        WorldBootstrap.finishedWorldLoad();
        if (WorldsTogether.SURPRESS_EXPERIMENTAL_DIALOG) {
            this.doLoadLevel(screen, levelID, false, false);
            ci.cancel();
        }
    }

}
