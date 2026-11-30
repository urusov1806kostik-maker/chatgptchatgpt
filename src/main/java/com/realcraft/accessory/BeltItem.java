package com.realcraft.accessory;

import com.realcraft.RCConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Worn items (belt, jewellery): RMB to put on. */
public class BeltItem extends Item {
    public BeltItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!RCConfig.BELT.get()) return InteractionResultHolder.pass(s);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (Accessories.equip(sp, s)) player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1f, 1f);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.realcraft.belt").withStyle(ChatFormatting.GRAY));
    }
}
