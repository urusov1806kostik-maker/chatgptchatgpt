package com.realcraft.station;

import com.realcraft.RCConfig;
import com.realcraft.recipe.RecipeIndex;
import com.realcraft.recipe.WorkingRecipe;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Collects everything a manual station can currently make, from all recipe sources. */
public final class PlanFinder {
    private PlanFinder() {}

    public static List<WorkPlan> find(StationBlockEntity be, Level level) {
        List<WorkPlan> out = new ArrayList<>();
        StationType type = be.type;
        if (type.kind != StationType.Kind.MANUAL && type.kind != StationType.Kind.GRID) return out;
        List<ItemStack> stacks = be.nonEmptyStacks();
        if (stacks.isEmpty()) return out;
        RecipeManager rm = level.getRecipeManager();

        // 1) data-driven physical recipes
        for (RecipeHolder<WorkingRecipe> h : RecipeIndex.forStation(rm, type)) {
            WorkingRecipe r = h.value();
            if (r.time() > 0) continue;
            int k = r.maxBatch(stacks);
            if (k <= 0) continue;
            int resultMax = Math.max(1, r.result().getMaxStackSize() / Math.max(1, r.result().getCount()));
            k = Math.min(k, Math.min(type.maxBatch, resultMax));
            final int batch = k;
            ItemStack result = r.result().copyWithCount(r.result().getCount() * batch);
            float work = r.work() * (1f + 0.25f * (batch - 1));
            out.add(new WorkPlan(h.id().toString(), result, r.tool().orElse(null), r.action(), work, r.heat(), "recipe",
                    b -> b.consumeIngredients(r.ingredients(), batch)));
        }

        // 2) the universal grid: every crafting-table recipe (vanilla + mods) is assemblable
        if (type.isGrid()) gridPlan(be, level, rm, out);

        // 3) stonemason: all stonecutter recipes, chiselled by hand
        if (type == StationType.STONEMASON_TABLE && stacks.size() == 1 && !Heat.isHot(stacks.get(0))) {
            ItemStack in = stacks.get(0);
            List<RecipeHolder<StonecutterRecipe>> list = new ArrayList<>(rm.getRecipesFor(RecipeType.STONECUTTING, new SingleRecipeInput(in), level));
            list.sort(Comparator.comparing(h -> BuiltInRegistries.ITEM.getKey(h.value().getResultItem(level.registryAccess()).getItem()).toString()));
            for (RecipeHolder<StonecutterRecipe> h : list) {
                ItemStack res = h.value().assemble(new SingleRecipeInput(in), level.registryAccess());
                if (res.isEmpty()) continue;
                int k = Math.min(in.getCount(), Math.min(type.maxBatch, Math.max(1, res.getMaxStackSize() / res.getCount())));
                final int batch = k;
                out.add(new WorkPlan(h.id().toString(), res.copyWithCount(res.getCount() * batch), Ingredient.of(ModTags.CHISELS),
                        WorkAction.CHISEL, 3f * (1f + 0.25f * (batch - 1)), 0, "stonecutting", b -> b.shrinkSlot(0, batch)));
            }
        }

        // 4) expansion: disassembly, repair, painting, custom tools, blueprint copies, engraving
        ExtraPlans.add(be, level, stacks, out);

        // 5) mortar: any brewing ingredient can be ground for alchemy
        if (type == StationType.MORTAR && out.isEmpty() && stacks.size() == 1) {
            ItemStack in = stacks.get(0);
            if (!in.has(ModComponents.GROUND.get()) && level.potionBrewing().isIngredient(in)) {
                int k = Math.min(in.getCount(), type.maxBatch);
                ItemStack res = in.copyWithCount(k);
                res.set(ModComponents.GROUND.get(), Unit.INSTANCE);
                out.add(new WorkPlan("realcraft:grinding", res, Ingredient.of(ModTags.PESTLES), WorkAction.GRIND,
                        3f * (1f + 0.15f * (k - 1)), 0, "grinding", b -> b.shrinkSlot(0, k)));
            }
        }
        return out;
    }

    private static void gridPlan(StationBlockEntity be, Level level, RecipeManager rm, List<WorkPlan> out) {
        if (be.type == StationType.ASSEMBLY_WORKBENCH && !RCConfig.GRID_FALLBACK.get()) return;
        List<ItemStack> cells = new ArrayList<>(9);
        int filled = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack s = be.getSlot(i);
            if (Heat.isHot(s)) return;
            cells.add(s.isEmpty() ? ItemStack.EMPTY : s.copyWithCount(1));
            if (!s.isEmpty()) filled++;
        }
        if (filled == 0) return;
        CraftingInput.Positioned pos = CraftingInput.ofPositioned(3, 3, cells);
        CraftingInput input = pos.input();
        Optional<RecipeHolder<CraftingRecipe>> opt = rm.getRecipeFor(RecipeType.CRAFTING, input, level);
        if (opt.isEmpty()) return;
        CraftingRecipe recipe = opt.get().value();
        if (recipe instanceof RepairItemRecipe && RCConfig.PHYSICAL_REPAIR.get()) return;
        boolean mechanism = be.type == StationType.MECHANISM_TABLE;
        if (mechanism && recipe.category() != CraftingBookCategory.REDSTONE) return;
        ItemStack result = recipe.assemble(input, level.registryAccess());
        if (result.isEmpty() || !result.isItemEnabled(level.enabledFeatures())) return;
        float work = (2f + filled * 0.5f) * (mechanism ? 1f : RCConfig.FALLBACK_WORK_MULTIPLIER.get().floatValue());
        Ingredient tool = mechanism ? net.neoforged.neoforge.common.crafting.CompoundIngredient.of(
                Ingredient.of(ModTags.PINCERS), Ingredient.of(ModTags.HAMMERS)) : Ingredient.of(ModTags.HAMMERS);
        final int left = pos.left(), top = pos.top(), w = input.width();
        out.add(new WorkPlan(opt.get().id().toString(), result, tool, mechanism ? WorkAction.ASSEMBLE : WorkAction.JOIN, work, 0, "grid", b -> {
            var rem = recipe.getRemainingItems(input);
            for (int i = 0; i < 9; i++) b.shrinkSlot(i, 1);
            for (int j = 0; j < rem.size(); j++) {
                if (rem.get(j).isEmpty()) continue;
                int x = j % w + left, y = j / w + top;
                b.putRemainder(y * 3 + x, rem.get(j));
            }
        }));
    }
}
