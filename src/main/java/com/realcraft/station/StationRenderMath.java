package com.realcraft.station;

import net.minecraft.core.Direction;

/** Shared layout math (server particles + client renderer). */
public final class StationRenderMath {
    private StationRenderMath() {}

    /** Slot offset rotated into world space for the given facing: {x, z}. */
    public static float[] worldOffset(StationType type, int slot, Direction facing) {
        float[] o = type.slotOffset(slot);
        float x = o[0], z = o[1];
        return switch (facing) {
            case SOUTH -> new float[]{-x, -z};
            case WEST -> new float[]{z, -x};
            case EAST -> new float[]{-z, x};
            default -> new float[]{x, z};
        };
    }
}
