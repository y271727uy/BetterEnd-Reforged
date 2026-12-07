package org.betterx.betterend.mixin.common;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.betterx.betterend.BetterEnd;
import org.betterx.betterend.registry.EndBlocks;
import org.betterx.betterend.world.generator.GeneratorOptions;
import org.betterx.betterend.world.generator.TerrainGenerator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.WritableLevelData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin extends Level {
    protected ServerLevelMixin(
            WritableLevelData writableLevelData,
            ResourceKey<Level> resourceKey,
            RegistryAccess registryAccess,
            Holder<DimensionType> holder,
            Supplier<ProfilerFiller> supplier,
            boolean bl,
            boolean bl2,
            long l,
            int i
    ) {
        super(writableLevelData, resourceKey, registryAccess, holder, supplier, bl, bl2, l, i);
    }

    @WrapOperation(
            method = "<init>",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Holder;is(Lnet/minecraft/resources/ResourceKey;)Z")
    )
    private boolean be_dragonFight(Holder<DimensionType> dimensionType, ResourceKey<DimensionType> key, Operation<Boolean> original) {
        // The chunk source has already been assigned at this point in the constructor.
        return original.call(dimensionType, key)
                && (GeneratorOptions.hasDragonFights()
                || !BuiltinDimensionTypes.END.equals(key)
                || !GeneratorOptions.isBetterXEnd((ServerLevel) (Object) this));
    }


    @Inject(method = "makeObsidianPlatform", at = @At("HEAD"), cancellable = true)
    private static void be_createObsidianPlatform(ServerLevel serverLevel, CallbackInfo info) {
        if (GeneratorOptions.isBetterXEnd(serverLevel)) {
            TerrainGenerator.makeObsidianPlatform(serverLevel, info);
        }
    }

    @WrapOperation(
            method = "tickChunk",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z")
    )
    private boolean be_replaceFreezingIce(
            ServerLevel level, BlockPos pos, BlockState state, Operation<Boolean> original
    ) {
        if (state.is(Blocks.ICE)) {
            boolean betterEndBiome = level.getBiome(pos)
                                          .unwrapKey()
                                          .map(key -> BetterEnd.MOD_ID.equals(key.location().getNamespace()))
                                          .orElse(false);
            if (betterEndBiome) {
                state = EndBlocks.EMERALD_ICE.defaultBlockState();
            }
        }
        return original.call(level, pos, state);
    }
}
