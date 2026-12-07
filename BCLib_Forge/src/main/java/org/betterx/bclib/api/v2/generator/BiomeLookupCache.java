package org.betterx.bclib.api.v2.generator;

/**
 * Small per-thread cache for the repeated work in {@code getNoiseBiome}.
 * <p>
 * A chunk asks its biome source for every 4x4x4 cell, so the same column (x/z) is asked once per
 * height level, and the End's erosion sample (taken at the chunk centre) once per column. Both are
 * deterministic, so caching them returns exactly what a fresh computation would.
 * <p>
 * Not thread-safe: keep one instance per thread.
 */
final class BiomeLookupCache<T> {
    @FunctionalInterface
    interface ErosionFunction<S> {
        double sample(S sampler, int x, int y, int z);
    }

    /** Number of distinct maps a caller may cache columns for (indices {@code 0..MAPS-1}). */
    static final int MAPS = 4;
    // One chunk is 4x4 biome columns; positions are block coordinates on the 4-block biome grid.
    private static final int COLUMNS = 16;
    // Covers a 256 block high column at biome resolution.
    private static final int EROSION_SLOTS = 64;

    private final Object[] columnMap = new Object[MAPS * COLUMNS];
    private final long[] columnKey = new long[MAPS * COLUMNS];
    private final Object[] columnValue = new Object[MAPS * COLUMNS];

    private final Object[] erosionSampler = new Object[EROSION_SLOTS];
    private final int[] erosionX = new int[EROSION_SLOTS];
    private final int[] erosionY = new int[EROSION_SLOTS];
    private final int[] erosionZ = new int[EROSION_SLOTS];
    private final double[] erosionValue = new double[EROSION_SLOTS];

    private static int columnSlot(int mapIndex, int x, int z) {
        return ((x >> 2) & 3) | (((z >> 2) & 3) << 2) | (mapIndex << 4);
    }

    private static long columnKey(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    /**
     * @return the value stored for this map and column, or {@code null} if there is none.
     * Only valid for maps whose result does not depend on the height.
     */
    @SuppressWarnings("unchecked")
    T findColumn(Object map, int mapIndex, int x, int z) {
        final int slot = columnSlot(mapIndex, x, z);
        if (columnMap[slot] == map && columnKey[slot] == columnKey(x, z)) {
            return (T) columnValue[slot];
        }
        return null;
    }

    void storeColumn(Object map, int mapIndex, int x, int z, T value) {
        final int slot = columnSlot(mapIndex, x, z);
        columnMap[slot] = map;
        columnKey[slot] = columnKey(x, z);
        columnValue[slot] = value;
    }

    /** Keyed by the exact position and sampler, so it is correct for any erosion function. */
    <S> double erosion(S sampler, int x, int y, int z, ErosionFunction<S> function) {
        final int slot = (y >> 2) & (EROSION_SLOTS - 1);
        if (erosionSampler[slot] == sampler && erosionX[slot] == x && erosionY[slot] == y && erosionZ[slot] == z) {
            return erosionValue[slot];
        }
        final double value = function.sample(sampler, x, y, z);
        erosionSampler[slot] = sampler;
        erosionX[slot] = x;
        erosionY[slot] = y;
        erosionZ[slot] = z;
        erosionValue[slot] = value;
        return value;
    }
}
