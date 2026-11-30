package com.realcraft.accessory;

import com.realcraft.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.List;

/** Leather pouch for small parts (9 slots, no tools or blocks). RMB to open, or wear it on the belt. */
public class PouchItem extends Item {
    public PouchItem(Properties p) { super(p); }

    public static boolean isSmallPart(ItemStack s) {
        return !s.isEmpty() && s.getMaxStackSize() > 1 && !(s.getItem() instanceof net.minecraft.world.item.BlockItem) && !(s.getItem() instanceof PouchItem);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (player.isSecondaryUseActive() && player instanceof ServerPlayer sp) {
            Accessories.equip(sp, s);
            return InteractionResultHolder.success(s);
        }
        if (player instanceof ServerPlayer sp) {
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new PouchMenu(id, inv, hand), s.getHoverName()), b -> b.writeEnum(hand));
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
        ItemContainerContents cc = s.getOrDefault(ModComponents.POUCH.get(), ItemContainerContents.EMPTY);
        long n = cc.nonEmptyStream().count();
        t.add(Component.translatable("tooltip.realcraft.pouch", n).withStyle(ChatFormatting.GRAY));
    }
}
