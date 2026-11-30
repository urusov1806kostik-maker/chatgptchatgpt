package com.realcraft.compat.jei;

import com.realcraft.RealCraft;
import com.realcraft.recipe.WorkingRecipe;
import com.realcraft.registry.ModItems;
import com.realcraft.registry.ModRecipes;
import com.realcraft.station.StationType;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** JEI integration: one category per work station, plus catalysts for the vanilla categories the stations take over. */
@JeiPlugin
public class RealCraftJeiPlugin implements IModPlugin {
    static final Map<StationType, RecipeType<WorkingRecipe>> TYPES = new EnumMap<>(StationType.class);

    static {
        for (StationType t : StationType.values()) TYPES.put(t, RecipeType.create(RealCraft.MODID, t.id(), WorkingRecipe.class));
    }

    @Override
    public ResourceLocation getPluginUid() { return RealCraft.id("jei"); }

    static ItemStack icon(StationType t) {
        return t == StationType.GROUND_SPOT ? new ItemStack(Items.FLINT) : new ItemStack(ModItems.STATIONS.get(t).get());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        for (StationType t : StationType.values())
            reg.addRecipeCategories(new StationCategory(t, TYPES.get(t), reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Map<StationType, List<WorkingRecipe>> by = new EnumMap<>(StationType.class);
        for (RecipeHolder<WorkingRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipes.WORKING.get()))
            by.computeIfAbsent(h.value().station(), k -> new ArrayList<>()).add(h.value());
        by.forEach((t, l) -> reg.addRecipes(TYPES.get(t), l));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        for (StationType t : StationType.values()) reg.addRecipeCatalyst(icon(t), TYPES.get(t));
        reg.addRecipeCatalyst(new ItemStack(ModItems.STATIONS.get(StationType.ASSEMBLY_WORKBENCH).get()), RecipeTypes.CRAFTING);
        reg.addRecipeCatalyst(new ItemStack(ModItems.STATIONS.get(StationType.MECHANISM_TABLE).get()), RecipeTypes.CRAFTING);
        reg.addRecipeCatalyst(new ItemStack(ModItems.STATIONS.get(StationType.STONEMASON_TABLE).get()), RecipeTypes.STONECUTTING);
        reg.addRecipeCatalyst(new ItemStack(ModItems.STATIONS.get(StationType.KITCHEN_STOVE).get()), RecipeTypes.SMOKING, RecipeTypes.CAMPFIRE_COOKING);
        reg.addRecipeCatalyst(new ItemStack(ModItems.STATIONS.get(StationType.ALCHEMY_TABLE).get()), RecipeTypes.BREWING);
    }
}
