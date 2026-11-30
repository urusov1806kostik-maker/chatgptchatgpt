package com.realcraft.station;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * One concrete thing a station can make right now from its contents.
 * @param tool required tool, {@code null} = bare hands
 * @param work total work units (tool strokes × efficiency) to finish
 * @param source short tag of where the plan comes from ("recipe", "grid", "stonecutting", "grinding")
 */
public record WorkPlan(String key, ItemStack result, @Nullable Ingredient tool, WorkAction action, float work,
                       int minHeat, String source, Consumer<StationBlockEntity> consume, java.util.List<ItemStack> extras, boolean keepQuality) {

    public WorkPlan(String key, ItemStack result, @Nullable Ingredient tool, WorkAction action, float work, int minHeat, String source,
                    Consumer<StationBlockEntity> consume) {
        this(key, result, tool, action, work, minHeat, source, consume, java.util.List.of(), false);
    }

    public boolean toolMatches(ItemStack held) {
        if (tool == null) return held.isEmpty();
        return !held.isEmpty() && tool.test(held);
    }
}
