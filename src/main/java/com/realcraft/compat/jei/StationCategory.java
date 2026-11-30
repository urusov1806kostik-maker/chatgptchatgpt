package com.realcraft.compat.jei;

import com.realcraft.recipe.WorkingRecipe;
import com.realcraft.station.StationType;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.Arrays;
import java.util.List;

public class StationCategory implements IRecipeCategory<WorkingRecipe> {
    private final StationType station;
    private final RecipeType<WorkingRecipe> type;
    private final IDrawable icon;
    private final IDrawable arrow;
    private final IDrawable slot;

    public StationCategory(StationType station, RecipeType<WorkingRecipe> type, IGuiHelper gui) {
        this.station = station;
        this.type = type;
        this.icon = gui.createDrawableItemStack(RealCraftJeiPlugin.icon(station));
        this.arrow = gui.getRecipeArrow();
        this.slot = gui.getSlotDrawable();
    }

    @Override public RecipeType<WorkingRecipe> getRecipeType() { return type; }
    @Override public Component getTitle() {
        return station == StationType.GROUND_SPOT ? Component.translatable("block.realcraft.ground_spot") : Component.translatable("block.realcraft." + station.id());
    }
    @Override public int getWidth() { return 150; }
    @Override public int getHeight() { return 64; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, WorkingRecipe r, IFocusGroup focuses) {
        int i = 0;
        for (SizedIngredient s : r.ingredients()) {
            List<ItemStack> items = Arrays.stream(s.ingredient().getItems()).map(it -> it.copyWithCount(s.count())).toList();
            b.addSlot(RecipeIngredientRole.INPUT, 1 + (i % 3) * 18, 1 + (i / 3) * 18).addItemStacks(items).setBackground(slot, -1, -1);
            i++;
        }
        r.tool().ifPresent(t -> b.addSlot(RecipeIngredientRole.CATALYST, 66, 1).addIngredients(t).setBackground(slot, -1, -1));
        b.addSlot(RecipeIngredientRole.OUTPUT, 120, 19).addItemStack(r.result()).setBackground(slot, -1, -1);
        b.addSlot(RecipeIngredientRole.CATALYST, 66, 40).addItemStack(RealCraftJeiPlugin.icon(station));
        b.setShapeless();
    }

    @Override
    public void draw(WorkingRecipe r, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
        arrow.draw(g, 88, 19);
        var font = Minecraft.getInstance().font;
        String info = r.time() > 0 ? (r.time() / 20) + "s" : "×" + (int) Math.ceil(r.work());
        g.drawString(font, info, 90, 40, 0xFF606060, false);
        if (r.heat() > 0) g.drawString(font, r.heat() + "°C", 90, 50, 0xFFB03010, false);
        if (r.tool().isEmpty() && r.time() <= 0) g.drawString(font, Component.translatable("message.realcraft.bare_hands"), 60, 5, 0xFF606060, false);
    }
}
