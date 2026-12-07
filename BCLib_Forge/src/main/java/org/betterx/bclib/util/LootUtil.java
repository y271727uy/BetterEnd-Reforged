package org.betterx.bclib.util;

import org.betterx.bclib.interfaces.tools.*;
import org.betterx.bclib.items.tool.BaseShearsItem;
import org.betterx.bclib.worlds.together.tag.v3.CommonItemTags;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;
import java.util.Optional;

public class LootUtil {
    public static Optional<List<ItemStack>> getDrops(
            BlockBehaviour block,
            BlockState state,
            LootParams.Builder builder
    ) {
        ResourceLocation tableID = block.getLootTable();
        if (tableID == BuiltInLootTables.EMPTY) {
            return Optional.empty();
        }

        final LootParams ctx = builder.withParameter(LootContextParams.BLOCK_STATE, state)
                                      .create(LootContextParamSets.BLOCK);
        final ServerLevel level = ctx.getLevel();
        final LootTable table = level.getServer().getLootData().getLootTable(tableID);

        if (table == LootTable.EMPTY) return Optional.empty();
        return Optional.of(table.getRandomItems(ctx));
    }

    public static boolean isCorrectTool(ItemLike block, BlockState state, ItemStack tool) {
        if (tool == null) return false;
        if (state != null && tool.isCorrectToolForDrops(state)) return true;

        if (block instanceof AddMineableAxe) {
            if (tool.is(ItemTags.AXES)) return true;
        }
        if (block instanceof AddMineablePickaxe) {
            if (tool.is(ItemTags.PICKAXES)) return true;
        }
        if (block instanceof AddMineableHoe) {
            if (tool.is(ItemTags.HOES)) return true;
        }
        if (block instanceof AddMineableShovel) {
            if (tool.is(ItemTags.SHOVELS)) return true;
        }
        if (block instanceof AddMineableSword) {
            if (tool.is(ItemTags.SWORDS)) return true;
        }
        if (block instanceof AddMineableShears) {
            if (BaseShearsItem.isShear(tool)) return true;
        }
        if (block instanceof AddMineableHammer) {
            if (tool.is(CommonItemTags.HAMMERS)) return true;
        }
        return false;
    }
}
