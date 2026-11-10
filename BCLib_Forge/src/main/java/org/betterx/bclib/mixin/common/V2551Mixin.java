package org.betterx.bclib.mixin.common;


import org.betterx.bclib.api.v2.generator.BCLChunkGenerator;

import com.google.common.collect.ImmutableMap;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.types.templates.TypeTemplate;
import net.minecraft.util.datafix.schemas.V2551;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;
import java.util.function.Supplier;

@Mixin(V2551.class)
public class V2551Mixin {
    @ModifyExpressionValue(
            method = {
                    "lambda$registerTypes$5(Lcom/mojang/datafixers/schemas/Schema;)Lcom/mojang/datafixers/types/templates/TypeTemplate;",
                    "m_17946_(Lcom/mojang/datafixers/schemas/Schema;)Lcom/mojang/datafixers/types/templates/TypeTemplate;"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/ImmutableMap;of(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Lcom/google/common/collect/ImmutableMap;"
            ),
            remap = false
    )
    private static ImmutableMap<String, Supplier<TypeTemplate>> bcl_addGenerator(
            ImmutableMap<String, Supplier<TypeTemplate>> base
    ) {
        Map<String, Supplier<TypeTemplate>> updated = base.containsKey("bclib:betterx")
                ? base : BCLChunkGenerator.addGeneratorDSL(base);
        return updated == base ? base : ImmutableMap.copyOf(updated);
    }
}

