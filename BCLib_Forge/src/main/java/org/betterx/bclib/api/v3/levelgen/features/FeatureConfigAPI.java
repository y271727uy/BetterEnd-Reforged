package org.betterx.bclib.api.v3.levelgen.features;

import org.betterx.bclib.interfaces.PlacedFeatureConfigIdCache;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class FeatureConfigAPI {
    private static final Map<String, Predicate<ResourceLocation>> FEATURE_CONFIGS = new ConcurrentHashMap<>();
    private static final Map<PlacedFeature, ResourceLocation> KNOWN_PLACED_FEATURES = new ConcurrentHashMap<>();
    private static final Object NO_ID = new Object();

    private FeatureConfigAPI() {
    }

    public static void register(String modId, Predicate<ResourceLocation> isEnabled) {
        FEATURE_CONFIGS.put(modId, isEnabled);
    }

    public static boolean isFeatureEnabled(BCLFeature<?, ?> feature) {
        if (feature == null) {
            return false;
        }

        Optional<ResourceKey<PlacedFeature>> key = feature.getPlacedFeature().unwrapKey();
        if (key.isEmpty()) {
            return true;
        }

        ResourceLocation id = key.get().location();
        KNOWN_PLACED_FEATURES.put(feature.getPlacedFeature().value(), id);
        Predicate<ResourceLocation> config = FEATURE_CONFIGS.get(id.getNamespace());
        return config == null || config.test(id);
    }

    public static void registerFeature(BCLFeature<?, ?> feature) {
        if (feature == null) {
            return;
        }

        feature.getPlacedFeature()
               .unwrapKey()
               .map(ResourceKey::location)
               .ifPresent(id -> KNOWN_PLACED_FEATURES.put(feature.getPlacedFeature().value(), id));
    }

    /**
     * Called for every feature placement during worldgen, so the id is resolved once per
     * {@link PlacedFeature} instance and cached on it (see {@link PlacedFeatureConfigIdCache}).
     */
    public static boolean isPlacedFeatureEnabled(PlacedFeature feature, RegistryAccess registryAccess) {
        if (feature == null || registryAccess == null || FEATURE_CONFIGS.isEmpty()) {
            return true;
        }

        Object cached;
        if ((Object) feature instanceof PlacedFeatureConfigIdCache cache) {
            cached = cache.bclib_getConfigId();
            if (cached == null) {
                cached = resolveConfigId(feature, registryAccess);
                if (cached == null) {
                    return true; // registry not available yet, retry next time
                }
                cache.bclib_setConfigId(cached);
            }
        } else {
            cached = resolveConfigId(feature, registryAccess);
        }

        if (!(cached instanceof ResourceLocation id)) {
            return true;
        }
        Predicate<ResourceLocation> config = FEATURE_CONFIGS.get(id.getNamespace());
        return config == null || config.test(id);
    }

    /**
     * @return the feature id, {@link #NO_ID} if it has none (e.g. inline features),
     * or {@code null} if the registry cannot be queried right now
     */
    private static Object resolveConfigId(PlacedFeature feature, RegistryAccess registryAccess) {
        Registry<PlacedFeature> registry = registryAccess.registry(Registries.PLACED_FEATURE).orElse(null);
        if (registry == null) {
            return null;
        }
        Optional<ResourceKey<PlacedFeature>> key = registry.getResourceKey(feature);
        if (key.isPresent()) {
            return key.get().location();
        }
        ResourceLocation known = KNOWN_PLACED_FEATURES.get(feature);
        return known != null ? known : NO_ID;
    }
}
