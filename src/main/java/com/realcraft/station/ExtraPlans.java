package com.realcraft.station;

import com.realcraft.RCConfig;
import com.realcraft.data.Sharpness;
import com.realcraft.data.ToolParts;
import com.realcraft.item.PaintPotItem;
import com.realcraft.paint.PaintResults;
import com.realcraft.repair.DisassemblyRecipe;
import com.realcraft.repair.RepairRecipe;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import com.realcraft.registry.ModRecipes;
import com.realcraft.registry.ModTags;
import com.realcraft.tools.CustomTools;
import com.realcraft.tools.ToolMaterial;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.ArrayList;
import java.util.List;

/** Plans of the Advanced Crafting Expansion: disassembly, repair, painting, custom tools, blueprint copies, engraving. */
final class ExtraPlans {
    private ExtraPlans() {}

    static int slotOf(StationBlockEntity be, ItemStack s) {
        for (int i = 0; i < be.type.slots; i++) if (be.getSlot(i) == s) return i;
        return -1;
    }

    static void add(StationBlockEntity be, Level level, List<ItemStack> stacks, List<WorkPlan> out) {
        RecipeManager rm = level.getRecipeManager();
        StationType type = be.type;
        if (RCConfig.DISASSEMBLY.get() && stacks.size() == 1 && stacks.get(0).getCount() == 1) disassembly(be, rm, stacks.get(0), out);
        if (RCConfig.PHYSICAL_REPAIR.get()) repair(be, rm, stacks, out);
        if (type == StationType.PAINTER_TABLE && RCConfig.PAINTING.get()) painting(be, stacks, out);
        if (type == StationType.CARPENTER_TABLE && RCConfig.CUSTOM_TOOLS.get()) customTool(be, stacks, out);
        if (type == StationType.CARPENTER_TABLE && RCConfig.BLUEPRINTS.get()) blueprintCopy(be, stacks, out);
        if (type == StationType.JEWELER_TABLE && be.getPendingEngraving() != null && stacks.size() == 1) engrave(be, stacks.get(0), out);
    }

    // ---------------------------------------------------------------- disassembly

    static void disassembly(StationBlockEntity be, RecipeManager rm, ItemStack in, List<WorkPlan> out) {
        for (RecipeHolder<DisassemblyRecipe> h : rm.getAllRecipesFor(ModRecipes.DISASSEMBLY.get())) {
            DisassemblyRecipe r = h.value();
            if (r.station() != be.type || !r.input().test(in) || Heat.isHot(in)) continue;
            float cond = in.isDamageableItem() && in.getMaxDamage() > 0 ? 1f - in.getDamageValue() / (float) in.getMaxDamage() : 1f;
            float factor = cond >= 0.75f ? 1f : cond;
            List<ItemStack> parts = new ArrayList<>();
            for (ItemStack res : r.results()) {
                int n = (int) Math.floor(res.getCount() * factor);
                if (n <= 0) continue;
                ItemStack p = res.copyWithCount(n);
                if (in.has(ModComponents.QUALITY.get()) && com.realcraft.quality.QualityRules.qualifies(p)) p.set(ModComponents.QUALITY.get(), in.get(ModComponents.QUALITY.get()));
                parts.add(p);
            }
            if (parts.isEmpty()) continue;
            ItemStack main = parts.remove(0);
            int slot = slotOf(be, in);
            out.add(new WorkPlan("disassembly:" + h.id(), main, r.tool().orElse(null), r.action(), r.work(), 0, "disassembly",
                    b -> b.shrinkSlot(slot, 1), parts, true));
        }
    }

    // ---------------------------------------------------------------- repair

    static void repair(StationBlockEntity be, RecipeManager rm, List<ItemStack> stacks, List<WorkPlan> out) {
        for (RecipeHolder<RepairRecipe> h : rm.getAllRecipesFor(ModRecipes.REPAIR.get())) {
            RepairRecipe r = h.value();
            if (r.station() != be.type) continue;
            ItemStack target = null;
            List<ItemStack> mats = new ArrayList<>();
            for (ItemStack s : stacks) {
                if (target == null && r.target().test(s) && s.isDamaged() && s.getCount() == 1) target = s;
                else mats.add(s);
            }
            if (target == null || Heat.isHot(target)) continue;
            if (!matsMatch(r.materials(), mats)) continue;
            ItemStack res = target.copy();
            int fix = Math.max(1, Math.round(target.getMaxDamage() * r.repair()));
            res.setDamageValue(Math.max(0, target.getDamageValue() - fix));
            Sharpness sh = res.get(ModComponents.SHARPNESS.get());
            if (sh != null) res.set(ModComponents.SHARPNESS.get(), new Sharpness(sh.charges(), 0));
            if (r.replaceHandle() && res.has(ModComponents.TOOL_PARTS.get())) {
                for (ItemStack m : mats) if (m.is(ModItems.TOOL_HANDLE.get())) {
                    var dc = m.get(DataComponents.DYED_COLOR);
                    res.set(ModComponents.TOOL_PARTS.get(), res.get(ModComponents.TOOL_PARTS.get())
                            .withHandle(m.getOrDefault(ModComponents.VARIANT.get(), "oak"), dc == null ? -1 : dc.rgb()));
                }
            }
            final ItemStack tgt = target;
            out.add(new WorkPlan("repair:" + h.id(), res, r.tool().orElse(null), r.action(), r.work(), 0, "repair", b -> {
                b.shrinkSlot(slotOf(b, tgt), 1);
                for (SizedIngredient si : r.materials()) {
                    int need = si.count();
                    for (int i = 0; i < b.type.slots && need > 0; i++) {
                        ItemStack s = b.getSlot(i);
                        if (s.isEmpty() || !si.ingredient().test(s)) continue;
                        int n = Math.min(need, s.getCount());
                        b.shrinkSlot(i, n);
                        need -= n;
                    }
                }
            }, List.of(), true));
        }
    }

    static boolean matsMatch(List<SizedIngredient> need, List<ItemStack> have) {
        for (ItemStack s : have) {
            boolean used = false;
            for (SizedIngredient si : need) if (si.ingredient().test(s)) used = true;
            if (!used) return false;
        }
        for (SizedIngredient si : need) {
            int c = 0;
            for (ItemStack s : have) if (si.ingredient().test(s)) c += s.getCount();
            if (c < si.count()) return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- painting

    static void painting(StationBlockEntity be, List<ItemStack> stacks, List<WorkPlan> out) {
        if (stacks.size() != 2) return;
        ItemStack pot = stacks.get(0).getItem() instanceof PaintPotItem ? stacks.get(0) : stacks.get(1);
        ItemStack item = pot == stacks.get(0) ? stacks.get(1) : stacks.get(0);
        if (!(pot.getItem() instanceof PaintPotItem) || item.getItem() instanceof PaintPotItem) return;
        ItemStack one = PaintResults.paint(item, PaintPotItem.color(pot));
        if (one.isEmpty()) return;
        int batch = Math.min(item.getCount(), 8);
        ItemStack res = one.copyWithCount(Math.min(one.getMaxStackSize(), batch));
        int potSlot = slotOf(be, pot), itemSlot = slotOf(be, item);
        out.add(new WorkPlan("paint:" + PaintPotItem.color(pot).getName(), res, Ingredient.of(ModTags.PAINT_BRUSHES), WorkAction.PAINT,
                3f + batch * 0.5f, 0, "paint", b -> {
            b.shrinkSlot(itemSlot, res.getCount());
            b.replaceSlot(potSlot, PaintPotItem.use(b.getSlot(potSlot)));
        }, List.of(), true));
    }

    // ---------------------------------------------------------------- custom tools

    static String binding(ItemStack s) {
        if (s.is(ModItems.CORDAGE.get())) return "cordage";
        if (s.is(ModItems.LEATHER_STRIP.get())) return "leather";
        if (s.is(Items.STRING)) return "string";
        if (s.is(ModItems.GOLD_WIRE.get())) return "gold";
        return null;
    }

    static String fitting(ItemStack s) {
        if (s.is(Items.IRON_NUGGET)) return "iron";
        if (s.is(Items.GOLD_NUGGET)) return "gold";
        if (s.is(ModItems.byName("brass_ingot"))) return "brass";
        if (s.is(Items.COPPER_INGOT)) return "copper";
        return null;
    }

    static String inlay(ItemStack s) {
        if (s.is(ModItems.CUT_DIAMOND.get())) return "diamond";
        if (s.is(ModItems.CUT_EMERALD.get())) return "emerald";
        if (s.is(Items.AMETHYST_SHARD)) return "amethyst";
        if (s.is(Items.LAPIS_LAZULI)) return "lapis";
        if (s.is(Items.QUARTZ)) return "quartz";
        return null;
    }

    static void customTool(StationBlockEntity be, List<ItemStack> stacks, List<WorkPlan> out) {
        ItemStack head = null, handle = null;
        String bind = "", fit = "", gem = "";
        for (ItemStack s : stacks) {
            if (s.is(ModTags.TOOL_HEADS) && head == null) head = s;
            else if (s.is(ModItems.TOOL_HANDLE.get()) && handle == null) handle = s;
            else if (binding(s) != null && bind.isEmpty()) bind = binding(s);
            else if (fitting(s) != null && fit.isEmpty()) fit = fitting(s);
            else if (inlay(s) != null && gem.isEmpty()) gem = inlay(s);
            else return;
        }
        if (head == null || handle == null || Heat.isHot(head)) return;
        String path = BuiltInRegistries.ITEM.getKey(head.getItem()).getPath();
        String mat = null, part = null;
        for (String p : new String[]{"pickaxe_head", "axe_head", "shovel_head", "hoe_head", "sword_blade"}) {
            if (path.endsWith("_" + p)) { part = p; mat = path.substring(0, path.length() - p.length() - 1); }
        }
        if (mat == null || !ToolMaterial.exists(mat)) return;
        Item tool = switch (part) {
            case "pickaxe_head" -> ModItems.CUSTOM_PICKAXE.get();
            case "axe_head" -> ModItems.CUSTOM_AXE.get();
            case "shovel_head" -> ModItems.CUSTOM_SHOVEL.get();
            case "hoe_head" -> ModItems.CUSTOM_HOE.get();
            default -> ModItems.CUSTOM_SWORD.get();
        };
        var dc = handle.get(DataComponents.DYED_COLOR);
        String wood = handle.getOrDefault(ModComponents.VARIANT.get(), "oak");
        for (int shape = 0; shape < 3; shape++) {
            ItemStack r = new ItemStack(tool);
            r.set(ModComponents.TOOL_PARTS.get(), new ToolParts(mat, shape, wood, dc == null ? -1 : dc.rgb(), bind, fit, gem));
            CustomTools.finish(r, com.realcraft.tools.CustomToolItems.typeOf(tool));
            List<Integer> used = new ArrayList<>();
            for (ItemStack s : stacks) used.add(slotOf(be, s));
            out.add(new WorkPlan("custom_tool:" + path + ":" + shape, r, Ingredient.of(ModTags.HAMMERS), WorkAction.JOIN, 5f, 0, "custom_tool",
                    b -> { for (int i : used) b.shrinkSlot(i, 1); }));
        }
    }

    // ---------------------------------------------------------------- blueprints & engraving

    static void blueprintCopy(StationBlockEntity be, List<ItemStack> stacks, List<WorkPlan> out) {
        if (stacks.size() != 2) return;
        ItemStack written = null, blank = null;
        for (ItemStack s : stacks) {
            if (s.is(ModItems.BLUEPRINT.get())) written = s;
            else if (s.is(ModItems.BLANK_BLUEPRINT.get())) blank = s;
        }
        if (written == null || blank == null) return;
        int n = Math.min(8, blank.getCount());
        ItemStack copy = written.copyWithCount(n);
        int slot = slotOf(be, blank);
        out.add(new WorkPlan("copy_blueprint", copy, null, WorkAction.PRESS, 2f + n * 0.5f, 0, "copy", b -> b.shrinkSlot(slot, n), List.of(), true));
    }

    static void engrave(StationBlockEntity be, ItemStack in, List<WorkPlan> out) {
        ItemStack r = in.copyWithCount(1);
        r.set(ModComponents.ENGRAVING.get(), be.getPendingEngraving());
        int slot = slotOf(be, in);
        out.add(new WorkPlan("engrave", r, Ingredient.of(ModTags.ENGRAVERS), WorkAction.CARVE, 6f, 0, "engrave", b -> b.shrinkSlot(slot, 1), List.of(), true));
    }
}
