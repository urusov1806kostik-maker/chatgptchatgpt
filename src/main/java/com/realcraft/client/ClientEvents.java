package com.realcraft.client;

import com.realcraft.RealCraft;
import com.realcraft.registry.ModComponents;
import com.realcraft.station.Heat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = RealCraft.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        if (s.has(ModComponents.HEAT.get())) {
            int h = Heat.get(s);
            ChatFormatting c = h >= 900 ? ChatFormatting.YELLOW : h >= 600 ? ChatFormatting.GOLD : h >= Heat.HOT ? ChatFormatting.RED : ChatFormatting.DARK_RED;
            e.getToolTip().add(1, Component.translatable("tooltip.realcraft.heat", h).withStyle(c));
            if (h >= Heat.HOT) e.getToolTip().add(2, Component.translatable("tooltip.realcraft.hot_warning").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        }
        if (s.has(ModComponents.GROUND.get())) {
            e.getToolTip().add(1, Component.translatable("tooltip.realcraft.ground").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
