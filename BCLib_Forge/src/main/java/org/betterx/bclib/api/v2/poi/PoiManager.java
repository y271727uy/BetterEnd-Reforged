package org.betterx.bclib.api.v2.poi;

import org.betterx.bclib.api.v2.levelgen.biomes.InternalBiomeAPI;
import org.betterx.bclib.BCLib;
import org.betterx.bclib.mixin.common.PoiTypesAccessor;
import org.betterx.bclib.worlds.together.tag.v3.CommonPoiTags;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;
import org.jetbrains.annotations.ApiStatus;

public class PoiManager {
    public static BCLPoiType register(
            ResourceLocation location,
            Set<BlockState> matchingStates,
            int maxTickets,
            int validRanges
    ) {
        ResourceKey<PoiType> key = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, location);
        PoiType type;
        try {
            type = PoiTypesAccessor.bclib_register(
                    BuiltInRegistries.POINT_OF_INTEREST_TYPE,
                    key,
                    matchingStates,
                    maxTickets,
                    validRanges
            );
        } catch (AssertionError err) {
            if (BCLib.isDatagen()) {
                type = new PoiType(matchingStates, maxTickets, validRanges);
            } else {
                throw err;
            }
        }
        return new BCLPoiType(key, type, matchingStates, maxTickets, validRanges);
    }

    public static void setTag(ResourceKey<PoiType> type, TagKey<Block> tag) {
        var oHolder = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolder(type);
        if (oHolder.isPresent()) {
            setTag(oHolder.get().value(), tag);
            didAddTagFor(oHolder.get(), tag);
        }
    }

    private static void setTag(PoiType type, TagKey<Block> tag) {
        if ((Object) type instanceof PoiTypeExtension ext) {
            ext.bcl_setTag(tag);
        }
    }

    @ApiStatus.Internal
    public static void registerAll() {
        PoiManager.setTag(PoiTypes.FISHERMAN, CommonPoiTags.FISHERMAN_WORKSTATION);
        PoiManager.setTag(PoiTypes.FARMER, CommonPoiTags.FARMER_WORKSTATION);
    }


    private static final List<Holder<PoiType>> TYPES_WITH_TAGS = new ArrayList<>(4);
    private static final Map<BlockState, PoiType> ADDED_BLOCK_STATES = new HashMap<>();

    private static void didAddTagFor(Holder<PoiType> type, TagKey<Block> tag) {
        TYPES_WITH_TAGS.remove(type);
        if (tag != null) TYPES_WITH_TAGS.add(type);
    }


    @ApiStatus.Internal
    public static void updateStates() {
        if (BCLib.isDatagen()) {
            return;
        }
        Map<BlockState, PoiType> typeByState = PoiTypesAccessor.bclib_getTypeByState();
        ADDED_BLOCK_STATES.forEach((state, type) ->
                typeByState.computeIfPresent(state, (key, current) -> current == type ? null : current)
        );
        ADDED_BLOCK_STATES.clear();

        for (Holder<PoiType> type : TYPES_WITH_TAGS) {
            if ((Object) type.value() instanceof PoiTypeExtension ex) {
                TagKey<Block> tag = ex.bcl_getTag();
                if (tag != null) {
                    var registry = InternalBiomeAPI.worldRegistryAccess().registryOrThrow(tag.registry());
                    for (var block : registry.getTagOrEmpty(tag)) {
                        for (var state : block.value().getStateDefinition().getPossibleStates()) {
                            if (typeByState.putIfAbsent(state, type.value()) == null) {
                                ADDED_BLOCK_STATES.put(state, type.value());
                            }
                        }
                    }
                }
            }
        }
    }
}
