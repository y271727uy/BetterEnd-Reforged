package org.betterx.betterend.world.generator;

import org.betterx.bclib.api.v2.generator.config.BCLEndBiomeSourceConfig;
import org.betterx.bclib.api.v2.levelgen.biomes.BCLBiome;
import org.betterx.bclib.api.v2.levelgen.biomes.BiomeAPI;
import org.betterx.bclib.util.MHelper;
import org.betterx.betterend.BetterEnd;
import org.betterx.betterend.interfaces.BETargetChecker;
import org.betterx.betterend.mixin.common.NoiseChunkAccessor;
import org.betterx.betterend.mixin.common.NoiseInterpolatorAccessor;
import org.betterx.betterend.noise.OpenSimplexNoise;
import org.betterx.bclib.worlds.together.biomesource.BiomeSourceWithConfig;
import org.betterx.bclib.worlds.together.biomesource.BlueprintBiomeSourceCompat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;

import net.minecraftforge.event.level.LevelEvent;

import com.google.common.collect.Lists;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.*;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.Nullable;

public class TerrainGenerator {
    private static final int TERRAIN_CACHE_LIMIT = 256;
    private static final int DEPTH_CACHE_LIMIT = 4096;
    // Island layers carry mutable SDF/position caches, so every worldgen thread owns its own copy
    // instead of serialising all End terrain sampling behind one global lock.
    private static final ThreadLocal<ThreadLayers> THREAD_LAYERS = new ThreadLocal<>();
    private static final double SCALE_XZ = 8.0;
    private static final double SCALE_Y = 4.0;
    private static final float[] COEF;
    private static final Point[] OFFS;

    private static volatile NoiseState state;
    public static volatile BCLEndBiomeSourceConfig config;

    /**
     * Immutable snapshot of everything the terrain of one world depends on. Replaced as a whole by
     * {@link #initNoise}, so a worldgen thread never mixes values from two worlds.
     */
    private record NoiseState(
            int generation,
            int largeSeed,
            int mediumSeed,
            int smallSeed,
            LayerOptions largeOptions,
            LayerOptions mediumOptions,
            LayerOptions smallOptions,
            OpenSimplexNoise noise1,
            OpenSimplexNoise noise2,
            BiomeSource biomeSource,
            Sampler sampler,
            // Shared across worldgen threads (lock-free). Lives in the state so results computed for a
            // previous world can never leak into this one.
            ConcurrentHashMap<Long, TerrainBoolCache> landCache
    ) {
    }

    /** One set of the three island layers. Not thread-safe, not re-entrant. */
    private static final class LayerSet {
        final IslandLayer largeIslands;
        final IslandLayer mediumIslands;
        final IslandLayer smallIslands;

        LayerSet(NoiseState state) {
            this.largeIslands = new IslandLayer(state.largeSeed, state.largeOptions);
            this.mediumIslands = new IslandLayer(state.mediumSeed, state.mediumOptions);
            this.smallIslands = new IslandLayer(state.smallSeed, state.smallOptions);
        }

        void updatePositions(double px, double pz, int maxHeight) {
            largeIslands.updatePositions(px, pz, maxHeight);
            mediumIslands.updatePositions(px, pz, maxHeight);
            smallIslands.updatePositions(px, pz, maxHeight);
        }

        void clearCache() {
            largeIslands.clearCache();
            mediumIslands.clearCache();
            smallIslands.clearCache();
        }
    }

    private static final class ThreadLayers {
        final int generation;
        // fillTerrainDensity looks up biomes, and the biome decider calls back into isLand on the
        // same thread. Separate sets keep that nested call from moving the island positions (or the
        // height-dependent noise settings) the outer density loop is still using.
        final LayerSet density;
        final LayerSet land;
        final Map<Long, Float> depthCache = new LinkedHashMap<>(512, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, Float> eldest) {
                return size() > DEPTH_CACHE_LIMIT;
            }
        };

        ThreadLayers(NoiseState state) {
            this.generation = state.generation;
            this.density = new LayerSet(state);
            this.land = new LayerSet(state);
        }
    }

    public static void initNoise(long seed, BiomeSource biomeSource, Sampler sampler) {
        BCLEndBiomeSourceConfig resolved = resolveEndConfig(biomeSource);
        if (resolved == null) {
            BetterEnd.LOGGER.warning("End biome source config is not set, falling back to defaults.");
            resolved = BCLEndBiomeSourceConfig.DEFAULT;
        }
        TerrainGenerator.config = resolved;
        RandomSource random = new LegacyRandomSource(seed);
        NoiseState previous = state;
        int largeSeed = random.nextInt();
        int mediumSeed = random.nextInt();
        int smallSeed = random.nextInt();
        OpenSimplexNoise noise1 = new OpenSimplexNoise(random.nextInt());
        OpenSimplexNoise noise2 = new OpenSimplexNoise(random.nextInt());
        state = new NoiseState(
                previous == null ? 0 : previous.generation + 1,
                largeSeed, mediumSeed, smallSeed,
                GeneratorOptions.bigOptions, GeneratorOptions.mediumOptions, GeneratorOptions.smallOptions,
                noise1, noise2,
                biomeSource, sampler,
                new ConcurrentHashMap<>(TERRAIN_CACHE_LIMIT * 2)
        );
    }

    private static NoiseState requireState() {
        NoiseState current = state;
        if (current == null) {
            throw new IllegalStateException("BetterEnd terrain noise has not been initialised");
        }
        return current;
    }

    private static ThreadLayers layers(NoiseState current) {
        ThreadLayers layers = THREAD_LAYERS.get();
        if (layers == null || layers.generation != current.generation) {
            layers = new ThreadLayers(current);
            THREAD_LAYERS.set(layers);
        }
        return layers;
    }

    private static @Nullable BCLEndBiomeSourceConfig resolveEndConfig(BiomeSource biomeSource) {
        if (biomeSource instanceof BiomeSourceWithConfig<?, ?> bcl
                && bcl.getTogetherConfig() instanceof BCLEndBiomeSourceConfig resolved) {
            return resolved;
        }
        BiomeSource original = BlueprintBiomeSourceCompat.unwrapOriginalSource(biomeSource);
        if (original != biomeSource
                && original instanceof BiomeSourceWithConfig<?, ?> bcl
                && bcl.getTogetherConfig() instanceof BCLEndBiomeSourceConfig resolved) {
            return resolved;
        }
        return null;
    }

    public static void fillTerrainDensity(double[] buffer, int posX, int posZ, int scaleXZ, int scaleY, int maxHeight) {
        final NoiseState current = requireState();
        final ThreadLayers threadLayers = layers(current);
        final LayerSet layers = threadLayers.density;
        final OpenSimplexNoise noise1 = current.noise1;
        final OpenSimplexNoise noise2 = current.noise2;
        final IslandLayer largeIslands = layers.largeIslands;
        final IslandLayer mediumIslands = layers.mediumIslands;
        final IslandLayer smallIslands = layers.smallIslands;
        final float fadeOutDist = 27.0f;
        final float fadOutStart = maxHeight - (fadeOutDist + 1);

        int x = Mth.floor(posX / scaleXZ);
        int z = Mth.floor(posZ / scaleXZ);
        double distortion1 = noise1.eval(x * 0.1, z * 0.1) * 20 + noise2.eval(
                x * 0.2,
                z * 0.2
        ) * 10 + noise1.eval(x * 0.4, z * 0.4) * 5;
        double distortion2 = noise2.eval(x * 0.1, z * 0.1) * 20 + noise1.eval(
                x * 0.2,
                z * 0.2
        ) * 10 + noise2.eval(x * 0.4, z * 0.4) * 5;
        double px = (double) x * scaleXZ + distortion1;
        double pz = (double) z * scaleXZ + distortion2;

        layers.updatePositions(px, pz, maxHeight);

        float height = getAverageDepth(current, threadLayers.depthCache, x << 1, z << 1) * 0.5F;

        for (int y = 0; y < buffer.length; y++) {
            double py = (double) y * scaleY;
            float dist = largeIslands.getDensity(px, py, pz, height);
            dist = dist > 1 ? dist : MHelper.max(dist, mediumIslands.getDensity(px, py, pz, height));
            dist = dist > 1 ? dist : MHelper.max(dist, smallIslands.getDensity(px, py, pz, height));
            if (dist > -0.5F) {
                dist += noise1.eval(px * 0.01, py * 0.01, pz * 0.01) * 0.02 + 0.02;
                dist += noise2.eval(px * 0.05, py * 0.05, pz * 0.05) * 0.01 + 0.01;
                dist += noise1.eval(px * 0.1, py * 0.1, pz * 0.1) * 0.005 + 0.005;
            }

            if (py >= maxHeight) dist = -1;
            else if (py > fadOutStart) {
                dist = (float) Mth.lerp((py - fadOutStart) / fadeOutDist, dist, -1);
            }
            buffer[y] = dist;
        }

        layers.clearCache();
    }

    private static float getAverageDepth(NoiseState current, Map<Long, Float> depthCache, int x, int z) {
        final BiomeSource biomeSource = current.biomeSource;
        if (biomeSource == null) {
            return 0;
        }
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        Float cached = depthCache.get(key);
        if (cached != null) {
            return cached;
        }
        BCLBiome biome = getBiome(current, x, z);
        if (biome != null && biome.settings.getTerrainHeight() < 0.1F) {
            depthCache.put(key, 0F);
            return 0F;
        }
        float depth = 0F;
        for (int i = 0; i < OFFS.length; i++) {
            int px = x + OFFS[i].x;
            int pz = z + OFFS[i].y;
            biome = getBiome(current, px, pz);
            depth += biome == null ? 0 : (biome.settings.getTerrainHeight() * COEF[i]);
        }
        depthCache.put(key, depth);
        return depth;
    }

    private static @Nullable BCLBiome getBiome(NoiseState current, int x, int z) {
        return BiomeAPI.getBiome(current.biomeSource.getNoiseBiome(x, 0, z, current.sampler));
    }

    static {
        float sum = 0;
        List<Float> coef = Lists.newArrayList();
        List<Point> pos = Lists.newArrayList();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                float dist = MHelper.length(x, z) / 3F;
                if (dist <= 1) {
                    sum += dist;
                    coef.add(dist);
                    pos.add(new Point(x, z));
                }
            }
        }
        OFFS = pos.toArray(new Point[]{});
        COEF = new float[coef.size()];
        for (int i = 0; i < COEF.length; i++) {
            COEF[i] = coef.get(i) / sum;
        }
    }

    public static Boolean isLand(int x, int z, int maxHeight) {
        int sectionX = TerrainBoolCache.scaleCoordinate(x);
        int sectionZ = TerrainBoolCache.scaleCoordinate(z);
        final int stepY = (int) Math.ceil(maxHeight / SCALE_Y);
        final long sectionKey = ((long) sectionX << 32) ^ (sectionZ & 0xFFFFFFFFL);

        final NoiseState current = requireState();
        final ConcurrentHashMap<Long, TerrainBoolCache> landCache = current.landCache;
        TerrainBoolCache section = landCache.get(sectionKey);
        if (section == null) {
            if (landCache.size() >= TERRAIN_CACHE_LIMIT) {
                trimLandCache(landCache);
            }
            section = landCache.computeIfAbsent(sectionKey, k -> new TerrainBoolCache());
        }
        // Byte reads/writes are atomic; a stale read only means a deterministic value is recomputed.
        byte value = section.getData(x, z);
        if (value > 0) {
            return value > 1;
        }

        final LayerSet layers = layers(current).land;
        final OpenSimplexNoise noise1 = current.noise1;
        final OpenSimplexNoise noise2 = current.noise2;
        final IslandLayer largeIslands = layers.largeIslands;
        final IslandLayer mediumIslands = layers.mediumIslands;
        final IslandLayer smallIslands = layers.smallIslands;

        double px = (x >> 1) + 0.5;
        double pz = (z >> 1) + 0.5;

        double distortion1 = noise1.eval(px * 0.1, pz * 0.1) * 20 + noise2.eval(px * 0.2, pz * 0.2) * 10 + noise1.eval(
                px * 0.4,
                pz * 0.4
        ) * 5;
        double distortion2 = noise2.eval(px * 0.1, pz * 0.1) * 20 + noise1.eval(px * 0.2, pz * 0.2) * 10 + noise2.eval(
                px * 0.4,
                pz * 0.4
        ) * 5;
        px = px * SCALE_XZ + distortion1;
        pz = pz * SCALE_XZ + distortion2;

        layers.updatePositions(px, pz, maxHeight);

        boolean result = false;
        for (int y = 0; y < stepY; y++) {
            double py = (double) y * SCALE_Y;
            float dist = largeIslands.getDensity(px, py, pz);
            dist = dist > 1 ? dist : MHelper.max(dist, mediumIslands.getDensity(px, py, pz));
            dist = dist > 1 ? dist : MHelper.max(dist, smallIslands.getDensity(px, py, pz));
            if (dist > -0.5F) {
                dist += noise1.eval(px * 0.01, py * 0.01, pz * 0.01) * 0.02 + 0.02;
                dist += noise2.eval(px * 0.05, py * 0.05, pz * 0.05) * 0.01 + 0.01;
                dist += noise1.eval(px * 0.1, py * 0.1, pz * 0.1) * 0.005 + 0.005;
            }
            if (dist > -0.01) {
                result = true;
                break;
            }
        }

        section.setData(x, z, (byte) (result ? 2 : 1));
        layers.clearCache();
        return result;
    }

    /**
     * Drops a quarter of the sections so trimming is amortised. Sections only hold deterministic
     * results, so evicting one another thread is still writing to merely costs a recomputation.
     */
    private static void trimLandCache(ConcurrentHashMap<Long, TerrainBoolCache> landCache) {
        int excess = landCache.size() - TERRAIN_CACHE_LIMIT * 3 / 4;
        Iterator<Long> iterator = landCache.keySet().iterator();
        while (excess-- > 0 && iterator.hasNext()) {
            iterator.next();
            iterator.remove();
        }
    }

    /**
     * Forge fires this right after each {@link ServerLevel} is constructed, before any chunk is generated.
     */
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) {
            // The ServerLevel constructor receives the obfuscated seed; keep using it so terrain is unchanged.
            onServerLevelInit(level, level.getChunkSource().getGenerator(), BiomeManager.obfuscateSeed(level.getSeed()));
        }
    }

    private static void onServerLevelInit(ServerLevel level, ChunkGenerator chunkGenerator, long seed) {
        if (chunkGenerator instanceof NoiseBasedChunkGenerator noiseGenerator) {
            Holder<NoiseGeneratorSettings> sHolder = noiseGenerator.generatorSettings();
            BCLEndBiomeSourceConfig endConfig = resolveEndConfig(chunkGenerator.getBiomeSource());
            BETargetChecker.class
                    .cast(sHolder.value())
                    .be_setTarget(endConfig != null
                            && endConfig.generatorVersion == BCLEndBiomeSourceConfig.EndBiomeGeneratorType.PAULEVS);
        }
        initNoise(
                seed,
                chunkGenerator.getBiomeSource(),
                level.getChunkSource().randomState().sampler()
        );
    }

    public static void makeObsidianPlatform(ServerLevel serverLevel, CallbackInfo info) {
        if (!GeneratorOptions.generateObsidianPlatform()) {
            info.cancel();
        } else if (GeneratorOptions.changeSpawn()) {
            BlockPos blockPos = GeneratorOptions.getSpawn();
            int i = blockPos.getX();
            int j = blockPos.getY() - 2;
            int k = blockPos.getZ();
            BlockPos.betweenClosed(i - 2, j + 1, k - 2, i + 2, j + 3, k + 2).forEach((blockPosx) -> {
                serverLevel.setBlockAndUpdate(blockPosx, Blocks.AIR.defaultBlockState());
            });
            BlockPos.betweenClosed(i - 2, j, k - 2, i + 2, j, k + 2).forEach((blockPosx) -> {
                serverLevel.setBlockAndUpdate(blockPosx, Blocks.OBSIDIAN.defaultBlockState());
            });
            info.cancel();
        }
    }

    public static void fillSlice(
            boolean primarySlice,
            int x,
            List<NoiseChunk.NoiseInterpolator> interpolators,
            NoiseChunkAccessor accessor,
            NoiseSettings noiseSettings
    ) {
        final int sizeY = noiseSettings.getCellHeight();
        final int sizeXZ = noiseSettings.getCellWidth();
        final int cellSizeXZ = accessor.bnv_getCellCountXZ() + 1;
        final int firstCellZ = accessor.bnv_getFirstCellZ();

        x *= sizeXZ;
        double[] column = null;
        for (int cellXZ = 0; cellXZ < cellSizeXZ; ++cellXZ) {
            int z = (firstCellZ + cellXZ) * sizeXZ;
            boolean filled = false;
            for (NoiseChunk.NoiseInterpolator noiseInterpolator : interpolators) {
                if (noiseInterpolator instanceof NoiseInterpolatorAccessor interpolator) {
                    final double[] ds = (primarySlice
                            ? interpolator.be_getSlice0()
                            : interpolator.be_getSlice1())[cellXZ];
                    if (!filled) {
                        fillTerrainDensity(ds, x, z, sizeXZ, sizeY, noiseSettings.height());
                        if (column == null || column.length < ds.length) {
                            column = new double[ds.length];
                        }
                        System.arraycopy(ds, 0, column, 0, ds.length);
                        filled = true;
                    } else {
                        System.arraycopy(column, 0, ds, 0, ds.length);
                    }
                }
            }
        }
    }
}
