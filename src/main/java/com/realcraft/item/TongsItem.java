package com.realcraft.item;

import com.realcraft.registry.ModComponents;
import com.realcraft.station.Heat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

/** Smithing tongs: carry hot workpieces between forge, anvil, tub and casting table. */
public class TongsItem extends Item {
    public TongsItem(Properties p) { super(p); }

    public static ItemStack getHeld(ItemStack tongs) {
        ItemContainerContents c = tongs.get(ModComponents.HELD.get());
        if (c == null) return ItemStack.EMPTY;
        return c.copyOne();
    }

    public static void setHeld(ItemStack tongs, ItemStack held) {
        if (held.isEmpty()) tongs.remove(ModComponents.HELD.get());
        else tongs.set(ModComponents.HELD.get(), ItemContainerContents.fromItems(List.of(held.copy())));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        // the held workpiece cools down every few ticks; don't bob the tongs each time
        return slotChanged || oldStack.getItem() != newStack.getItem() || getHeld(oldStack).getItem() != getHeld(newStack).getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        ItemStack held = getHeld(stack);
        if (held.isEmpty()) {
            tip.add(Component.translatable("tooltip.realcraft.tongs.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tip.add(Component.translatable("tooltip.realcraft.tongs.holding", held.getCount(), held.getHoverName()).withStyle(ChatFormatting.GOLD));
            tip.add(Component.translatable("tooltip.realcraft.heat", Heat.get(held)).withStyle(ChatFormatting.RED));
        }
    }
}
