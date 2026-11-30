package com.realcraft.item;

import com.realcraft.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A bowl of paint in one of the 16 vanilla dye colours. Each brush job uses one charge. */
public class PaintPotItem extends Item {
    public static final int CHARGES = 16;

    public PaintPotItem(Properties p) { super(p); }

    public static DyeColor color(ItemStack s) {
        return DyeColor.byName(s.getOrDefault(ModComponents.VARIANT.get(), "white"), DyeColor.WHITE);
    }

    public static int charges(ItemStack s) { return s.getOrDefault(ModComponents.CHARGES.get(), CHARGES); }

    /** Uses one charge; returns the empty bowl when used up. */
    public static ItemStack use(ItemStack s) {
        int c = charges(s) - 1;
        if (c <= 0) return new ItemStack(Items.BOWL);
        ItemStack r = s.copy();
        r.set(ModComponents.CHARGES.get(), c);
        return r;
    }

    @Override public boolean hasCraftingRemainingItem(ItemStack s) { return true; }
    @Override public ItemStack getCraftingRemainingItem(ItemStack s) { return use(s); }

    @Override
    public Component getName(ItemStack s) {
        return Component.translatable("item.realcraft.paint_pot.colored", Component.translatable("color.minecraft." + color(s).getName()));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag f) {
        tip.add(Component.translatable("tooltip.realcraft.charges", charges(s), CHARGES).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.realcraft.paint_pot").withStyle(ChatFormatting.DARK_GRAY));
    }
}
