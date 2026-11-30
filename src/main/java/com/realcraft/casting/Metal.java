package com.realcraft.casting;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Molten materials known to the smelter. Amounts are in millibuckets: 1 ingot = 100 mB.
 * Other mods can add metals with {@link #register} during mod construction.
 */
public record Metal(String id, int liquidColor, int solidColor, int meltTemp) {
    public static final int INGOT = 100;
    public static final int NUGGET = 11;
    public static final int BLOCK = 900;
    private static final Map<String, Metal> ALL = new LinkedHashMap<>();

    public static final Metal IRON = register(new Metal("iron", 0xFF7A26, 0xD8D8D8, 900));
    public static final Metal GOLD = register(new Metal("gold", 0xFFC93C, 0xF5CC27, 700));
    public static final Metal COPPER = register(new Metal("copper", 0xFF8C4A, 0xE77C56, 800));
    public static final Metal NETHERITE = register(new Metal("netherite", 0xB04A6A, 0x4A3A3F, 1100));
    public static final Metal GLASS = register(new Metal("glass", 0xFFD98A, 0xDDEEF2, 700));

    public static synchronized Metal register(Metal m) {
        ALL.put(m.id, m);
        return m;
    }

    public static Metal get(String id) { return ALL.get(id); }

    public static Iterable<Metal> all() { return ALL.values(); }

    public String translationKey() { return "metal.realcraft." + id; }
}
