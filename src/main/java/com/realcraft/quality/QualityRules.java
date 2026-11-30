package com.realcraft.quality;

import com.realcraft.RCConfig;
import com.realcraft.registry.ModItems;
import com.realcraft.registry.ModTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** Which crafted items carry a quality: damageable gear, armour, tool parts and jewellery. */
public final class QualityRules {
    private QualityRules() {}

    public static boolean qualifies(ItemStack s) {
        if (s.isEmpty() || !RCConfig.QUALITY.get()) return false;
        if (s.isDamageableItem() || s.getItem() instanceof ArmorItem) return true;
        if (s.is(ModTags.QUALITY_PARTS)) return true;
        return s.getItem() instanceof com.realcraft.jewelry.JewelryItem || s.is(ModItems.TOOL_HANDLE.get());
    }
}
