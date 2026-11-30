package com.realcraft.station;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** What kind of physical work a recipe step is. Drives sounds, particles and workpiece animation. */
public enum WorkAction implements StringRepresentable {
    CHOP(Anim.SPLIT, Fx.CHIPS, "chop"),
    SPLIT(Anim.SPLIT, Fx.CHIPS, "chop"),
    SAW(Anim.SAW, Fx.SAWDUST, "saw"),
    PLANE(Anim.CARVE, Fx.CHIPS, "plane"),
    DRILL(Anim.CARVE, Fx.SAWDUST, "drill"),
    CARVE(Anim.CARVE, Fx.CHIPS, "carve"),
    JOIN(Anim.CONVERGE, Fx.CRIT, "join"),
    HAMMER(Anim.FORGE, Fx.SPARKS, "forge_hit"),
    CHISEL(Anim.CARVE, Fx.STONE_DUST, "chisel"),
    CRUSH(Anim.SPLIT, Fx.STONE_DUST, "crush"),
    POLISH(Anim.CARVE, Fx.STONE_DUST, "polish"),
    CUT(Anim.SPLIT, Fx.CHIPS, "cut"),
    KNEAD(Anim.SQUASH, Fx.FLOUR, "knead"),
    ROLL(Anim.SQUASH, Fx.FLOUR, "roll"),
    MIX(Anim.CONVERGE, Fx.FLOUR, "mix"),
    GRIND(Anim.GRIND, Fx.STONE_DUST, "grind"),
    MILL(Anim.GRIND, Fx.FLOUR, "mill"),
    WEAVE(Anim.CONVERGE, Fx.FIBRES, "weave"),
    SPIN(Anim.GRIND, Fx.FIBRES, "weave"),
    SEW(Anim.CONVERGE, Fx.FIBRES, "sew"),
    SHAPE(Anim.SPIN, Fx.CLAY, "shape"),
    PAINT(Anim.CARVE, Fx.PAINT, "paint"),
    ASSEMBLE(Anim.CONVERGE, Fx.CRIT, "assemble"),
    BIND(Anim.CONVERGE, Fx.FIBRES, "bind"),
    KNAP(Anim.CARVE, Fx.STONE_DUST, "chisel"),
    PRESS(Anim.SQUASH, Fx.CHIPS, "join"),
    HEAT(Anim.NONE, Fx.SPARKS, "forge_hit"),
    COOK(Anim.NONE, Fx.STEAM, "sizzle"),
    BREW(Anim.NONE, Fx.STEAM, "bubble"),
    CAST(Anim.NONE, Fx.STEAM, "quench");

    public static final Codec<WorkAction> CODEC = StringRepresentable.fromEnum(WorkAction::values);

    /** Workpiece deformation style while in progress. */
    public enum Anim { NONE, SPLIT, SAW, CARVE, CONVERGE, FORGE, SQUASH, GRIND, SPIN }
    /** Particle style. */
    public enum Fx { CHIPS, SAWDUST, CRIT, SPARKS, STONE_DUST, FLOUR, FIBRES, CLAY, PAINT, STEAM }

    public final Anim anim;
    public final Fx fx;
    public final String sound;

    WorkAction(Anim anim, Fx fx, String sound) {
        this.anim = anim;
        this.fx = fx;
        this.sound = sound;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    @Override
    public String getSerializedName() { return id(); }
}
