package org.betterx.bclib.worlds.together.surfaceRules;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.api.v2.generator.BCLChunkGenerator;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/** Runs inside Forge with the production Mixins enabled. */
@Mod.EventBusSubscriber(modid = BCLib.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TerrainIsolationVerification {
    @SubscribeEvent
    public static void verify(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            try {
                verifySharedSettings();
            } catch (ReflectiveOperationException exception) {
                throw new AssertionError("Terrain isolation verification failed", exception);
            }
        });
    }

    private static void verifySharedSettings() throws ReflectiveOperationException {
        Biome biome = new Biome.BiomeBuilder()
                .hasPrecipitation(false).temperature(0.5F).downfall(0)
                .specialEffects(new BiomeSpecialEffects.Builder()
                        .fogColor(0).waterColor(0).waterFogColor(0).skyColor(0).build())
                .mobSpawnSettings(MobSpawnSettings.EMPTY)
                .generationSettings(BiomeGenerationSettings.EMPTY).build();
        FixedBiomeSource source = new FixedBiomeSource(Holder.direct(biome));
        NoiseGeneratorSettings settings = NoiseGeneratorSettings.dummy();
        Holder<NoiseGeneratorSettings> shared = Holder.direct(settings);
        NoiseBasedChunkGenerator vanilla = new NoiseBasedChunkGenerator(source, shared);
        BCLChunkGenerator first = new BCLChunkGenerator(source, shared);
        BCLChunkGenerator second = new BCLChunkGenerator(source, shared);
        SurfaceRules.RuleSource original = settings.surfaceRule();
        first.injectSurfaceRules(LevelStem.END);
        second.injectSurfaceRules(LevelStem.END);

        // Emulate a rule reload for one generator using an immutable rule list.
        SurfaceRules.RuleSource added = SurfaceRules.state(Blocks.GOLD_BLOCK.defaultBlockState());
        Field rules = BCLChunkGenerator.class.getDeclaredField("additionalSurfaceRules");
        rules.setAccessible(true);
        rules.set(first, List.of(added));
        Method hook = Arrays.stream(NoiseBasedChunkGenerator.class.getDeclaredMethods())
                .filter(method -> method.getName().contains("bclib_surfaceRules"))
                .findFirst().orElseThrow(() -> new AssertionError("Surface rule Mixin was not applied"));
        hook.setAccessible(true);

        SurfaceRules.RuleSource merged = (SurfaceRules.RuleSource) hook.invoke(first, original);
        require(merged != original, "BCL generator must receive its additional rules");
        require(hook.invoke(first, original) == merged, "merged rules must be cached");
        require(hook.invoke(vanilla, original) == original, "vanilla generator rules changed");
        require(hook.invoke(second, original) == original, "rules leaked into another BCL generator");
        require(settings.surfaceRule() == original, "shared registry settings were modified");

        rules.set(first, List.of());
        require(hook.invoke(first, original) == original, "removed rules survived a reload");
        BCLib.LOGGER.info("Terrain isolation verification passed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
