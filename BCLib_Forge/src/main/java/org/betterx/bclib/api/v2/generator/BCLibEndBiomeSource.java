package org.betterx.bclib.api.v2.generator;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.api.v2.generator.compat.EndlessBiomesCompat;
import org.betterx.bclib.api.v2.generator.compat.UnusualEndCompat;
import org.betterx.bclib.api.v2.generator.config.BCLEndBiomeSourceConfig;
import org.betterx.bclib.api.v2.levelgen.biomes.BCLBiome;
import org.betterx.bclib.api.v2.levelgen.biomes.BCLBiomeRegistry;
import org.betterx.bclib.api.v2.levelgen.biomes.BiomeAPI;
import org.betterx.bclib.config.Configs;
import org.betterx.bclib.api.v2.generator.map.hex.HexBiomeMap;
import org.betterx.bclib.api.v2.generator.map.square.SquareBiomeMap;
import org.betterx.bclib.interfaces.BiomeMap;
import org.betterx.bclib.worlds.together.biomesource.BiomeSourceWithConfig;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;

import java.awt.*;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.NotNull;

import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid = BCLib.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class BCLibEndBiomeSource extends BCLBiomeSource implements BiomeSourceWithConfig<BCLibEndBiomeSource, BCLEndBiomeSourceConfig> {
    public static Codec<BCLibEndBiomeSource> CODEC
            = RecordCodecBuilder.create((instance) -> instance
            .group(
                    Codec
                            .LONG
                            .fieldOf("seed")
                            .stable()
                            .forGetter(source -> source.currentSeed),
                    BCLEndBiomeSourceConfig
                            .CODEC
                            .fieldOf("config")
                            .orElse(BCLEndBiomeSourceConfig.DEFAULT)
                            .forGetter(o -> o.config)
            )
            .apply(
                    instance,
                    instance.stable(BCLibEndBiomeSource::new)
            )
    );

    private final Point pos;
    private BiomeMap mapLand;
    private BiomeMap mapVoid;
    private BiomeMap mapCenter;
    private BiomeMap mapBarrens;

    private BiomePicker endLandBiomePicker;
    private BiomePicker endVoidBiomePicker;
    private BiomePicker endCenterBiomePicker;
    private BiomePicker endBarrensBiomePicker;
    private List<BiomeDecider> deciders;

    private BCLEndBiomeSourceConfig config;

    private static final int MAP_LAND = 0;
    private static final int MAP_VOID = 1;
    private static final int MAP_CENTER = 2;
    private static final int MAP_BARRENS = 3;
    private static final BiomeLookupCache.ErosionFunction<Climate.Sampler> EROSION =
            (sampler, x, y, z) -> sampler.erosion().compute(new DensityFunction.SinglePointContext(x, y, z));
    // Worldgen calls getNoiseBiome from many threads at once, so each thread gets its own cache.
    private final ThreadLocal<BiomeLookupCache<BiomePicker.ActualBiome>> lookupCache =
            ThreadLocal.withInitial(BiomeLookupCache::new);

    private BCLibEndBiomeSource(
            long seed,
            BCLEndBiomeSourceConfig config
    ) {
        this(seed, config, true);
    }

    public BCLibEndBiomeSource(
            BCLEndBiomeSourceConfig config
    ) {
        this(0, config, false);
    }


    private BCLibEndBiomeSource(
            long seed,
            BCLEndBiomeSourceConfig config,
            boolean initMaps
    ) {
        super(seed);
        this.config = config;
        rebuildBiomes(false);

        this.pos = new Point();

        if (initMaps) {
            initMap(seed);
        }
    }

    @Override
    protected BiomeAPI.BiomeType defaultBiomeType() {
        return BiomeAPI.BiomeType.END_LAND;
    }

    @Override
    protected Map<BiomeAPI.BiomeType, BiomePicker> createFreshPickerMap() {
        EndlessBiomesCompat.registerBCLBiomes();
        UnusualEndCompat.registerBCLBiomes();
        ensureVanillaEndBiomesRegistered();

        this.deciders = BiomeDecider.DECIDERS.stream()
                                             .filter(d -> d.canProvideFor(this))
                                             .map(d -> d.createInstance(this))
                                             .toList();

        this.endLandBiomePicker = new BiomePicker();
        this.endVoidBiomePicker = new BiomePicker();
        this.endCenterBiomePicker = new BiomePicker();
        this.endBarrensBiomePicker = new BiomePicker();

        return Map.of(
                BiomeAPI.BiomeType.END_LAND, endLandBiomePicker,
                BiomeAPI.BiomeType.END_VOID, endVoidBiomePicker,
                BiomeAPI.BiomeType.END_CENTER, endCenterBiomePicker,
                BiomeAPI.BiomeType.END_BARRENS, endBarrensBiomePicker
        );
    }

    private static void ensureVanillaEndBiomesRegistered() {
        BCLBiomeRegistry.registerBuiltinIfUnknown(BiomeAPI.THE_END);
        BCLBiomeRegistry.registerBuiltinIfUnknown(BiomeAPI.END_HIGHLANDS);
        BCLBiomeRegistry.registerBuiltinIfUnknown(BiomeAPI.END_MIDLANDS);
        BCLBiomeRegistry.registerBuiltinIfUnknown(BiomeAPI.END_BARRENS);
        BCLBiomeRegistry.registerBuiltinIfUnknown(BiomeAPI.SMALL_END_ISLANDS);
    }

    protected boolean addToPicker(BCLBiome bclBiome, BiomeAPI.BiomeType type, BiomePicker picker) {
        if (!config.withVoidBiomes) {
            if (bclBiome.getID().equals(Biomes.SMALL_END_ISLANDS.location())) {
                return false;
            }
        }

        for (BiomeDecider decider : deciders) {
            if (decider.addToPicker(bclBiome)) {
                return true;
            }
        }

        return super.addToPicker(bclBiome, type, picker);
    }

    @Override
    protected void onFinishBiomeRebuild(Map<BiomeAPI.BiomeType, BiomePicker> pickerMap) {
        super.onFinishBiomeRebuild(pickerMap);

        for (BiomeDecider decider : deciders) {
            decider.rebuild();
        }

        if (endVoidBiomePicker.isEmpty()) {
            if (Configs.MAIN_CONFIG.verboseLogging() && !BCLib.isDatagen())
                BCLib.LOGGER.info("No Void Biomes found. Disabling by using barrens");
            endVoidBiomePicker = endBarrensBiomePicker;
        }
        if (endBarrensBiomePicker.isEmpty()) {
            if (Configs.MAIN_CONFIG.verboseLogging() && !BCLib.isDatagen())
                BCLib.LOGGER.info("No Barrens Biomes found. Disabling by using land Biomes");
            endBarrensBiomePicker = endLandBiomePicker;
            endVoidBiomePicker = endLandBiomePicker;
        }
        if (endCenterBiomePicker.isEmpty()) {
            if (Configs.MAIN_CONFIG.verboseLogging() && !BCLib.isDatagen())
                BCLib.LOGGER.warning("No Center Island Biomes found. Forcing use of vanilla center.");
            endCenterBiomePicker.addBiome(BiomeAPI.THE_END);
            endCenterBiomePicker.rebuild();
            if (endCenterBiomePicker.isEmpty()) {
                if (Configs.MAIN_CONFIG.verboseLogging() && !BCLib.isDatagen())
                    BCLib.LOGGER.error("Unable to force vanilla central Island. Falling back to land Biomes...");
                endCenterBiomePicker = endLandBiomePicker;
            }
        }
    }

    public static void register() {
        // no-op; registration is handled via RegisterEvent
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BIOME_SOURCE)) {
            event.register(Registries.BIOME_SOURCE, helper ->
                    helper.register(BCLib.makeID("end_biome_source"), CODEC)
            );
        }
    }

    @Override
    protected void onInitMap(long seed) {
        for (BiomeDecider decider : deciders) {
            decider.createMap((picker, size) -> config.mapVersion.mapBuilder.create(
                    seed,
                    size <= 0 ? config.landBiomesSize : size,
                    picker
            ));
        }
        this.mapLand = config.mapVersion.mapBuilder.create(
                seed,
                config.landBiomesSize,
                endLandBiomePicker
        );

        this.mapVoid = config.mapVersion.mapBuilder.create(
                seed,
                config.voidBiomesSize,
                endVoidBiomePicker
        );

        this.mapCenter = config.mapVersion.mapBuilder.create(
                seed,
                config.centerBiomesSize,
                endCenterBiomePicker
        );

        this.mapBarrens = config.mapVersion.mapBuilder.create(
                seed,
                config.barrensBiomesSize,
                endBarrensBiomePicker
        );
    }

    @Override
    protected void onHeightChange(int newHeight) {

    }

    @Override
    public Holder<Biome> getNoiseBiome(int biomeX, int biomeY, int biomeZ, Climate.@NotNull Sampler sampler) {
        if (!wasBound()) reloadBiomes(false);

        final Holder<Biome> external = externalBiomeOrNull(biomeX, biomeY, biomeZ, sampler);
        if (external != null) {
            return external;
        }

        if (mapLand == null || mapVoid == null || mapCenter == null || mapBarrens == null) {
            Holder<Biome> fallback = this.ownedPossibleBiomes().stream()
                                        .findFirst()
                                        .orElseGet(() -> this.possibleBiomes().stream().findFirst().orElseThrow());
            return fallback;
        }

        int posX = QuartPos.toBlock(biomeX);
        int posY = QuartPos.toBlock(biomeY);
        int posZ = QuartPos.toBlock(biomeZ);

        long dist = Math.abs(posX) + Math.abs(posZ) > (long) config.innerVoidRadiusSquared
                ? ((long) config.innerVoidRadiusSquared + 1)
                : (long) posX * (long) posX + (long) posZ * (long) posZ;


        if ((biomeX & 63) == 0 || (biomeZ & 63) == 0) {
            mapLand.clearCache();
            mapVoid.clearCache();
            mapCenter.clearCache();
            mapBarrens.clearCache();
            for (BiomeDecider decider : deciders) {
                decider.clearMapCache();
            }
        }

        BiomeAPI.BiomeType suggestedType;


        int x = (SectionPos.blockToSectionCoord(posX) * 2 + 1) * 8;
        int z = (SectionPos.blockToSectionCoord(posZ) * 2 + 1) * 8;
        final BiomeLookupCache<BiomePicker.ActualBiome> cache = lookupCache.get();
        double d = cache.erosion(sampler, x, posY, z, EROSION);
        if (dist <= (long) config.innerVoidRadiusSquared) {
            suggestedType = BiomeAPI.BiomeType.END_CENTER;
        } else {
            if (d > 0.25) {
                suggestedType = BiomeAPI.BiomeType.END_LAND; //highlands
            } else if (d >= -0.0625) {
                suggestedType = BiomeAPI.BiomeType.END_LAND; //midlands
            } else {
                suggestedType = d < -0.21875
                        ? BiomeAPI.BiomeType.END_VOID //small islands
                        : (config.withVoidBiomes
                                ? BiomeAPI.BiomeType.END_BARRENS
                                : BiomeAPI.BiomeType.END_LAND); //barrens
            }
        }

        final BiomeAPI.BiomeType originalType = suggestedType;
        for (BiomeDecider decider : deciders) {
            suggestedType = decider
                    .suggestType(originalType, suggestedType, d, maxHeight, posX, posY, posZ, biomeX, biomeY, biomeZ);
        }


        BiomePicker.ActualBiome result;
        for (BiomeDecider decider : deciders) {
            if (decider.canProvideBiome(suggestedType)) {
                result = decider.provideBiome(suggestedType, posX, posY, posZ);
                if (result != null) return result.biome;
            }
        }

        Holder<Biome> biome;
        if (suggestedType.is(BiomeAPI.BiomeType.END_CENTER)) {
            biome = lookup(cache, mapCenter, MAP_CENTER, posX, posY, posZ).biome;
        } else if (suggestedType.is(BiomeAPI.BiomeType.END_VOID)) {
            biome = lookup(cache, mapVoid, MAP_VOID, posX, posY, posZ).biome;
        } else if (suggestedType.is(BiomeAPI.BiomeType.END_BARRENS)) {
            biome = lookup(cache, mapBarrens, MAP_BARRENS, posX, posY, posZ).biome;
        } else {
            biome = lookup(cache, mapLand, MAP_LAND, posX, posY, posZ).biome;
        }
        return biome;
    }


    private static BiomePicker.ActualBiome lookup(
            BiomeLookupCache<BiomePicker.ActualBiome> cache,
            BiomeMap map,
            int mapIndex,
            int x,
            int y,
            int z
    ) {
        if (!isColumnMap(map)) {
            return map.getBiome(x, y, z);
        }
        BiomePicker.ActualBiome biome = cache.findColumn(map, mapIndex, x, z);
        if (biome == null) {
            biome = map.getBiome(x, y, z);
            cache.storeColumn(map, mapIndex, x, z, biome);
        }
        return biome;
    }

    /** The built-in 2D maps ignore the height, so one lookup serves the whole column. */
    private static boolean isColumnMap(BiomeMap map) {
        final Class<?> type = map.getClass();
        return type == HexBiomeMap.class || type == SquareBiomeMap.class;
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    public String toShortString() {
        return "BCLib - The End  BiomeSource (" + Integer.toHexString(hashCode()) + ")";
    }

    @Override
    public String toString() {
        return "\n" + toShortString() +
                "\n    biomes     = " + possibleBiomes().size() +
                "\n    namespaces = " + getNamespaces() +
                "\n    seed       = " + currentSeed +
                "\n    height     = " + maxHeight +
                "\n    deciders   = " + deciders.size() +
                "\n    config     = " + config;
    }

    @Override
    public BCLEndBiomeSourceConfig getTogetherConfig() {
        return config;
    }

    @Override
    public void setTogetherConfig(BCLEndBiomeSourceConfig newConfig) {
        this.config = newConfig;
        rebuildBiomes(true);
        this.initMap(currentSeed);
    }
}
