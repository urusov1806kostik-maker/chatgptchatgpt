package com.realcraft.tools;

import com.realcraft.RealCraft;
import com.realcraft.data.ToolParts;
import com.realcraft.quality.Quality;
import com.realcraft.registry.ModComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Stats of custom tools computed from their parts (head metal, handle wood, binding, fittings, inlay). */
public final class CustomTools {
    private CustomTools() {}

    public enum Type {
        PICKAXE(BlockTags.MINEABLE_WITH_PICKAXE, 1f, -2.8f), AXE(BlockTags.MINEABLE_WITH_AXE, 5f, -3.1f),
        SHOVEL(BlockTags.MINEABLE_WITH_SHOVEL, 1.5f, -3f), HOE(BlockTags.MINEABLE_WITH_HOE, 0f, -1f), SWORD(BlockTags.SWORD_EFFICIENT, 3f, -2.4f);

        public final TagKey<Block> mineable;
        public final float baseDamage, attackSpeed;

        Type(TagKey<Block> m, float d, float s) { mineable = m; baseDamage = d; attackSpeed = s; }
    }

    public static ToolParts parts(ItemStack s) {
        return s.getOrDefault(ModComponents.TOOL_PARTS.get(), new ToolParts("iron", 0, "oak", -1, "", "", ""));
    }

    public static float speed(ItemStack s) {
        ToolParts p = parts(s);
        float sp = ToolMaterial.get(p.head()).speed();
        if (p.handle().equals("bamboo")) sp *= 1.05f;
        if (p.fitting().equals("brass")) sp *= 1.05f;
        if (p.inlay().equals("diamond") || p.inlay().equals("amethyst")) sp *= 1.05f;
        if (p.shape() == 1) sp *= 1.08f;          // pointed head: faster, a bit less durable
        return sp * Quality.of(s).speed;
    }

    public static int durability(ToolParts p) {
        float d = ToolMaterial.get(p.head()).durability();
        if (p.handle().equals("seasoned")) d *= 1.15f;
        switch (p.binding()) {
            case "leather" -> d *= 1.10f;
            case "cordage", "string" -> d *= 1.05f;
            default -> {}
        }
        if (p.fitting().equals("iron")) d *= 1.10f;
        if (p.shape() == 1) d *= 0.9f;
        if (p.shape() == 2) d *= 1.12f;            // broad head: sturdier
        return Math.max(1, Math.round(d));
    }

    public static boolean correctFor(ItemStack s, Type t, BlockState state) {
        ToolMaterial m = ToolMaterial.get(parts(s).head());
        return state.is(t.mineable) && !state.is(m.incorrect());
    }

    public static float destroySpeed(ItemStack s, Type t, BlockState state) {
        if (t == Type.SWORD) return state.is(BlockTags.SWORD_EFFICIENT) ? 1.5f : state.is(net.minecraft.world.level.block.Blocks.COBWEB) ? 15f : 1f;
        return state.is(t.mineable) ? speed(s) : 1f;
    }

    public static int enchantability(ItemStack s) {
        ToolParts p = parts(s);
        int e = ToolMaterial.get(p.head()).enchant();
        if (p.binding().equals("gold") || p.fitting().equals("gold")) e += 6;
        return e;
    }

    /** Called when the tool is assembled: durability and attack attributes. */
    public static void finish(ItemStack s, Type t) {
        ToolParts p = parts(s);
        ToolMaterial m = ToolMaterial.get(p.head());
        s.set(DataComponents.MAX_DAMAGE, durability(p));
        float dmg = t.baseDamage + m.attack() + (p.inlay().equals("quartz") ? 0.5f : 0f);
        s.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(RealCraft.id("custom_tool_damage"), dmg, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(RealCraft.id("custom_tool_speed"), t.attackSpeed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build());
    }

    public static Component name(ItemStack s, Type t) {
        return Component.translatable("item.realcraft.custom_tool", Component.translatable("material.realcraft." + parts(s).head()),
                Component.translatable("tooltype.realcraft." + t.name().toLowerCase()));
    }
}
