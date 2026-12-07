package org.betterx.betterend.blocks;

import org.betterx.bclib.interfaces.CustomColorProvider;
import org.betterx.bclib.util.BlocksHelper;

import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.item.ItemColor;

import net.minecraft.world.level.block.state.BlockBehaviour;

public class HydraluxPetalColoredBlock extends HydraluxPetalBlock implements CustomColorProvider {
    public HydraluxPetalColoredBlock(BlockBehaviour.Properties settings) {
        super(settings);
    }

    @Override
    public BlockColor getProvider() {
        return (state, world, pos, tintIndex) -> BlocksHelper.getBlockColor(this);
    }

    @Override
    public ItemColor getItemProvider() {
        return (stack, tintIndex) -> BlocksHelper.getBlockColor(this);
    }

}
