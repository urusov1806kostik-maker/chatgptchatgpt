package com.realcraft.item;

import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;

public final class Tools {
    private Tools() {}

    /** Work multiplier a tool applies per stroke. */
    public static float efficiency(ItemStack stack) {
        if (stack.isEmpty()) return 1f;
        if (stack.getItem() instanceof RealToolItem t) return t.efficiency;
        if (stack.getItem() instanceof TieredItem t) return Mth.clamp(t.getTier().getSpeed() / 4f, 0.75f, 3f);
        return 1f;
    }

    public static boolean isContinuous(ItemStack stack) {
        return stack.getItem() instanceof RealToolItem t && t.kind.continuous;
    }
}
