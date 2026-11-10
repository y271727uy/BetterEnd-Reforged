package org.betterx.bclib.mixin.client;

import org.betterx.bclib.BCLib;

import org.betterx.bclib.client.LayerDefinitionTracker;

import net.minecraft.client.model.geom.LayerDefinitions;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import com.google.common.collect.ImmutableMap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(LayerDefinitions.class)
public class LayerDefinitionsMixin {
    @Inject(method = "createRoots", at = @At("HEAD"))
    private static void bclib_clearLayerKeys(CallbackInfoReturnable<Map<ModelLayerLocation, LayerDefinition>> cir) {
        LayerDefinitionTracker.clear();
    }

    @WrapOperation(
            method = "createRoots",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/ImmutableMap$Builder;put(Ljava/lang/Object;Ljava/lang/Object;)Lcom/google/common/collect/ImmutableMap$Builder;",
                    remap = false
            )
    )
    private static ImmutableMap.Builder<ModelLayerLocation, LayerDefinition> bclib_dedupeLayerDefinition(
            ImmutableMap.Builder<ModelLayerLocation, LayerDefinition> builder,
            Object key,
            Object value,
            Operation<ImmutableMap.Builder<ModelLayerLocation, LayerDefinition>> original
    ) {
        if (key instanceof ModelLayerLocation layerKey && value instanceof LayerDefinition) {
            if (!LayerDefinitionTracker.tryAdd(layerKey)) {
                BCLib.LOGGER.warning("Skipping duplicate layer definition: {}", layerKey);
                return builder;
            }
        }
        return original.call(builder, key, value);
    }

    @WrapOperation(
            method = {"lambda$createRoots$1", "m_244702_"},
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/ImmutableMap$Builder;put(Ljava/lang/Object;Ljava/lang/Object;)Lcom/google/common/collect/ImmutableMap$Builder;"
            ),
            remap = false,
            require = 0
    )
    private static ImmutableMap.Builder<ModelLayerLocation, LayerDefinition> bclib_dedupeHangingSignLayerDefinition(
            ImmutableMap.Builder<ModelLayerLocation, LayerDefinition> builder,
            Object key,
            Object value,
            Operation<ImmutableMap.Builder<ModelLayerLocation, LayerDefinition>> original
    ) {
        if (key instanceof ModelLayerLocation layerKey && value instanceof LayerDefinition) {
            if (!LayerDefinitionTracker.tryAdd(layerKey)) {
                BCLib.LOGGER.warning("Skipping duplicate hanging sign layer definition: {}", layerKey);
                return builder;
            }
        }
        return original.call(builder, key, value);
    }

    @WrapOperation(
            method = {"lambda$createRoots$0", "m_171111_"},
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/ImmutableMap$Builder;put(Ljava/lang/Object;Ljava/lang/Object;)Lcom/google/common/collect/ImmutableMap$Builder;"
            ),
            remap = false,
            require = 0
    )
    private static ImmutableMap.Builder<ModelLayerLocation, LayerDefinition> bclib_dedupeSignLayerDefinition(
            ImmutableMap.Builder<ModelLayerLocation, LayerDefinition> builder,
            Object key,
            Object value,
            Operation<ImmutableMap.Builder<ModelLayerLocation, LayerDefinition>> original
    ) {
        if (key instanceof ModelLayerLocation layerKey && value instanceof LayerDefinition) {
            if (!LayerDefinitionTracker.tryAdd(layerKey)) {
                BCLib.LOGGER.warning("Skipping duplicate sign layer definition: {}", layerKey);
                return builder;
            }
        }
        return original.call(builder, key, value);
    }
}
