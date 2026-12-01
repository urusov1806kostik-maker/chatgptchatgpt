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
    // Advanced Crafting Expansion — every system can be switched off
    public static final ModConfigSpec.BooleanValue QUALITY, STATION_WEAR, DISASSEMBLY, SHARPENING, PHYSICAL_REPAIR, LADLE, ALLOYS, BLUEPRINTS,
            BELT, LIQUIDS, DRYING, PAINTING, ENGRAVING, VISES, MACHINES, JEWELRY, CUSTOM_TOOLS, COOP, PHYSICAL_BUILDING, SNEAK_INSTANT_BUILD,
            HAND_ANIMATIONS, MINIGAMES;
    public static final ModConfigSpec.DoubleValue QUALITY_DIFFICULTY, JEWELRY_EFFECTS, FAST_BUILD, MACHINE_SPEED;
    // Temperature & Packaging
    public static final ModConfigSpec.BooleanValue ENV_COOLING, OVERHEATING, HEAT_PARTICLES, PACKAGING, HEAVY_CARRY, CARGO;
    public static final ModConfigSpec.DoubleValue COOLING_SPEED;
    // compatibility with shaders and visual mods
    public static final ModConfigSpec.BooleanValue EXTRA_RENDERING, HEAT_GLOW;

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
        b.push("systems");
        QUALITY = b.comment("Crafted tools, armour and parts get a quality: Low / Normal / Good / Masterwork.").define("quality", true);
        QUALITY_DIFFICULTY = b.comment("Higher = harder to reach good quality.").defineInRange("qualityDifficulty", 1.0, 0.25, 4.0);
        STATION_WEAR = b.comment("Stations slowly wear out and need a maintenance kit; upgrades with alloy fittings.").define("stationWear", true);
        DISASSEMBLY = b.define("disassembly", true);
        SHARPENING = b.define("sharpening", true);
        PHYSICAL_REPAIR = b.comment("Disable anvil/grid repair by combining; repair parts on stations instead.").define("physicalRepair", true);
        LADLE = b.define("crucibleAndLadle", true);
        ALLOYS = b.define("alloys", true);
        BLUEPRINTS = b.define("blueprints", true);
        BELT = b.define("craftsmansBelt", true);
        LIQUIDS = b.define("liquids", true);
        DRYING = b.define("drying", true);
        PAINTING = b.define("painting", true);
        ENGRAVING = b.define("engraving", true);
        VISES = b.define("vises", true);
        MACHINES = b.define("machines", true);
        MACHINE_SPEED = b.defineInRange("machineSpeed", 1.0, 0.1, 10.0);
        JEWELRY = b.define("jewelry", true);
        JEWELRY_EFFECTS = b.comment("Multiplier for jewellery bonuses (0 = cosmetic only).").defineInRange("jewelryEffects", 1.0, 0.0, 5.0);
        CUSTOM_TOOLS = b.define("customTools", true);
        COOP = b.comment("Another player holding the workpiece speeds up work and improves quality.").define("cooperativeCrafting", true);
        PHYSICAL_BUILDING = b.comment("Ladders, fences, doors, panes, bookshelves, beds and walls are assembled in place.").define("physicalBuilding", true);
        SNEAK_INSTANT_BUILD = b.comment("Sneak while placing to skip physical assembly.").define("sneakInstantBuild", true);
        FAST_BUILD = b.comment("Physical building speed multiplier.").defineInRange("fastBuild", 1.0, 0.25, 10.0);
        HAND_ANIMATIONS = b.comment("Client: render both hands during crafting actions.").define("handAnimations", true);
        MINIGAMES = b.comment("LMB with a tool on a station opens a skill mini-game (aim the axe, time the hammer, follow the saw).",
                "Better accuracy = stronger strokes and better quality. Holding RMB still works as before.").define("minigames", true);
        b.pop();
        b.push("heat");
        HOT_ITEMS_BURN = b.comment("Hot metal in your inventory burns you unless you hold smithing tongs.")
                .define("hotItemsBurn", true);
        ENV_COOLING = b.comment("Cooling depends on the surroundings: faster outdoors, in rain, in cold biomes and in water, slower near fire.")
                .define("environmentalCooling", true);
        COOLING_SPEED = b.comment("Global cooling speed multiplier.").defineInRange("coolingSpeed", 1.0, 0.1, 10.0);
        OVERHEATING = b.comment("Metal heated past its limit (e.g. iron > 1300°C, gold > 1080°C) burns and forges into lower quality.")
                .define("overheating", true);
        HEAT_PARTICLES = b.comment("Smoke, sparks and steam from hot items in the world and in hands.").define("heatParticles", true);
        b.pop();
        b.push("compatibility");
        EXTRA_RENDERING = b.comment("Client: belt/jewellery/carried crate on the player model, cargo on boats and minecarts, smoke from held hot metal.",
                "Turn off if a shader pack or a visual mod draws players or vehicles wrongly.").define("extraRendering", true);
        HEAT_GLOW = b.comment("Client: hot metal on stations glows with its temperature colour. Turn off if it looks wrong with shaders.").define("heatGlow", true);
        b.pop();
        b.push("packaging");
        PACKAGING = b.comment("Physical packaging: bags, sacks, boxes, crates, barrels, baskets, bundles and rolls.").define("packaging", true);
        HEAVY_CARRY = b.comment("Full crates, barrels and bundles are carried with both hands and slow you down.").define("heavyCarry", true);
        CARGO = b.comment("Packages can be loaded onto boats and minecarts (Sneak + RMB).").define("cargo", true);
        b.pop();
        SPEC = b.build();
    }

    private RCConfig() {}
}
