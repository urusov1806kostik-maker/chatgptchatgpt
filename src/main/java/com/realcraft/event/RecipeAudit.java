package com.realcraft.event;

import com.realcraft.recipe.WorkingRecipe;
import com.realcraft.registry.ModRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import java.util.*;

/**
 * Verifies that every crafting-table recipe stays obtainable without grid crafting:
 * either a specialised station recipe produces the item, or the Universal Assembly Workbench can assemble it.
 */
public final class RecipeAudit {
    private RecipeAudit() {}

    public record Result(int total, int specialised, int fallbackOnly, int special, List<String> unreachable, List<String> fallbackItems) {}

    public static Result run(Level level) {
        RecipeManager rm = level.getRecipeManager();
        Set<Item> physical = new HashSet<>();
        for (RecipeHolder<WorkingRecipe> h : rm.getAllRecipesFor(ModRecipes.WORKING.get())) physical.add(h.value().result().getItem());
        for (RecipeHolder<StonecutterRecipe> h : rm.getAllRecipesFor(RecipeType.STONECUTTING)) physical.add(h.value().getResultItem(level.registryAccess()).getItem());
        int total = 0, spec = 0, fb = 0, special = 0;
        List<String> unreachable = new ArrayList<>();
        Set<String> fallbackItems = new TreeSet<>();
        for (RecipeHolder<CraftingRecipe> h : rm.getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe r = h.value();
            total++;
            if (r.isSpecial() || !(r instanceof ShapedRecipe || r instanceof ShapelessRecipe)) { special++; continue; }
            ItemStack res = r.getResultItem(level.registryAccess());
            if (physical.contains(res.getItem())) spec++;
            else { fb++; fallbackItems.add(BuiltInRegistries.ITEM.getKey(res.getItem()).toString()); }
            if (!canGridAssemble(r, rm, level)) unreachable.add(h.id().toString());
        }
        return new Result(total, spec, fb, special, unreachable, new ArrayList<>(fallbackItems));
    }

    public static boolean canGridAssemble(CraftingRecipe r, RecipeManager rm, Level level) {
        List<ItemStack> cells = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        List<Ingredient> ings = r.getIngredients();
        if (r instanceof ShapedRecipe sr) {
            int w = sr.getWidth(), hgt = sr.getHeight();
            if (w > 3 || hgt > 3) return false;
            for (int y = 0; y < hgt; y++) for (int x = 0; x < w; x++) {
                Ingredient ing = ings.get(y * w + x);
                if (ing.isEmpty()) continue;
                ItemStack[] it = ing.getItems();
                if (it.length == 0) return true; // empty tag: not craftable in vanilla either
                cells.set(y * 3 + x, it[0].copyWithCount(1));
            }
        } else {
            if (ings.size() > 9) return false;
            for (int i = 0; i < ings.size(); i++) {
                ItemStack[] it = ings.get(i).getItems();
                if (it.length == 0) return true;
                cells.set(i, it[0].copyWithCount(1));
            }
        }
        return rm.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, cells), level).isPresent();
    }
}
