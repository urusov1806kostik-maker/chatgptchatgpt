package com.realcraft.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

/** Contents of a station as recipe input (only non-empty stacks). */
public record StationInput(List<ItemStack> stacks) implements RecipeInput {
    @Override public ItemStack getItem(int index) { return stacks.get(index); }
    @Override public int size() { return stacks.size(); }
}
