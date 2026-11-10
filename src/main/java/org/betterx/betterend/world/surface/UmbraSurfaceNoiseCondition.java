package org.betterx.betterend.world.surface;

import org.betterx.bclib.interfaces.NumericProvider;
import org.betterx.bclib.mixin.common.SurfaceRulesContextAccessor;
import org.betterx.betterend.noise.OpenSimplexNoise;

import com.mojang.serialization.Codec;

/**
 * Noise source that returns a value in [0, 4]
 */
public class UmbraSurfaceNoiseCondition implements NumericProvider {
    public static final UmbraSurfaceNoiseCondition DEFAULT = new UmbraSurfaceNoiseCondition();
    public static final Codec<UmbraSurfaceNoiseCondition> CODEC = Codec.BYTE.fieldOf("umbra_srf")
                                                                            .xmap((obj) -> DEFAULT, obj -> (byte) 0)
                                                                            .codec();

    private static final OpenSimplexNoise NOISE = new OpenSimplexNoise(1512);
    private static final OpenSimplexNoise JITTER = new OpenSimplexNoise(1513);
    private static final ThreadLocal<ColumnCache> CACHE = ThreadLocal.withInitial(ColumnCache::new);

    @Override
    public int getNumber(SurfaceRulesContextAccessor context) {
        return getDepth(context.getBlockX(), context.getBlockZ());
    }

    public static int getDepth(int x, int z) {
        ColumnCache cache = CACHE.get();
        if (cache.x != x || cache.z != z) {
            cache.x = x;
            cache.z = z;
            cache.value = NOISE.eval(x * 0.03, z * 0.03)
                    + NOISE.eval(x * 0.1, z * 0.1) * 0.3
                    + JITTER.eval(x * 0.37, z * 0.37) * 0.1;
        }
        if (cache.value > 0.4) return 0;
        if (cache.value > 0.15) return 1;
        if (cache.value > -0.15) return 2;
        if (cache.value > -0.4) return 3;
        return 4;
    }

    private static final class ColumnCache {
        private int x = Integer.MIN_VALUE;
        private int z = Integer.MIN_VALUE;
        private double value;
    }

    @Override
    public Codec<? extends NumericProvider> pcodec() {
        return CODEC;
    }
}
