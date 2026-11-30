package com.realcraft.station;

import com.realcraft.registry.ModComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Temperature of items, stored as a data component in °C. */
public final class Heat {
    public static final int AMBIENT = 20;
    /** Above this an item glows and can't be handled without tongs. */
    public static final int HOT = 300;
    public static final int MAX = 1500;

    private Heat() {}

    public static int get(ItemStack s) {
        if (s.isEmpty()) return AMBIENT;
        Integer h = s.get(ModComponents.HEAT.get());
        return h == null ? AMBIENT : h;
    }

    public static boolean isHot(ItemStack s) { return get(s) >= HOT; }

    public static void set(ItemStack s, int value) {
        if (s.isEmpty()) return;
        value = Mth.clamp(value, AMBIENT, MAX);
        if (value <= AMBIENT) s.remove(ModComponents.HEAT.get());
        else s.set(ModComponents.HEAT.get(), value);
    }

    /** Moves the stack temperature toward target by at most rate. Returns true if changed. */
    public static boolean approach(ItemStack s, int target, int rate) {
        int h = get(s);
        if (h == target || (h <= AMBIENT && target <= AMBIENT)) {
            if (h <= AMBIENT && s.has(ModComponents.HEAT.get())) { s.remove(ModComponents.HEAT.get()); return true; }
            return false;
        }
        int n = h < target ? Math.min(target, h + rate) : Math.max(target, h - rate);
        set(s, n);
        return true;
    }

    /** Glow colour of hot metal, ARGB-ish packed RGB. Returns -1 if not glowing. */
    public static int glowColor(int heat) {
        if (heat < 400) return -1;
        float t = Mth.clamp((heat - 400) / 1000f, 0f, 1f);
        float r = 0.55f + 0.45f * Math.min(1f, t * 2f);
        float g = 0.05f + 0.85f * Mth.clamp((t - 0.25f) * 1.4f, 0f, 1f);
        float b = 0.02f + 0.7f * Mth.clamp((t - 0.7f) * 3f, 0f, 1f);
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    /** How strongly the glow colour replaces the texture (0..1). */
    public static float glowStrength(int heat) {
        if (heat < 400) return 0f;
        return Mth.clamp((heat - 400) / 500f, 0.25f, 0.85f);
    }
}
