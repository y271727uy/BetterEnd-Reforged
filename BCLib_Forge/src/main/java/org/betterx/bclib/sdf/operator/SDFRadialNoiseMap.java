package org.betterx.bclib.sdf.operator;

import org.betterx.bclib.noise.OpenSimplexNoise;
import org.betterx.bclib.util.MHelper;

import net.minecraft.util.Mth;

public class SDFRadialNoiseMap extends SDFDisplacement {
    private static final float SIN = Mth.sin(0.5F);
    private static final float COS = Mth.cos(0.5F);

    // A vertical column visits multiple islands sharing this noise operator.
    // Keep their horizontal samples across offset changes, without allocating keys.
    private static final int CACHE_SIZE = 64;
    private static final int CACHE_MASK = CACHE_SIZE - 1;
    private final long[] cachedKeys = new long[CACHE_SIZE];
    private final int[] cachedOffsets = new int[CACHE_SIZE];
    private final float[] cachedValues = new float[CACHE_SIZE];
    private final boolean[] cacheValid = new boolean[CACHE_SIZE];
    private OpenSimplexNoise noise;
    private float intensity = 1F;
    private float radius = 1F;
    private short offsetX;
    private short offsetZ;

    public SDFRadialNoiseMap() {
        setFunction((pos) -> {
            if (intensity == 0) {
                return 0F;
            }
            float px = pos.x() / radius;
            float pz = pos.z() / radius;
            float distance = MHelper.lengthSqr(px, pz);
            if (distance > 1) {
                return 0F;
            }
            distance = 1 - Mth.sqrt(distance);
            int keyX = Float.floatToIntBits(px);
            int keyZ = Float.floatToIntBits(pz);
            long key = ((long) keyX << 32) | (keyZ & 0xFFFFFFFFL);
            int offsets = (offsetX << 16) | (offsetZ & 0xFFFF);
            int hash = keyX * 31 + keyZ;
            hash = (hash ^ (hash >>> 16)) * 0x7feb352d;
            int slot = (hash ^ (hash >>> 16)) & CACHE_MASK;
            float value;
            if (cacheValid[slot] && cachedKeys[slot] == key && cachedOffsets[slot] == offsets) {
                value = cachedValues[slot];
            } else {
                float nx = px * COS - pz * SIN;
                float nz = pz * COS + px * SIN;
                value = getNoise(nx * 0.75 + offsetX, nz * 0.75 + offsetZ);
                cachedKeys[slot] = key;
                cachedOffsets[slot] = offsets;
                cachedValues[slot] = value;
                cacheValid[slot] = true;
            }
            return distance * value * intensity;
        });
    }

    private float getNoise(double x, double z) {
        return (float) noise.eval(x, z) + (float) noise.eval(
                x * 3 + 1000,
                z * 3
        ) * 0.5F + (float) noise.eval(x * 9 + 1000, z * 9) * 0.2F;
    }

    public SDFRadialNoiseMap setSeed(long seed) {
        noise = new OpenSimplexNoise(seed);
        clearCache();
        return this;
    }

    public SDFRadialNoiseMap setIntensity(float intensity) {
        this.intensity = intensity;
        return this;
    }

    public SDFRadialNoiseMap setRadius(float radius) {
        this.radius = radius;
        return this;
    }

    public SDFRadialNoiseMap setOffset(int x, int z) {
        offsetX = (short) (x & 32767);
        offsetZ = (short) (z & 32767);
        return this;
    }

    private void clearCache() {
        java.util.Arrays.fill(cacheValid, false);
    }
}
