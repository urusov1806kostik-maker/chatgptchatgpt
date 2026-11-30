package com.realcraft;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class RCConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue DISABLE_VANILLA_CRAFTING;
    public static final ModConfigSpec.BooleanValue GRID_FALLBACK;
    public static final ModConfigSpec.DoubleValue FALLBACK_WORK_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue WORK_SPEED;
    public static final ModConfigSpec.BooleanValue HOT_ITEMS_BURN;
    public static final ModConfigSpec.IntValue HIT_COOLDOWN;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("crafting");
        DISABLE_VANILLA_CRAFTING = b.comment("Disable the vanilla 2x2 inventory grid and crafting table GUI crafting.")
                .define("disableVanillaCrafting", true);
        GRID_FALLBACK = b.comment("Allow every vanilla/modded crafting-table recipe to be assembled physically on the Universal Assembly Workbench.",
                        "This is the safety net that guarantees no recipe becomes unobtainable.")
                .define("gridFallback", true);
        FALLBACK_WORK_MULTIPLIER = b.comment("Work multiplier for recipes made through the generic grid fallback (specialised stations are faster).")
                .defineInRange("fallbackWorkMultiplier", 1.5, 0.1, 10.0);
        WORK_SPEED = b.comment("Global multiplier for the amount of work every tool stroke applies. Higher = faster crafting.")
                .defineInRange("workSpeed", 1.0, 0.1, 20.0);
        HIT_COOLDOWN = b.comment("Minimum ticks between two work strokes of one player (server-side anti-spam).")
                .defineInRange("hitCooldown", 5, 1, 40);
        b.pop();
        b.push("heat");
        HOT_ITEMS_BURN = b.comment("Hot metal in your inventory burns you unless you hold smithing tongs.")
                .define("hotItemsBurn", true);
        b.pop();
        SPEC = b.build();
    }

    private RCConfig() {}
}
