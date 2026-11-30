package com.realcraft.item;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public enum RCTiers implements Tier {
    FLINT(90, 3.0f, 0.5f, 5);

    private final int uses; private final float speed; private final float damage; private final int ench;

    RCTiers(int uses, float speed, float damage, int ench) { this.uses = uses; this.speed = speed; this.damage = damage; this.ench = ench; }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return damage; }
    @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_WOODEN_TOOL; }
    @Override public int getEnchantmentValue() { return ench; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.FLINT); }
}
