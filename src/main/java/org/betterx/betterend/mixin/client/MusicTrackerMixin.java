package org.betterx.betterend.mixin.client;

import org.betterx.betterend.client.ClientOptions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.jetbrains.annotations.Nullable;

@Mixin(MusicManager.class)
public abstract class MusicTrackerMixin {
    @Unique private static final float FADE_SPEED = 0.2f; // Units per second (0.2f -> Fade across 5 seconds)
    @Unique private static final float TICK_DELTA = 0.05f;
    // Note: Assume game is at a constant 20 tps since MC doesn't have getTPS()
    // The use of currentTimeMillis() is ditched since it is overly complex for this system
    // The difference from this constant will only be noticeable if the game's TPS is extremely low
    // If the game is lagging to that extent, smooth music blending is the least of the player's worries

    @Shadow @Final private RandomSource random;
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Nullable private SoundInstance currentMusic;
    @Shadow private int nextSongDelay;

    @Shadow
    public abstract void startPlaying(Music music);

    @Unique private boolean be_waitChange = false;
    @Unique private float be_volume = 1.0f;

    @Unique
    private boolean be_isCorrectDimension() {
        return minecraft.player != null && minecraft.level != null
                && minecraft.level.dimension() == Level.END;
    }

    @Unique
    private boolean be_shouldChangeMusic(Music toMusic) {
        ResourceLocation currentMusicLocation = currentMusic instanceof AbstractSoundInstanceAccessor accessor
                ? accessor.getLocation()
                : null;
        return currentMusicLocation == null || !toMusic.getEvent().value().getLocation().equals(currentMusicLocation);
    }

    @Unique
    private void be_startSilently(Music music) {
        startPlaying(music);
        if (currentMusic instanceof AbstractSoundInstanceAccessor accessor) {
            accessor.setVolume(0.0f);
            minecraft.getSoundManager().updateSourceVolume(currentMusic.getSource(), 0.0f);
        }
    }

    @Inject(method = "startPlaying", at = @At("TAIL"))
    public void be_startPlaying(Music music, CallbackInfo ci) {
        be_volume = 0.0f; // Mostly to fix issues when the blending system becomes desynced due to other dims
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    public void be_onTick(CallbackInfo ci) {
        if (!ClientOptions.blendBiomeMusic() || !be_isCorrectDimension()) {
            be_waitChange = false;
            be_volume = 1.0f;
            return;
        }

        Music targetMusic = minecraft.getSituationalMusic();
        if (targetMusic == null || !targetMusic.replaceCurrentMusic()) {
            be_waitChange = false;
            be_volume = 1.0f;
            return; // If the target music cannot replace the current, let vanilla handle it
        }

        if (currentMusic != null && !minecraft.getSoundManager().isActive(currentMusic)) {
            currentMusic = null;
            nextSongDelay = Math.min(
                    nextSongDelay,
                    Mth.nextInt(random, targetMusic.getMinDelay(), targetMusic.getMaxDelay())
            );
        }
        nextSongDelay = Math.min(nextSongDelay, targetMusic.getMaxDelay());

        if (currentMusic == null) {
            if (nextSongDelay-- <= 0) {
                be_waitChange = false;
                be_startSilently(targetMusic);
            }
            ci.cancel();
            return;
        }

        boolean volumeChanged = false;
        if (be_waitChange || be_shouldChangeMusic(targetMusic)) {
            if (!be_waitChange) {
                nextSongDelay = random.nextInt(0, Math.max(targetMusic.getMinDelay() / 2, 1));
                be_waitChange = true;
            }
            if (be_volume > 0.0f) {
                // Fade out current music
                volumeChanged = true;
                be_volume -= FADE_SPEED * TICK_DELTA;
                if (be_volume <= 0.0f) {
                    be_volume = 0.0f;
                    minecraft.getSoundManager().stop(currentMusic);
                    currentMusic = null;
                }
            } else if (nextSongDelay > 0) {
                // In-between music delay
                nextSongDelay--;
            } else {
                // Start new music
                be_waitChange = false;
                be_startSilently(targetMusic);
            }
        } else if (be_volume < 1.0f) {
            // Fade in new music
            volumeChanged = true;
            be_volume += FADE_SPEED * TICK_DELTA;
        }

        if (volumeChanged) {
            be_volume = Mth.clamp(be_volume, 0.0f, 1.0f);
            if (currentMusic instanceof AbstractSoundInstanceAccessor accessor) {
                accessor.setVolume(be_volume);
                minecraft.getSoundManager().updateSourceVolume(currentMusic.getSource(), be_volume);
            }
        }

        ci.cancel();
    }
}
