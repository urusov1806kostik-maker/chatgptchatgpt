package com.realcraft.quality;

import com.realcraft.RCConfig;
import com.realcraft.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Workmanship quality of crafted tools, armour and parts. Normal quality is not stored (keeps parts stackable). */
public enum Quality {
    LOW(0.8f, 0.9f, -0.5f, ChatFormatting.GRAY),
    NORMAL(1f, 1f, 0f, ChatFormatting.WHITE),
    GOOD(1.25f, 1.1f, 0.5f, ChatFormatting.GREEN),
    MASTERWORK(1.6f, 1.25f, 1.0f, ChatFormatting.GOLD);

    public final float durability, speed, damage;
    public final ChatFormatting color;

    Quality(float durability, float speed, float damage, ChatFormatting color) {
        this.durability = durability;
        this.speed = speed;
        this.damage = damage;
        this.color = color;
    }

    public String key() { return "quality.realcraft." + name().toLowerCase(); }

    public static Quality of(ItemStack s) {
        if (s.isEmpty() || !RCConfig.QUALITY.get()) return NORMAL;
        Integer q = s.get(ModComponents.QUALITY.get());
        return q == null ? NORMAL : values()[Math.max(0, Math.min(3, q))];
    }

    /** Writes the quality onto a freshly crafted stack (and scales its durability). */
    public static void apply(ItemStack s, Quality q) {
        if (s.isEmpty() || !RCConfig.QUALITY.get()) return;
        if (q == NORMAL) s.remove(ModComponents.QUALITY.get());
        else s.set(ModComponents.QUALITY.get(), q.ordinal());
        if (s.isDamageableItem()) {
            int base = s.getItem().getDefaultInstance().getMaxDamage();
            if (s.has(ModComponents.TOOL_PARTS.get())) base = s.getMaxDamage();
            s.set(DataComponents.MAX_DAMAGE, Math.max(1, Math.round(base * q.durability)));
        }
    }

    /** Factors collected while an item is being made. */
    public static final class Context {
        public float toolEfficiency = 1f;
        public boolean hand;
        public int minHeat, heat;
        public int strokes, goodStrokes;
        public float condition = 1f;
        public int tier;
        public boolean clamped, helper;
        public float partsQuality = -1f;
        public int bonuses;
        /** A workpiece was burnt in the forge (heated past its limit). */
        public boolean overheated;

        public Quality compute() {
            float score = 1f;
            if (!hand) {
                if (toolEfficiency >= 2f) score += 0.5f;
                else if (toolEfficiency >= 1.4f) score += 0.25f;
                else if (toolEfficiency < 0.95f) score -= 0.35f;
            }
            if (minHeat > 0) {
                if (heat >= minHeat + 150) score += 0.25f;
                else if (heat < minHeat + 40) score -= 0.4f;
            }
            if (strokes >= 3) score += 0.5f * goodStrokes / strokes - 0.2f;
            if (condition < 0.25f) score -= 0.5f;
            score += tier * 0.25f;
            if (clamped) score += 0.25f;
            if (helper) score += 0.5f;
            if (partsQuality >= 0) score += (partsQuality - 1f) * 0.5f;
            score += bonuses * 0.25f;
            if (overheated) score -= 1.1f;   // about one quality grade
            score -= (RCConfig.QUALITY_DIFFICULTY.get().floatValue() - 1f) * 0.5f;
            if (score < 0.5f) return LOW;
            if (score < 1.6f) return NORMAL;
            if (score < 2.3f) return GOOD;
            return MASTERWORK;
        }
    }
}
