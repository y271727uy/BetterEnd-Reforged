package org.betterx.betterend.world.surface;

import org.betterx.bclib.interfaces.NumericProvider;
import org.betterx.bclib.mixin.common.SurfaceRulesContextAccessor;
import org.betterx.betterend.noise.OpenSimplexNoise;

import com.mojang.serialization.Codec;

/**
 * Noise source that returns a value in [0, 3]
 */
public class SulphuricSurfaceNoiseCondition implements NumericProvider {
    public static final SulphuricSurfaceNoiseCondition DEFAULT = new SulphuricSurfaceNoiseCondition();
    public static final Codec<SulphuricSurfaceNoiseCondition> CODEC = Codec.BYTE.fieldOf("sulphuric_surf")
                                                                                .xmap((obj) -> DEFAULT, obj -> (byte) 0)
                                                                                .codec();

    private static final OpenSimplexNoise NOISE = new OpenSimplexNoise(5123);
    private static final OpenSimplexNoise JITTER = new OpenSimplexNoise(5124);
    private static final ThreadLocal<ColumnCache> CACHE = ThreadLocal.withInitial(ColumnCache::new);

    @Override
    public int getNumber(SurfaceRulesContextAccessor context) {
        return depth(context.getBlockX(), context.getBlockZ());
    }

    private static int depth(int x, int z) {
        ColumnCache cache = CACHE.get();
        if (cache.x != x || cache.z != z) {
            cache.x = x;
            cache.z = z;
            cache.value = NOISE.eval(x * 0.03, z * 0.03)
                    + NOISE.eval(x * 0.1, z * 0.1) * 0.3
                    + JITTER.eval(x * 0.37, z * 0.37) * 0.1;
        }
        if (cache.value < -0.6) return 0;
        if (cache.value < -0.3) return 1;
        if (cache.value < 0.5) return 2;
        return 3;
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
