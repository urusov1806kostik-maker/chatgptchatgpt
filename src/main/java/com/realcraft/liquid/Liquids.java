package com.realcraft.liquid;

import com.realcraft.casting.SmelterBlockEntity;
import com.realcraft.data.LiquidStack;
import com.realcraft.registry.ModComponents;
import com.realcraft.station.StationBlockEntity;
import com.realcraft.station.StationType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Server-side liquid transfer between containers. Every transfer moves exactly what one side loses into the other,
 * so liquids can never be duplicated.
 */
public final class Liquids {
    private Liquids() {}

    public static LiquidStack get(ItemStack s) { return s.getOrDefault(ModComponents.LIQUID.get(), LiquidStack.EMPTY); }

    public static void set(ItemStack s, LiquidStack l) {
        if (l.isEmpty()) s.remove(ModComponents.LIQUID.get()); else s.set(ModComponents.LIQUID.get(), l);
    }

    /** How much of a liquid the block at pos can accept (simulate) or accepts (execute). */
    public static int fill(Level level, BlockPos pos, LiquidStack offer, boolean simulate) {
        if (offer.isEmpty()) return 0;
        BlockState st = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof JugBlockEntity jug) return jug.fill(offer, simulate);
        if (be instanceof CrucibleBlockEntity cr && offer.isMetal()) return cr.fillMetal(offer.metal(), offer.amount(), simulate);
        if (be instanceof StationBlockEntity sb) {
            if (sb.type == StationType.CASTING_TABLE && offer.isMetal()) return sb.fillMetal(offer.metal(), offer.amount(), simulate);
            if (sb.type == StationType.QUENCH_TUB && offer.id().equals("water")) return sb.fillWaterMb(offer.amount(), simulate);
            if (sb.type == StationType.ALCHEMY_TABLE && offer.id().equals("water")) return sb.fillBottlesMb(offer.amount(), simulate);
            return 0;
        }
        // vanilla cauldrons: 333 mB per water level, 1000 for lava
        if (offer.id().equals("water") && offer.amount() >= 333) {
            if (st.is(Blocks.CAULDRON)) {
                if (!simulate) level.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState());
                return 333;
            }
            if (st.is(Blocks.WATER_CAULDRON) && st.getValue(LayeredCauldronBlock.LEVEL) < 3) {
                if (!simulate) level.setBlockAndUpdate(pos, st.setValue(LayeredCauldronBlock.LEVEL, st.getValue(LayeredCauldronBlock.LEVEL) + 1));
                return 333;
            }
        }
        if (offer.id().equals("lava") && offer.amount() >= 1000 && st.is(Blocks.CAULDRON)) {
            if (!simulate) level.setBlockAndUpdate(pos, Blocks.LAVA_CAULDRON.defaultBlockState());
            return 1000;
        }
        return 0;
    }

    /** Drains up to max mB from the block (any liquid if kind is empty). */
    public static LiquidStack drain(Level level, BlockPos pos, String kind, int max, boolean simulate) {
        BlockState st = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof JugBlockEntity jug) return jug.drain(kind, max, simulate);
        if (be instanceof CrucibleBlockEntity cr) return cr.drainAny(kind, max, simulate);
        if (be instanceof SmelterBlockEntity sm) {
            for (String m : sm.getTank().keySet()) {
                if (!kind.isEmpty() && !kind.equals("metal:" + m)) continue;
                int n = sm.drain(m, max, simulate);
                if (n > 0) return new LiquidStack("metal:" + m, n);
            }
            return LiquidStack.EMPTY;
        }
        if ((kind.isEmpty() || kind.equals("water")) && st.is(Blocks.WATER_CAULDRON) && max >= 333) {
            if (!simulate) {
                int lv = st.getValue(LayeredCauldronBlock.LEVEL);
                level.setBlockAndUpdate(pos, lv <= 1 ? Blocks.CAULDRON.defaultBlockState() : st.setValue(LayeredCauldronBlock.LEVEL, lv - 1));
            }
            return new LiquidStack("water", 333);
        }
        if ((kind.isEmpty() || kind.equals("lava")) && st.is(Blocks.LAVA_CAULDRON) && max >= 1000) {
            if (!simulate) level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
            return new LiquidStack("lava", 1000);
        }
        return LiquidStack.EMPTY;
    }

    /** Liquid represented by a vanilla item (bucket/bottle), or EMPTY. */
    public static LiquidStack ofItem(ItemStack s) {
        if (s.is(Items.WATER_BUCKET)) return new LiquidStack("water", 1000);
        if (s.is(Items.LAVA_BUCKET)) return new LiquidStack("lava", 1000);
        if (s.is(Items.MILK_BUCKET)) return new LiquidStack("milk", 1000);
        if (s.is(Items.HONEY_BOTTLE)) return new LiquidStack("honey", 250);
        if (s.is(Items.POTION) && s.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER))
            return new LiquidStack("water", 250);
        return LiquidStack.EMPTY;
    }

    /** Fills an empty vanilla container with the liquid, or EMPTY if impossible. */
    public static ItemStack fillContainer(ItemStack empty, LiquidStack l) {
        if (empty.is(Items.BUCKET) && l.amount() >= 1000) {
            return switch (l.id()) {
                case "water" -> new ItemStack(Items.WATER_BUCKET);
                case "lava" -> new ItemStack(Items.LAVA_BUCKET);
                case "milk" -> new ItemStack(Items.MILK_BUCKET);
                default -> ItemStack.EMPTY;
            };
        }
        if (empty.is(Items.GLASS_BOTTLE) && l.amount() >= 250) {
            if (l.id().equals("water")) return PotionContents.createItemStack(Items.POTION, Potions.WATER);
            if (l.id().equals("honey")) return new ItemStack(Items.HONEY_BOTTLE);
        }
        return ItemStack.EMPTY;
    }

    public static int containerSize(ItemStack empty) { return empty.is(Items.BUCKET) ? 1000 : empty.is(Items.GLASS_BOTTLE) ? 250 : 0; }
}
