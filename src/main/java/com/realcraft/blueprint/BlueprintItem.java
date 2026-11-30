package com.realcraft.blueprint;

import com.realcraft.data.Blueprint;
import com.realcraft.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Written blueprint. Lay it on its station to see ghost outlines of the parts and their order.
 * RMB in the air to title and sign it; copy it on a carpenter's table with blank blueprints.
 */
public class BlueprintItem extends Item {
    public BlueprintItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        Blueprint bp = s.get(ModComponents.BLUEPRINT.get());
        if (bp == null) return InteractionResultHolder.pass(s);
        if (level.isClientSide && bp.author().isEmpty()) com.realcraft.client.ClientAccess.openBlueprintSign(hand);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack s) {
        Blueprint bp = s.get(ModComponents.BLUEPRINT.get());
        if (bp != null && !bp.title().isEmpty()) return Component.literal(bp.title()).withStyle(ChatFormatting.AQUA);
        return super.getName(s);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag f) {
        Blueprint bp = s.get(ModComponents.BLUEPRINT.get());
        if (bp == null) return;
        tip.add(Component.translatable("tooltip.realcraft.blueprint.station", Component.translatable("block.realcraft." + bp.station())).withStyle(ChatFormatting.GRAY));
        ResourceLocation id = ResourceLocation.tryParse(bp.recipe());
        if (id != null) tip.add(Component.literal(id.getPath()).withStyle(ChatFormatting.DARK_GRAY));
        if (!bp.author().isEmpty()) tip.add(Component.translatable("tooltip.realcraft.blueprint.author", bp.author()).withStyle(ChatFormatting.GOLD));
        else tip.add(Component.translatable("tooltip.realcraft.blueprint.unsigned").withStyle(ChatFormatting.DARK_GRAY));
    }
}
