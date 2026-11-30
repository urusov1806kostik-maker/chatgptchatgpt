package com.realcraft.packaging;

import com.realcraft.registry.ModComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Coloured wrapping paper (16 dye colours, stored as a variant) for gift-wrapping closed packages. */
public class GiftPaperItem extends Item {
    public GiftPaperItem(Properties p) { super(p); }

    public static DyeColor color(ItemStack s) {
        return DyeColor.byName(s.getOrDefault(ModComponents.VARIANT.get(), "red"), DyeColor.RED);
    }

    @Override
    public Component getName(ItemStack s) {
        return Component.translatable("item.realcraft.gift_paper.colored", Component.translatable("color.minecraft." + color(s).getName()));
    }
}
