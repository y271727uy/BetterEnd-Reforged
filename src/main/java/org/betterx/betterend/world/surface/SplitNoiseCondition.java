package org.betterx.betterend.world.surface;

import org.betterx.bclib.interfaces.NumericProvider;
import org.betterx.bclib.mixin.common.SurfaceRulesContextAccessor;
import org.betterx.betterend.noise.OpenSimplexNoise;

import com.mojang.serialization.Codec;

/**
 * Noise source that returns a value in [0, 1]
 */
public class SplitNoiseCondition implements NumericProvider {
    public static final SplitNoiseCondition DEFAULT = new SplitNoiseCondition();
    public static final Codec<SplitNoiseCondition> CODEC = Codec.BYTE.fieldOf("split_noise")
                                                                     .xmap((obj) -> DEFAULT, obj -> (byte) 0)
                                                                     .codec();

    private static final OpenSimplexNoise NOISE = new OpenSimplexNoise(4141);
    private static final OpenSimplexNoise JITTER = new OpenSimplexNoise(4142);
    private static final ThreadLocal<ColumnCache> CACHE = ThreadLocal.withInitial(ColumnCache::new);

    @Override
    public int getNumber(SurfaceRulesContextAccessor context) {
        return getNoise(context.getBlockX(), context.getBlockZ()) > 0 ? 1 : 0;
    }

    public double getNoise(int x, int z) {
        ColumnCache cache = CACHE.get();
        if (cache.x != x || cache.z != z) {
            cache.x = x;
            cache.z = z;
            cache.base = (float) NOISE.eval(x * 0.1, z * 0.1);
            cache.jitter = (float) JITTER.eval(x * 0.37, z * 0.37);
        }
        return cache.base + cache.jitter * 0.2F;
    }

    private static final class ColumnCache {
        private int x = Integer.MIN_VALUE;
        private int z = Integer.MIN_VALUE;
        private float base;
        private float jitter;
    }


    @Override
    public Codec<? extends NumericProvider> pcodec() {
        return CODEC;
    }


}
