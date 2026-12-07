package org.betterx.betterend.config;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.api.v3.levelgen.features.BCLFeature;
import org.betterx.bclib.api.v3.levelgen.features.FeatureConfigAPI;
import org.betterx.bclib.config.EntryConfig;
import org.betterx.bclib.config.IdConfig;
import org.betterx.bclib.config.PathConfig;
import org.betterx.betterend.BetterEnd;

import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Configs {
    public static final PathConfig ENTITY_CONFIG = new PathConfig(BetterEnd.MOD_ID, "entities");
    public static final PathConfig BLOCK_CONFIG = new PathConfig(BetterEnd.MOD_ID, "blocks");
    public static final PathConfig ITEM_CONFIG = new PathConfig(BetterEnd.MOD_ID, "items");
    public static final IdConfig BIOME_CONFIG = new EntryConfig(BetterEnd.MOD_ID, "biomes");
    public static final PathConfig GENERATOR_CONFIG = new PathConfig(BetterEnd.MOD_ID, "generator", false);
    public static final PathConfig STRUCTURE_CONFIG = new PathConfig(BetterEnd.MOD_ID, "structures");
    public static final PathConfig FEATURE_CONFIG = new PathConfig(BetterEnd.MOD_ID, "features");
    public static final PathConfig RECIPE_CONFIG = new PathConfig(BetterEnd.MOD_ID, "recipes");
    public static final PathConfig ENCHANTMENT_CONFIG = new PathConfig(BetterEnd.MOD_ID, "enchantments");

    public static final PathConfig CLENT_CONFIG = new PathConfig(BetterEnd.MOD_ID, "client", false);

    public static void saveConfigs() {
        ENTITY_CONFIG.saveChanges();
        BLOCK_CONFIG.saveChanges();
        BIOME_CONFIG.saveChanges();
        ITEM_CONFIG.saveChanges();
        GENERATOR_CONFIG.saveChanges();
        STRUCTURE_CONFIG.saveChanges();
        FEATURE_CONFIG.saveChanges();
        RECIPE_CONFIG.saveChanges();
        ENCHANTMENT_CONFIG.saveChanges();

        if (BCLib.isClient()) {
            CLENT_CONFIG.saveChanges();
        }
    }

    // Both checks run for every structure start / feature placement on worldgen threads.
    // The values are only read from disk at startup, so cache them per id.
    private static final Map<ResourceLocation, Boolean> STRUCTURE_ENABLED = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Boolean> FEATURE_ENABLED = new ConcurrentHashMap<>();

    public static boolean isStructureEnabled(ResourceLocation id) {
        return !BetterEnd.MOD_ID.equals(id.getNamespace()) || readCached(STRUCTURE_ENABLED, STRUCTURE_CONFIG, id);
    }

    public static boolean isFeatureEnabled(ResourceLocation id) {
        return !BetterEnd.MOD_ID.equals(id.getNamespace()) || readCached(FEATURE_ENABLED, FEATURE_CONFIG, id);
    }

    private static boolean readCached(Map<ResourceLocation, Boolean> cache, PathConfig config, ResourceLocation id) {
        Boolean cached = cache.get(id);
        if (cached != null) {
            return cached;
        }
        // A miss may register a new entry in the config's (non thread-safe) backing map.
        synchronized (config) {
            return cache.computeIfAbsent(id, key -> config.getBooleanRoot(key.getPath(), true));
        }
    }

    public static void registerFeatureConfigEntries(Class<?>... sources) {
        for (Class<?> source : sources) {
            for (Field field : source.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) && BCLFeature.class.isAssignableFrom(field.getType())) {
                    registerFeatureConfigEntry(field);
                }
            }
        }
        FEATURE_CONFIG.saveChanges();
    }

    private static void registerFeatureConfigEntry(Field field) {
        try {
            field.setAccessible(true);
            Object value = field.get(null);
            if (value instanceof BCLFeature<?, ?> feature) {
                FeatureConfigAPI.registerFeature(feature);
                feature.getPlacedFeature().unwrapKey().ifPresent(key -> isFeatureEnabled(key.location()));
            }
        } catch (IllegalAccessException ex) {
            BetterEnd.LOGGER.warning("Failed to register feature config entry for " + field.getName());
        }
    }
}
