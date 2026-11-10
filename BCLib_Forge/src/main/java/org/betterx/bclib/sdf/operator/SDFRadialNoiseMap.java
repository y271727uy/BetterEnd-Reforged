package org.betterx.bclib.sdf.operator;

import org.betterx.bclib.noise.OpenSimplexNoise;
import org.betterx.bclib.util.MHelper;

import net.minecraft.util.Mth;

public class SDFRadialNoiseMap extends SDFDisplacement {
    private static final float SIN = Mth.sin(0.5F);
    private static final float COS = Mth.cos(0.5F);

    private OpenSimplexNoise noise;
    private float intensity = 1F;
    private float radius = 1F;
    private short offsetX;
    private short offsetZ;
    private float cachedX = Float.NaN;
    private float cachedZ = Float.NaN;
    private float cachedValue;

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
            if (cachedX != px || cachedZ != pz) {
                cachedX = px;
                cachedZ = pz;
                float nx = px * COS - pz * SIN;
                float nz = pz * COS + px * SIN;
                cachedValue = getNoise(nx * 0.75 + offsetX, nz * 0.75 + offsetZ);
            }
            return distance * cachedValue * intensity;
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
        return this;
    }

    public SDFRadialNoiseMap setIntensity(float intensity) {
        this.intensity = intensity;
        return this;
    }

    public SDFRadialNoiseMap setRadius(float radius) {
        if (this.radius != radius) {
            this.radius = radius;
            cachedX = Float.NaN;
        }
        return this;
    }

    public SDFRadialNoiseMap setOffset(int x, int z) {
        short nextX = (short) (x & 32767);
        short nextZ = (short) (z & 32767);
        if (offsetX != nextX || offsetZ != nextZ) {
            offsetX = nextX;
            offsetZ = nextZ;
            cachedX = Float.NaN;
        }
        return this;
    }
}
