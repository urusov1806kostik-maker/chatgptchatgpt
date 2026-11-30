package com.realcraft.item;

/** Kinds of craftsman tools. Continuous tools are worked by holding RMB, impact tools by striking. */
public enum ToolKind {
    HAMMER(false), SAW(true), CHISEL(false), KNIFE(true), PLANE(true), DRILL(true), NEEDLE(true),
    ROLLING_PIN(true), PESTLE(true), PAINT_BRUSH(true), PINCERS(true), ENGRAVER(true);

    public final boolean continuous;

    ToolKind(boolean continuous) { this.continuous = continuous; }
}
