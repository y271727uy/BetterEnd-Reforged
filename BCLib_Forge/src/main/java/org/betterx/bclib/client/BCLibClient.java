package org.betterx.bclib.client;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.api.v2.ModIntegrationAPI;
import org.betterx.bclib.api.v2.PostInitAPI;
import org.betterx.bclib.api.v2.dataexchange.DataExchangeAPI;
import org.betterx.bclib.client.textures.AtlasSetManager;
import org.betterx.bclib.client.textures.SpriteLister;
import org.betterx.bclib.config.Configs;
import org.betterx.bclib.interfaces.AirSelectionItem;
import org.betterx.bclib.interfaces.CustomColorProvider;
import org.betterx.bclib.interfaces.SurvivesOnSpecialGround;
import org.betterx.bclib.recipes.AlloyingRecipe;
import org.betterx.bclib.recipes.AnvilRecipe;
import org.betterx.bclib.worlds.together.WorldsTogether;

import net.minecraft.client.Minecraft;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = BCLib.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class BCLibClient {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ModIntegrationAPI.registerAll();
            DataExchangeAPI.prepareClientside();
            PostInitAPI.postInit(true);
            MinecraftForge.EVENT_BUS.addListener(BCLibClient::onBlockItemTooltip);

            WorldsTogether.SURPRESS_EXPERIMENTAL_DIALOG = Configs.CLIENT_CONFIG.suppressExperimentalDialog();

            AtlasSetManager.addSource(AtlasSetManager.VANILLA_BLOCKS, new SpriteLister("entity/chest"));
            AtlasSetManager.addSource(AtlasSetManager.VANILLA_BLOCKS, new SpriteLister("blocks"));
            if (BCLib.isDevEnvironment()) {
                MinecraftForge.EVENT_BUS.addListener(BCLibClient::renderAirSelection);
            }
        });
    }

    private static void onBlockItemTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().getItem() instanceof BlockItem item
                && item.getBlock() instanceof SurvivesOnSpecialGround plant) {
            SurvivesOnSpecialGround.appendHoverText(plant, event.getToolTip());
        }
    }

    private static void renderAirSelection(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null
                || !(minecraft.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.MISS
                || !(minecraft.player.getMainHandItem().getItem() instanceof AirSelectionItem selection)
                || !selection.renderAirSelection()) {
            return;
        }

        BlockPos pos = hit.getBlockPos();
        Vec3 camera = event.getCamera().getPosition();
        int color = selection.airSelectionColor();
        LevelRenderer.renderLineBox(
                event.getPoseStack(),
                minecraft.renderBuffers().bufferSource().getBuffer(RenderType.lines()),
                new AABB(pos).move(-camera.x, -camera.y, -camera.z),
                FastColor.ARGB32.red(color) / 255.0F,
                FastColor.ARGB32.green(color) / 255.0F,
                FastColor.ARGB32.blue(color) / 255.0F,
                FastColor.ARGB32.alpha(color) / 255.0F
        );
    }

    @SubscribeEvent
    public static void onRegisterRecipeBookCategories(RegisterRecipeBookCategoriesEvent event) {
        event.registerRecipeCategoryFinder(AnvilRecipe.TYPE, recipe -> RecipeBookCategories.UNKNOWN);
        event.registerRecipeCategoryFinder(AlloyingRecipe.TYPE, recipe -> RecipeBookCategories.UNKNOWN);
    }

    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof CustomColorProvider provider) {
                event.register(provider.getProvider(), block);
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof CustomColorProvider provider) {
                Item item = block.asItem();
                if (item != Items.AIR) {
                    event.register(provider.getItemProvider(), item);
                }
            }
        }
    }


}
