package org.betterx.bclib.datagen;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.api.v2.generator.BCLChunkGenerator;
import org.betterx.bclib.datagen.advancement.BCLAdvancementDataProvider;
import org.betterx.bclib.datagen.advancement.RecipeDataProvider;
import org.betterx.bclib.datagen.integrations.NullscapeBiomes;
import org.betterx.bclib.datagen.preset.WorldPresetDataProvider;
import org.betterx.bclib.datagen.worldgen.BiomeDatagenProvider;
import org.betterx.bclib.datagen.worldgen.BlockTagProvider;
import org.betterx.bclib.datagen.worldgen.ItemTagProvider;
import org.betterx.bclib.worlds.together.WorldsTogether;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.common.data.ForgeAdvancementProvider;
import net.minecraftforge.common.data.DatapackBuiltinEntriesProvider;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@Mod.EventBusSubscriber(modid = BCLib.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class BCLibDatagen {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        ensureChunkGeneratorCodec();
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> registriesFuture = event.getLookupProvider();

        RegistrySetBuilder registryBuilder = new RegistrySetBuilder();
        BCLRegistrySupplier.INSTANCE.bootstrapRegistries(registryBuilder);

        if (event.includeServer()) {
            DatapackBuiltinEntriesProvider entriesProvider = new DatapackBuiltinEntriesProvider(
                    output,
                    registriesFuture,
                    registryBuilder,
                    Set.of(BCLib.MOD_ID, WorldsTogether.MOD_ID)
            );
            generator.addProvider(true, entriesProvider);
            registriesFuture = entriesProvider.getRegistryProvider();

            BCLib.LOGGER.info("Bootstrap gatherData");
            NullscapeBiomes.ensureStaticallyLoaded();
            generator.addProvider(true, new BiomeDatagenProvider(output, registriesFuture, existingFileHelper));

            generator.addProvider(true, new BlockTagProvider(output, registriesFuture, existingFileHelper));
            generator.addProvider(true, new ItemTagProvider(output, registriesFuture, existingFileHelper));
            generator.addProvider(true, new RecipeDataProvider(output));
            generator.addProvider(true, new WorldPresetDataProvider(output, registriesFuture, existingFileHelper));
            generator.addProvider(
                    true,
                    new ForgeAdvancementProvider(
                            output,
                            registriesFuture,
                            existingFileHelper,
                            List.of(new BCLAdvancementDataProvider())
                    )
            );
        }
    }

    private static void ensureChunkGeneratorCodec() {
        ResourceLocation id = BCLib.makeID("betterx");
        if (!BuiltInRegistries.CHUNK_GENERATOR.containsKey(id)) {
            Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id, BCLChunkGenerator.CODEC);
        }
    }
}
