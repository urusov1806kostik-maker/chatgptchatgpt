package com.realcraft.casting;

import com.realcraft.RCConfig;
import com.realcraft.registry.ModRecipes;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

import java.util.Map;

/** Mixes molten metals into alloys (data-driven {@link AlloyRecipe}s) while they share a hot enough tank. */
public final class Alloying {
    private Alloying() {}

    /** Runs one alloying step; returns the alloy made or null. Inputs are consumed in exact recipe proportions. */
    public static String step(Level level, Map<String, Integer> tank, int temperature) {
        if (!RCConfig.ALLOYS.get() || tank.size() < 2) return null;
        for (RecipeHolder<AlloyRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipes.ALLOY.get())) {
            AlloyRecipe r = h.value();
            Metal out = Metal.get(r.result().metal());
            if (out == null || temperature < out.meltTemp()) continue;
            boolean ok = true;
            for (AlloyRecipe.Part p : r.inputs()) if (tank.getOrDefault(p.metal(), 0) < p.amount()) { ok = false; break; }
            if (!ok) continue;
            for (AlloyRecipe.Part p : r.inputs()) {
                int left = tank.get(p.metal()) - p.amount();
                if (left <= 0) tank.remove(p.metal()); else tank.put(p.metal(), left);
            }
            tank.merge(r.result().metal(), r.result().amount(), Integer::sum);
            return r.result().metal();
        }
        return null;
    }
}
