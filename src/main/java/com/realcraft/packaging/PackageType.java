package com.realcraft.packaging;

import com.realcraft.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * The kinds of physical packaging. Each has a capacity (slots of up to a full stack), a rule for what it may hold,
 * a way of being closed (number of steps, material consumed on the first step, tool needed) and of being opened.
 */
public enum PackageType implements StringRepresentable {
    PAPER_BAG(4, false, false, Close.FOLD, 3, s -> !(s.getItem() instanceof BlockItem) && s.getMaxStackSize() > 1, Block.box(4, 0, 5, 12, 11, 11)),
    CLOTH_SACK(9, false, false, Close.TIE, 3, s -> s.getMaxStackSize() > 1, Block.box(3, 0, 3, 13, 13, 13)),
    LEATHER_BAG(6, false, false, Close.BUCKLE, 2, s -> !PackageRules.isHeavyPackage(s), Block.box(3, 0, 5, 13, 9, 11)),
    CARDBOARD_BOX(9, false, false, Close.WRAP, 3, s -> true, Block.box(1, 0, 1, 15, 12, 15)),
    WOODEN_CRATE(18, true, false, Close.NAIL, 4, s -> true, Block.box(0.5, 0, 0.5, 15.5, 16, 15.5)),
    PACKING_BARREL(12, true, false, Close.NAIL, 3, PackageType::provision, Block.box(2, 0, 2, 14, 15, 14)),
    WICKER_BASKET(9, false, false, Close.COVER, 2, PackageType::produce, Block.box(2, 0, 2, 14, 8, 14)),
    PLANK_BUNDLE(4, true, true, Close.TIE, 2, s -> s.is(ItemTags.PLANKS) || s.is(ItemTags.WOODEN_SLABS) || s.is(Items.STICK)
            || s.is(Tags.Items.RODS_WOODEN) || s.is(ModItems.SEASONED_TIMBER.get()), Block.box(0, 0, 1, 16, 9, 15)),
    LOG_BUNDLE(4, true, true, Close.TIE, 2, s -> s.is(ItemTags.LOGS), Block.box(0, 0, 1, 16, 12, 15)),
    INGOT_BUNDLE(3, true, true, Close.TIE, 2, s -> s.is(Tags.Items.INGOTS) || s.getItem().toString().endsWith("_ingot"), Block.box(2, 0, 3, 14, 7, 13)),
    CLOTH_ROLL(3, false, true, Close.TIE, 2, s -> s.is(ItemTags.WOOL) || s.is(ItemTags.WOOL_CARPETS) || s.is(ModItems.CLOTH.get())
            || s.is(Items.LEATHER) || s.is(ModItems.LEATHER_PANEL.get()) || s.is(ModItems.THREAD.get()) || s.is(Items.STRING) || s.is(Items.PAPER),
            Block.box(1, 0, 4, 15, 10, 12));

    /** How a package is closed: FOLD/BUCKLE by hand, COVER with cloth, TIE with string/cordage/strap, WRAP with paper, NAIL with a hammer. */
    public enum Close {
        FOLD, BUCKLE, COVER, TIE, WRAP, NAIL;
        /** Item consumed by the first closing step (null = none). */
        public Predicate<ItemStack> material() {
            return switch (this) {
                case COVER -> s -> s.is(ModItems.CLOTH.get()) || s.is(ItemTags.WOOL_CARPETS);
                case TIE -> s -> s.is(Items.STRING) || s.is(ModItems.CORDAGE.get()) || s.is(ModItems.LEATHER_STRIP.get()) || s.is(ModItems.THREAD.get());
                case WRAP -> s -> s.is(Items.PAPER);
                default -> null;
            };
        }
        public boolean needsHammer() { return this == NAIL; }
        /** Opening tool: knife/shears cut ties and tape, a hammer pries lids, otherwise bare hands. */
        public Open opening() {
            return switch (this) {
                case TIE, WRAP -> Open.CUT;
                case NAIL -> Open.PRY;
                default -> Open.HAND;
            };
        }
    }

    public enum Open { HAND, CUT, PRY }

    public final int slots, closeSteps;
    public final boolean heavy, single;
    public final Close close;
    private final Predicate<ItemStack> accepts;
    public final net.minecraft.world.phys.shapes.VoxelShape shape;

    PackageType(int slots, boolean heavy, boolean single, Close close, int closeSteps, Predicate<ItemStack> accepts, net.minecraft.world.phys.shapes.VoxelShape shape) {
        this.slots = slots;
        this.heavy = heavy;
        this.single = single;
        this.close = close;
        this.closeSteps = closeSteps;
        this.accepts = accepts;
        this.shape = shape;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    @Override public String getSerializedName() { return id(); }

    /** Whether this kind of package may hold the stack (type rule + global rules: nothing hot, no nesting). */
    public boolean accepts(ItemStack s) { return !s.isEmpty() && PackageRules.allowedInside(s) && accepts.test(s); }

    public int openSteps() { return close.opening() == Open.PRY ? 2 : 1; }

    /** Packages whose look can be gift wrapped. */
    public boolean wrappable() { return !single; }

    private static boolean provision(ItemStack s) {
        return s.has(DataComponents.FOOD) || s.has(DataComponents.POTION_CONTENTS) || s.is(Items.GLASS_BOTTLE) || s.is(Items.GUNPOWDER)
                || s.is(Items.SUGAR) || s.is(Items.MILK_BUCKET) || s.is(Items.HONEY_BOTTLE) || s.is(Items.WHEAT) || s.is(ModItems.FLOUR.get())
                || s.is(Items.DRIED_KELP) || s.is(Items.SALMON) || s.is(Items.COD) || s.is(Items.INK_SAC);
    }

    private static boolean produce(ItemStack s) {
        return s.has(DataComponents.FOOD) || s.is(Tags.Items.SEEDS) || s.is(ItemTags.FLOWERS) || s.is(Tags.Items.EGGS) || s.is(Tags.Items.MUSHROOMS)
                || s.is(ItemTags.SAPLINGS) || s.is(Tags.Items.CROPS) || s.is(Items.FEATHER) || s.is(ModItems.PLANT_FIBER.get()) || s.is(Items.SWEET_BERRIES);
    }
}
