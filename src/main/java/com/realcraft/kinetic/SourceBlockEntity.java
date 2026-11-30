package com.realcraft.kinetic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.tags.FluidTags;

/** Power sources: hand crank, water wheel, windmill. */
public class SourceBlockEntity extends KineticBlockEntity {
    public enum Kind { CRANK, WATER, WIND }

    public final Kind kind;
    private int crankTicks, output;

    public SourceBlockEntity(BlockEntityType<?> t, BlockPos p, BlockState s, Kind k) { super(t, p, s); this.kind = k; }

    public void crank() {
        boolean was = crankTicks > 0;
        crankTicks = Math.min(crankTicks + 40, 80);
        if (!was) { output = 4; KineticNetwork.schedule(level, worldPosition); }
    }

    @Override public int supply() { return output; }

    int compute() {
        return switch (kind) {
            case CRANK -> crankTicks > 0 ? 4 : 0;
            case WATER -> {
                int flowing = 0;
                for (Direction d : Direction.values()) {
                    FluidState f = level.getFluidState(worldPosition.relative(d));
                    if (f.is(FluidTags.WATER) && (!f.isSource() || d == Direction.DOWN)) flowing++;
                }
                yield flowing > 0 ? 8 : 0;
            }
            case WIND -> {
                BlockPos front = worldPosition.relative(getBlockState().getValue(KineticBlocks.FACING));
                boolean open = level.canSeeSky(front) && level.getHeight(Heightmap.Types.MOTION_BLOCKING, front.getX(), front.getZ()) <= front.getY() + 1;
                if (!open) yield 0;
                int p = worldPosition.getY() >= 100 ? 16 : worldPosition.getY() >= 64 ? 12 : 6;
                if (level.isThundering()) p += 6; else if (level.isRaining()) p += 3;
                yield p;
            }
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SourceBlockEntity be) {
        if (be.crankTicks > 0) be.crankTicks--;
        if (be.kind == Kind.CRANK || level.getGameTime() % 40 == pos.asLong() % 40) {
            int o = be.compute();
            if (o != be.output) { be.output = o; KineticNetwork.schedule(level, pos); }
        }
    }
}
