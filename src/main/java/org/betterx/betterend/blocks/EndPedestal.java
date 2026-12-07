package org.betterx.betterend.blocks;

import org.betterx.bclib.behaviours.interfaces.BehaviourMetal;
import org.betterx.bclib.behaviours.interfaces.BehaviourStone;
import org.betterx.bclib.behaviours.interfaces.BehaviourWood;
import org.betterx.betterend.blocks.basis.PedestalBlock;

import net.minecraft.world.level.block.Block;

public abstract class EndPedestal extends PedestalBlock {

    protected EndPedestal(Block parent) {
        super(parent);
    }

    public static class Stone extends EndPedestal implements BehaviourStone {
        public Stone(Block parent) {
            super(parent);
        }

    }

    public static class Wood extends EndPedestal implements BehaviourWood {
        public Wood(Block parent) {
            super(parent);
        }

    }

    public static class Metal extends EndPedestal implements BehaviourMetal {
        public Metal(Block parent) {
            super(parent);
        }

    }
}
