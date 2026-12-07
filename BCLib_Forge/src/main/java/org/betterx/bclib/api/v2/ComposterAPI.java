package org.betterx.bclib.api.v2;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ComposterBlock;

public class ComposterAPI {
    public static Block allowCompost(float chance, Block block) {
        if (block != null) {
            allowCompost(chance, block.asItem());
        }
        return block;
    }

    public static Item allowCompost(float chance, Item item) {
        if (item != null && item != Items.AIR) {
            ComposterBlock.COMPOSTABLES.put(item, chance);
        }
        return item;
    }
}
