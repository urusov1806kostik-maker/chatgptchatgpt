package com.realcraft.kinetic;

import java.util.Locale;

/**
 * Powered machines. "Head" machines work the station below them with a built-in tool (all station recipes apply);
 * processing machines have their own input/output and use existing recipes of a station type.
 */
public enum MachineType implements net.minecraft.util.StringRepresentable {
    MECHANICAL_SAW(4, false), CRUSHER(8, false), PRESS(6, false),
    AUTO_HAMMER(4, true), DRILL_PRESS(4, true), MIXER(2, true);

    public final int demand;
    public final boolean head;

    MachineType(int demand, boolean head) { this.demand = demand; this.head = head; }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    @Override public String getSerializedName() { return id(); }
}
