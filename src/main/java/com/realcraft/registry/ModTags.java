package com.realcraft.registry;

import com.realcraft.RealCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
    public static final TagKey<Item> HAMMERS = tag("tools/hammers");
    public static final TagKey<Item> SAWS = tag("tools/saws");
    public static final TagKey<Item> CHISELS = tag("tools/chisels");
    public static final TagKey<Item> KNIVES = tag("tools/knives");
    public static final TagKey<Item> PLANES = tag("tools/planes");
    public static final TagKey<Item> DRILLS = tag("tools/drills");
    public static final TagKey<Item> NEEDLES = tag("tools/needles");
    public static final TagKey<Item> PINCERS = tag("tools/pincers");
    public static final TagKey<Item> TONGS = tag("tools/tongs");
    public static final TagKey<Item> PESTLES = tag("tools/pestles");
    public static final TagKey<Item> ROLLING_PINS = tag("tools/rolling_pins");
    public static final TagKey<Item> PAINT_BRUSHES = tag("tools/paint_brushes");
    public static final TagKey<Item> AXES = TagKey.create(Registries.ITEM, net.minecraft.resources.ResourceLocation.withDefaultNamespace("axes"));
    /** Items that may start a ground work spot with Sneak + RMB. */
    public static final TagKey<Item> GROUND_WORKABLE = tag("ground_workable");
    /** Items the forge accepts for heating. */
    public static final TagKey<Item> HEATABLE = tag("heatable");
    /** Parts that keep a workmanship quality (tool heads, blades, plates). */
    public static final TagKey<Item> QUALITY_PARTS = tag("quality_parts");
    public static final TagKey<Item> TOOL_HEADS = tag("tool_heads");
    public static final TagKey<Item> ENGRAVERS = tag("tools/engravers");

    private static TagKey<Item> tag(String p) { return TagKey.create(Registries.ITEM, RealCraft.id(p)); }

    private ModTags() {}
}
