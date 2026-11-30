package com.realcraft.kinetic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Connection rules of turning blocks. */
public interface KineticBlock {
    Direction.Axis axis(BlockState s);

    /** Does this block pass rotation through the given face? */
    boolean connects(BlockState s, Direction face);

    default boolean isGear(BlockState s) { return false; }

    default int demand(BlockState s) { return 0; }

    static void changed(Level level, BlockPos pos) {
        if (!level.isClientSide) KineticNetwork.schedule(level, pos);
    }

    @SuppressWarnings("unused")
    private static Block dummy() { return null; }
}
