package com.realcraft.construction;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** How a block is assembled in place, and in how many visible steps. */
public enum ConstructionKind {
    LADDER(4), FENCE(3), DOOR(3), PANE(3), BOOKSHELF(4), BED(3), WALL(4), GENERIC(3);

    public final int steps;

    ConstructionKind(int steps) { this.steps = steps; }

    public static ConstructionKind of(BlockState s) {
        Block b = s.getBlock();
        if (b instanceof LadderBlock) return LADDER;
        if (b instanceof FenceBlock || b instanceof FenceGateBlock) return FENCE;
        if (b instanceof DoorBlock) return DOOR;
        if (b instanceof IronBarsBlock) return PANE;
        if (s.is(net.minecraft.world.level.block.Blocks.BOOKSHELF)) return BOOKSHELF;
        if (b instanceof BedBlock) return BED;
        if (b instanceof WallBlock || s.is(BlockTags.WALLS)) return WALL;
        return null;
    }
}
