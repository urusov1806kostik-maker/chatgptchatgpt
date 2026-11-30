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
    public static void tooltipImage(net.neoforged.neoforge.client.event.RenderTooltipEvent.GatherComponents e) {
        var en = e.getItemStack().get(ModComponents.ENGRAVING.get());
        if (en != null) e.getTooltipElements().add(com.mojang.datafixers.util.Either.right(new EngravingTooltip(en)));
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        if (s.has(ModComponents.HEAT.get())) {
            int h = Heat.get(s);
            ChatFormatting c = h >= 900 ? ChatFormatting.YELLOW : h >= 600 ? ChatFormatting.GOLD : h >= Heat.HOT ? ChatFormatting.RED : ChatFormatting.DARK_RED;
            e.getToolTip().add(1, Component.translatable("tooltip.realcraft.heat", h).withStyle(c));
            if (h >= Heat.HOT) e.getToolTip().add(2, Component.translatable("tooltip.realcraft.hot_warning").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        }
        var q = com.realcraft.quality.Quality.of(s);
        if (s.has(ModComponents.QUALITY.get())) {
            if (!e.getToolTip().isEmpty()) e.getToolTip().set(0, e.getToolTip().get(0).copy().withStyle(q.color));
            e.getToolTip().add(1, Component.translatable("tooltip.realcraft.quality", Component.translatable(q.key())).withStyle(q.color));
        }
        var sh = s.get(ModComponents.SHARPNESS.get());
        if (sh != null && sh.charges() > 0) e.getToolTip().add(Math.min(2, e.getToolTip().size()), Component.translatable("tooltip.realcraft.sharp", sh.charges()).withStyle(ChatFormatting.AQUA));
        if (s.has(ModComponents.WET.get())) e.getToolTip().add(1, Component.translatable("tooltip.realcraft.wet").withStyle(ChatFormatting.BLUE));
        if (s.has(ModComponents.DRIED.get())) e.getToolTip().add(1, Component.translatable("tooltip.realcraft.dried").withStyle(ChatFormatting.YELLOW));
        if (s.has(ModComponents.GROUND.get())) {
            e.getToolTip().add(1, Component.translatable("tooltip.realcraft.ground").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
