package org.betterx.betterend.client;

import org.betterx.betterend.BetterEnd;
import org.betterx.betterend.client.render.ArmoredElytraLayer;
import org.betterx.betterend.client.render.BetterEndSkyEffect;
import org.betterx.betterend.interfaces.MultiModelItem;
import org.betterx.betterend.item.CrystaliteArmor;
import org.betterx.betterend.particle.*;
import org.betterx.betterend.recipe.builders.InfusionRecipe;
import org.betterx.betterend.registry.*;
import org.betterx.betterend.world.generator.GeneratorOptions;

import net.minecraft.ChatFormatting;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = BetterEnd.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class BetterEndClient {
    private static final ModelResourceLocation CHECK_FLOWER_ID = new ModelResourceLocation(
            new ResourceLocation("minecraft", "chorus_flower"),
            "inventory"
    );
    private static final ModelResourceLocation CHECK_PLANT_ID = new ModelResourceLocation(
            new ResourceLocation("minecraft", "chorus_plant"),
            "inventory"
    );
    private static final ModelResourceLocation TO_LOAD_FLOWER_ID = new ModelResourceLocation(
            BetterEnd.makeID("custom_chorus_flower"),
            "inventory"
    );
    private static final ModelResourceLocation TO_LOAD_PLANT_ID = new ModelResourceLocation(
            BetterEnd.makeID("custom_chorus_plant"),
            "inventory"
    );

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            EndBlocks.ensureStaticallyLoaded();
            EndBlocks.getWoodTypes().forEach(Sheets::addWoodType);

            EndModelProviders.register();
            MultiModelItem.register();
            ClientOptions.init();
            EndScreens.register();
            MinecraftForge.EVENT_BUS.addListener(BetterEndClient::onItemTooltip);
        });
    }

    @SubscribeEvent
    public static void onRegisterRecipeBookCategories(RegisterRecipeBookCategoriesEvent event) {
        event.registerRecipeCategoryFinder(InfusionRecipe.TYPE, recipe -> RecipeBookCategories.UNKNOWN);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(EndParticles.GLOWING_SPHERE, ParticleGlowingSphere.FactoryGlowingSphere::new);
        event.registerSpriteSet(EndParticles.PORTAL_SPHERE, PaticlePortalSphere.FactoryPortalSphere::new);
        event.registerSpriteSet(EndParticles.INFUSION, InfusionParticle.InfusionFactory::new);
        event.registerSpriteSet(EndParticles.SULPHUR_PARTICLE, ParticleSulphur.FactorySulphur::new);
        event.registerSpriteSet(EndParticles.GEYSER_PARTICLE, ParticleGeyser.FactoryGeyser::new);
        event.registerSpriteSet(EndParticles.SNOWFLAKE, ParticleSnowflake.FactorySnowflake::new);
        event.registerSpriteSet(EndParticles.AMBER_SPHERE, ParticleGlowingSphere.FactoryGlowingSphere::new);
        event.registerSpriteSet(EndParticles.BLACK_SPORE, ParticleBlackSpore.FactoryBlackSpore::new);
        event.registerSpriteSet(EndParticles.TENANEA_PETAL, ParticleTenaneaPetal.FactoryTenaneaPetal::new);
        event.registerSpriteSet(EndParticles.JUNGLE_SPORE, ParticleJungleSpore.FactoryJungleSpore::new);
        event.registerSpriteSet(EndParticles.FIREFLY, FireflyParticle.FireflyParticleFactory::new);
        event.registerSpriteSet(EndParticles.SMARAGDANT, SmaragdantParticle.SmaragdantParticleFactory::new);
        event.registerSpriteSet(EndParticles.INFUSION_MIST, InfusionMistParticle.FactoryInfusionMist::new);
        event.registerSpriteSet(
                EndParticles.INFUSION_MIST_NORTH,
                sprites -> new InfusionMistParticle.FactoryInfusionMist(sprites, InfusionMistParticle.NORTH_RGB)
        );
    }

    @SubscribeEvent
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        if (!ClientOptions.isCustomSky()) {
            return;
        }
        event.register(new ResourceLocation("minecraft", "the_end"), new BetterEndSkyEffect());
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        EndEntitiesRenders.registerRenderers(event);
        EndBlockEntityRenders.registerRenderers(event);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        EndEntitiesRenders.registerLayerDefinitions(event);
    }

    @SubscribeEvent
    public static void addElytraLayers(EntityRenderersEvent.AddLayers event) {
        Set<LivingEntityRenderer<?, ?>> added = Collections.newSetFromMap(new IdentityHashMap<>());
        for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                addElytraLayer(renderer, event.getEntityModels(), added);
            }
        }
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!DefaultAttributes.hasSupplier(type)) continue;
            LivingEntityRenderer<?, ?> renderer = getLivingRenderer(event, type);
            if (renderer instanceof ArmorStandRenderer || renderer instanceof HumanoidMobRenderer<?, ?>) {
                addElytraLayer(renderer, event.getEntityModels(), added);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static LivingEntityRenderer<?, ?> getLivingRenderer(EntityRenderersEvent.AddLayers event, EntityType<?> type) {
        try {
            return event.getRenderer((EntityType<? extends LivingEntity>) type);
        } catch (ClassCastException ignored) {
            // A living entity type can have a renderer that does not extend LivingEntityRenderer.
            return null;
        }
    }

    private static <T extends LivingEntity, M extends EntityModel<T>> void addElytraLayer(
            LivingEntityRenderer<T, M> renderer, EntityModelSet models, Set<LivingEntityRenderer<?, ?>> added
    ) {
        if (renderer != null && added.add(renderer)) {
            renderer.addLayer(new ArmoredElytraLayer<>(renderer, models));
        }
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        if (!GeneratorOptions.changeChorusPlant()) {
            return;
        }
        event.register(TO_LOAD_FLOWER_ID);
        event.register(TO_LOAD_PLANT_ID);
    }

    @SubscribeEvent
    public static void onModifyBakedModels(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, net.minecraft.client.resources.model.BakedModel> models = event.getModels();
        if (GeneratorOptions.changeChorusPlant()) {
            var flowerModel = models.get(TO_LOAD_FLOWER_ID);
            var plantModel = models.get(TO_LOAD_PLANT_ID);
            if (flowerModel != null) {
                models.put(CHECK_FLOWER_ID, flowerModel);
            }
            if (plantModel != null) {
                models.put(CHECK_PLANT_ID, plantModel);
            }
        }
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof CrystaliteArmor)) return;

        var player = event.getEntity();
        boolean hasSet = player != null && CrystaliteArmor.hasFullSet(player);
        MutableComponent setDesc = Component.translatable("tooltip.armor.crystalite_set");
        setDesc.setStyle(Style.EMPTY.applyFormats(
                hasSet ? ChatFormatting.BLUE : ChatFormatting.DARK_GRAY,
                ChatFormatting.ITALIC
        ));
        event.getToolTip().add(Component.empty());
        event.getToolTip().add(setDesc);
    }
}
