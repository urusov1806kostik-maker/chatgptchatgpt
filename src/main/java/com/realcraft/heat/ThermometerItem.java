package com.realcraft.heat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Craftsman's thermometer: while held, the action bar shows the temperature of the station, smelter, crucible,
 * furnace or fire you look at (and the hottest workpiece on it); RMB writes a detailed reading with the surroundings.
 */
public class ThermometerItem extends Item {
    public ThermometerItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) com.realcraft.client.HeatClient.measureToChat();
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.realcraft.thermometer").withStyle(ChatFormatting.GRAY));
    }
}
