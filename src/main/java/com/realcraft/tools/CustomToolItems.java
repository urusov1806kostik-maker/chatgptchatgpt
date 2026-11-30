package com.realcraft.tools;

import com.realcraft.data.ToolParts;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The five custom tool items. They behave like their vanilla kind (stripping, path making, tilling) with part-based stats. */
public final class CustomToolItems {
    private CustomToolItems() {}

    static void tooltip(ItemStack s, List<Component> t) {
        ToolParts p = CustomTools.parts(s);
        t.add(Component.translatable("tooltip.realcraft.parts.head", Component.translatable("material.realcraft." + p.head()),
                Component.translatable("shape.realcraft." + p.shape())).withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("tooltip.realcraft.parts.handle", Component.translatable("wood.realcraft." + p.handle())).withStyle(ChatFormatting.GRAY));
        if (!p.binding().isEmpty()) t.add(Component.translatable("tooltip.realcraft.parts.binding", Component.translatable("binding.realcraft." + p.binding())).withStyle(ChatFormatting.GRAY));
        if (!p.fitting().isEmpty()) t.add(Component.translatable("tooltip.realcraft.parts.fitting", Component.translatable("material.realcraft." + p.fitting())).withStyle(ChatFormatting.GRAY));
        if (!p.inlay().isEmpty()) t.add(Component.translatable("tooltip.realcraft.parts.inlay", Component.translatable("gem.realcraft." + p.inlay())).withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("tooltip.realcraft.efficiency", String.format("%.1f", CustomTools.speed(s))).withStyle(ChatFormatting.DARK_GREEN));
    }

    public static class Pickaxe extends PickaxeItem {
        public Pickaxe(Properties p) { super(Tiers.IRON, p); }
        @Override public float getDestroySpeed(ItemStack s, BlockState st) { return CustomTools.destroySpeed(s, CustomTools.Type.PICKAXE, st); }
        @Override public boolean isCorrectToolForDrops(ItemStack s, BlockState st) { return CustomTools.correctFor(s, CustomTools.Type.PICKAXE, st); }
        @Override public int getEnchantmentValue(ItemStack s) { return CustomTools.enchantability(s); }
        @Override public Component getName(ItemStack s) { return CustomTools.name(s, CustomTools.Type.PICKAXE); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { tooltip(s, t); }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
    }

    public static class Axe extends AxeItem {
        public Axe(Properties p) { super(Tiers.IRON, p); }
        @Override public float getDestroySpeed(ItemStack s, BlockState st) { return CustomTools.destroySpeed(s, CustomTools.Type.AXE, st); }
        @Override public boolean isCorrectToolForDrops(ItemStack s, BlockState st) { return CustomTools.correctFor(s, CustomTools.Type.AXE, st); }
        @Override public int getEnchantmentValue(ItemStack s) { return CustomTools.enchantability(s); }
        @Override public Component getName(ItemStack s) { return CustomTools.name(s, CustomTools.Type.AXE); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { tooltip(s, t); }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
    }

    public static class Shovel extends ShovelItem {
        public Shovel(Properties p) { super(Tiers.IRON, p); }
        @Override public float getDestroySpeed(ItemStack s, BlockState st) { return CustomTools.destroySpeed(s, CustomTools.Type.SHOVEL, st); }
        @Override public boolean isCorrectToolForDrops(ItemStack s, BlockState st) { return CustomTools.correctFor(s, CustomTools.Type.SHOVEL, st); }
        @Override public int getEnchantmentValue(ItemStack s) { return CustomTools.enchantability(s); }
        @Override public Component getName(ItemStack s) { return CustomTools.name(s, CustomTools.Type.SHOVEL); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { tooltip(s, t); }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
    }

    public static class Hoe extends HoeItem {
        public Hoe(Properties p) { super(Tiers.IRON, p); }
        @Override public float getDestroySpeed(ItemStack s, BlockState st) { return CustomTools.destroySpeed(s, CustomTools.Type.HOE, st); }
        @Override public boolean isCorrectToolForDrops(ItemStack s, BlockState st) { return CustomTools.correctFor(s, CustomTools.Type.HOE, st); }
        @Override public int getEnchantmentValue(ItemStack s) { return CustomTools.enchantability(s); }
        @Override public Component getName(ItemStack s) { return CustomTools.name(s, CustomTools.Type.HOE); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { tooltip(s, t); }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
    }

    public static class Sword extends SwordItem {
        public Sword(Properties p) { super(Tiers.IRON, p); }
        @Override public float getDestroySpeed(ItemStack s, BlockState st) { return CustomTools.destroySpeed(s, CustomTools.Type.SWORD, st); }
        @Override public int getEnchantmentValue(ItemStack s) { return CustomTools.enchantability(s); }
        @Override public Component getName(ItemStack s) { return CustomTools.name(s, CustomTools.Type.SWORD); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { tooltip(s, t); }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
    }

    public static CustomTools.Type typeOf(Item i) {
        if (i instanceof Pickaxe) return CustomTools.Type.PICKAXE;
        if (i instanceof Axe) return CustomTools.Type.AXE;
        if (i instanceof Shovel) return CustomTools.Type.SHOVEL;
        if (i instanceof Hoe) return CustomTools.Type.HOE;
        if (i instanceof Sword) return CustomTools.Type.SWORD;
        return null;
    }
}
