package com.realcraft.recipe;

import com.realcraft.registry.ModRecipes;
import com.realcraft.station.StationType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.lang.ref.WeakReference;
import java.util.*;

/** Per-station index of physical recipes, rebuilt automatically after every datapack reload. */
public final class RecipeIndex {
    private static WeakReference<RecipeManager> lastManager = new WeakReference<>(null);
    private static int lastSize = -1;
    private static final Map<StationType, List<RecipeHolder<WorkingRecipe>>> BY_STATION = new EnumMap<>(StationType.class);

    private RecipeIndex() {}

    public static synchronized List<RecipeHolder<WorkingRecipe>> forStation(RecipeManager rm, StationType type) {
        List<RecipeHolder<WorkingRecipe>> all = rm.getAllRecipesFor(ModRecipes.WORKING.get());
        if (lastManager.get() != rm || lastSize != all.size()) {
            BY_STATION.clear();
            List<RecipeHolder<WorkingRecipe>> sorted = new ArrayList<>(all);
            sorted.sort(Comparator.comparing(h -> h.id().toString()));
            for (RecipeHolder<WorkingRecipe> h : sorted) {
                BY_STATION.computeIfAbsent(h.value().station(), k -> new ArrayList<>()).add(h);
            }
            lastManager = new WeakReference<>(rm);
            lastSize = all.size();
        }
        return BY_STATION.getOrDefault(type, List.of());
    }

    /** First recipe of the station whose single ingredient accepts the stack. */
    public static RecipeHolder<WorkingRecipe> singleInput(RecipeManager rm, StationType type, ItemStack stack) {
        for (RecipeHolder<WorkingRecipe> h : forStation(rm, type)) {
            WorkingRecipe r = h.value();
            if (r.ingredients().size() == 1 && r.ingredients().get(0).ingredient().test(stack)) return h;
        }
        return null;
    }
}
