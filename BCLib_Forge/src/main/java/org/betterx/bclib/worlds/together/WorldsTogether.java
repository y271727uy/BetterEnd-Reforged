package org.betterx.bclib.worlds.together;

import org.betterx.bclib.worlds.together.surfaceRules.SurfaceRuleRegistry;
import org.betterx.bclib.worlds.together.tag.v3.TagManager;
import org.betterx.bclib.worlds.together.util.Logger;
import org.betterx.bclib.worlds.together.world.WorldConfig;
import org.betterx.bclib.worlds.together.worldPreset.WorldPresets;

import net.minecraft.resources.ResourceLocation;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;

public class WorldsTogether {
    public static boolean SURPRESS_EXPERIMENTAL_DIALOG = false;
    public static boolean FORCE_SERVER_TO_BETTERX_PRESET = false;
    public static final String MOD_ID = "worlds_together";
    public static final Logger LOGGER = new Logger(MOD_ID);
    public static final boolean RUNS_TERRABLENDER = ModList.get().isLoaded("terrablender");

    public static boolean isDevEnvironment() {
        return !FMLEnvironment.production;
    }

    public static void onInitialize() {
        TagManager.ensureStaticallyLoaded();
        SurfaceRuleRegistry.ensureStaticallyLoaded();


        WorldConfig.registerModCache(WorldsTogether.MOD_ID);
        WorldPresets.ensureStaticallyLoaded();
    }

    public static ResourceLocation makeID(String s) {
        return new ResourceLocation(MOD_ID, s);
    }
}
