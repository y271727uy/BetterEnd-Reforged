package org.betterx.bclib.interfaces;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented on {@link net.minecraft.world.level.levelgen.placement.PlacedFeature} by mixin.
 * Caches the resolved registry id per instance so the config check on every placement
 * avoids record hashing and registry lookups.
 */
@ApiStatus.Internal
public interface PlacedFeatureConfigIdCache {
    /**
     * @return {@code null} if not resolved yet, otherwise the value stored by {@link #bclib_setConfigId(Object)}
     */
    @Nullable Object bclib_getConfigId();

    void bclib_setConfigId(Object id);
}
