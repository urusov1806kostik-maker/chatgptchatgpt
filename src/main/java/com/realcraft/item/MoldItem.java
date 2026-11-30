package com.realcraft.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Fired clay casting mold. It is returned after every casting. */
public class MoldItem extends Item {
    public MoldItem(Properties p) { super(p); }
    @Override public boolean hasCraftingRemainingItem(ItemStack stack) { return true; }
    @Override public ItemStack getCraftingRemainingItem(ItemStack stack) { return stack.copyWithCount(1); }
}
