package org.betterx.betterend.mixin.client;

import org.betterx.betterend.BetterEnd;
import org.betterx.betterend.world.generator.GeneratorOptions;

import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ModelBakery.class)
public abstract class ModelLoaderMixin {
    @ModifyArg(method = "loadModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/FileToIdConverter;idToFile(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation be_switchModelOnLoad(ResourceLocation id) {
        if (!GeneratorOptions.changeChorusPlant() || !id.getNamespace().equals("minecraft")) {
            return id;
        }
        return switch (id.getPath()) {
            case "chorus_flower" -> BetterEnd.makeID("custom_chorus_flower");
            case "chorus_plant" -> BetterEnd.makeID("custom_chorus_plant");
            default -> id;
        };
    }
}
