package com.realcraft.packaging;

import com.realcraft.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

/** A package as an item: carries its contents and label; heavy ones are held with both hands. */
public class PackageItem extends BlockItem {
    public final PackageType type;

    public PackageItem(PackageBlock block, Properties p) {
        super(block, p);
        this.type = block.type;
    }

    public static PackageInfo info(ItemStack s) { return s.getOrDefault(ModComponents.PACKAGE.get(), PackageInfo.EMPTY); }

    public static List<ItemStack> contents(ItemStack s) {
        List<ItemStack> l = new ArrayList<>();
        ItemContainerContents c = s.get(DataComponents.CONTAINER);
        if (c != null) c.nonEmptyItems().forEach(x -> l.add(x.copy()));
        return l;
    }

    @Override
    public Component getName(ItemStack s) {
        PackageInfo i = info(s);
        if (i.gift() >= 0) return Component.translatable("item.realcraft.package.gift", super.getName(s));
        if (!i.label().isEmpty()) return Component.translatable("item.realcraft.package.labelled", super.getName(s), i.label());
        return super.getName(s);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> t, TooltipFlag f) {
        PackageInfo i = info(s);
        List<ItemStack> in = PackageBlockEntity.summary(contents(s));
        t.add(Component.translatable(i.closed() ? "tooltip.realcraft.package.closed" : "tooltip.realcraft.package.open", type.slots).withStyle(ChatFormatting.GRAY));
        if (i.gift() >= 0) t.add(Component.translatable("tooltip.realcraft.package.gift_hidden").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        else {
            for (int k = 0; k < Math.min(5, in.size()); k++)
                t.add(Component.literal(" " + in.get(k).getCount() + "× ").append(in.get(k).getHoverName()).withStyle(ChatFormatting.WHITE));
            if (in.size() > 5) t.add(Component.translatable("tooltip.realcraft.package.more", in.size() - 5).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (!i.sender().isEmpty()) t.add(Component.translatable("tooltip.realcraft.package.from", i.sender()).withStyle(ChatFormatting.GOLD));
        if (!i.recipient().isEmpty()) t.add(Component.translatable("tooltip.realcraft.package.to", i.recipient()).withStyle(ChatFormatting.GOLD));
        if (!i.seal().isEmpty()) t.add(Component.translatable(i.sealBroken() ? "tooltip.realcraft.package.seal_broken" : "tooltip.realcraft.package.sealed", i.seal())
                .withStyle(i.sealBroken() ? ChatFormatting.RED : ChatFormatting.DARK_RED));
        if (type.heavy) t.add(Component.translatable("tooltip.realcraft.package.heavy").withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.translatable("tooltip.realcraft.package.hint." + (i.closed() ? "closed" : "open")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
