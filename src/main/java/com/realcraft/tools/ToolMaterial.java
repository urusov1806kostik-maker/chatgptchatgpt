package com.realcraft.tools;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;

/** Head materials of custom (modular) tools, including the new alloys. */
public record ToolMaterial(String id, float speed, int durability, float attack, TagKey<Block> incorrect, int enchant, int color, ResourceLocation sprite) {
    private static final Map<String, ToolMaterial> ALL = new LinkedHashMap<>();

    static {
        reg("stone", 4f, 131, 1f, BlockTags.INCORRECT_FOR_STONE_TOOL, 5, 0x8A8A8A, "minecraft", "block/stone");
        reg("iron", 6f, 250, 2f, BlockTags.INCORRECT_FOR_IRON_TOOL, 14, 0xD8D8D8, "minecraft", "block/iron_block");
        reg("gold", 12f, 32, 0f, BlockTags.INCORRECT_FOR_GOLD_TOOL, 22, 0xF5CC27, "minecraft", "block/gold_block");
        reg("copper", 5f, 190, 1.5f, BlockTags.INCORRECT_FOR_STONE_TOOL, 12, 0xE77C56, "minecraft", "block/copper_block");
        reg("bronze", 6.5f, 420, 2f, BlockTags.INCORRECT_FOR_IRON_TOOL, 14, 0xC88A3A, "realcraft", "block/bronze_block");
        reg("reinforced_copper", 5.5f, 330, 1.5f, BlockTags.INCORRECT_FOR_IRON_TOOL, 13, 0xD9784A, "realcraft", "block/reinforced_copper_block");
        reg("steel", 7f, 800, 2.5f, BlockTags.INCORRECT_FOR_IRON_TOOL, 12, 0x9AA3AD, "realcraft", "block/steel_block");
        reg("hardened_steel", 8.5f, 1300, 3f, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 12, 0x6F7C8C, "realcraft", "block/hardened_steel_block");
        reg("brass", 7f, 150, 1f, BlockTags.INCORRECT_FOR_STONE_TOOL, 18, 0xE3C25A, "realcraft", "block/brass_block");
    }

    private static void reg(String id, float sp, int dur, float atk, TagKey<Block> inc, int ench, int col, String ns, String path) {
        ALL.put(id, new ToolMaterial(id, sp, dur, atk, inc, ench, col, ResourceLocation.fromNamespaceAndPath(ns, path)));
    }

    public static ToolMaterial get(String id) { return ALL.getOrDefault(id, ALL.get("iron")); }

    public static boolean exists(String id) { return ALL.containsKey(id); }
}
