package com.realcraft.liquid;

import com.mojang.serialization.MapCodec;
import com.realcraft.data.LiquidStack;
import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class LiquidBlocks {
    private LiquidBlocks() {}

    /** Placed clay jug. Pour buckets/bottles in, fill empty buckets/bottles from it. */
    public static class Jug extends BaseEntityBlock {
        public static final MapCodec<Jug> CODEC = simpleCodec(Jug::new);
        private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 12, 12);

        public Jug(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new JugBlockEntity(p, s); }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof JugBlockEntity jug)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            LiquidStack in = Liquids.ofItem(stack);
            if (!in.isEmpty() && jug.fill(in, true) == in.amount()) {
                if (!level.isClientSide) {
                    jug.fill(in, false);
                    ItemStack rem = stack.getCraftingRemainingItem();
                    if (stack.is(net.minecraft.world.item.Items.POTION)) rem = new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
                    if (stack.getItem() instanceof net.minecraft.world.item.BucketItem || stack.is(net.minecraft.world.item.Items.MILK_BUCKET)) rem = new ItemStack(net.minecraft.world.item.Items.BUCKET);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                        if (!rem.isEmpty() && !player.addItem(rem)) player.drop(rem, false);
                    }
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7f, 1.2f);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            int need = Liquids.containerSize(stack);
            if (need > 0 && jug.getLiquid().amount() >= need) {
                ItemStack filled = Liquids.fillContainer(stack, jug.getLiquid());
                if (!filled.isEmpty()) {
                    if (!level.isClientSide) {
                        jug.drain("", need, false);
                        stack.shrink(1);
                        if (!player.addItem(filled)) player.drop(filled, false);
                        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7f, 1f);
                    }
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.isSecondaryUseActive() || !(level.getBlockEntity(pos) instanceof JugBlockEntity jug)) return InteractionResult.PASS;
            if (!level.isClientSide) {
                ItemStack item = new ItemStack(ModItems.CLAY_JUG.get());
                Liquids.set(item, jug.getLiquid());
                level.removeBlock(pos, false);
                if (!player.addItem(item)) player.drop(item, false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof JugBlockEntity jug && !player.isCreative()) {
                ItemStack item = new ItemStack(ModItems.CLAY_JUG.get());
                Liquids.set(item, jug.getLiquid());
                popResource(level, pos, item);
            }
            return super.playerWillDestroy(level, pos, state, player);
        }
    }

    /** Clay crucible heated from below. RMB with meltables, Sneak+RMB to take items back, ladle to scoop. */
    public static class Crucible extends BaseEntityBlock {
        public static final MapCodec<Crucible> CODEC = simpleCodec(Crucible::new);
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 11, 14);

        public Crucible(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new CrucibleBlockEntity(p, s); }

        @Nullable @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide ? null : createTickerHelper(t, ModBlockEntities.CRUCIBLE.get(), CrucibleBlockEntity::serverTick);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof CrucibleBlockEntity be) || stack.getItem() instanceof LadleItem) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (be.insert(stack, true) <= 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) {
                int n = be.insert(stack, false);
                if (!player.getAbilities().instabuild) stack.shrink(n);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5f, 0.8f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.isSecondaryUseActive() || !(level.getBlockEntity(pos) instanceof CrucibleBlockEntity be)) return InteractionResult.PASS;
            if (!level.isClientSide) { ItemStack r = be.takeLast(); if (!r.isEmpty() && !player.addItem(r)) player.drop(r, false); }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) {
            if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof CrucibleBlockEntity be) be.dropAll();
            super.onRemove(s, l, p, n, m);
        }
    }

    @SuppressWarnings("unused")
    private static DataComponentMap unused() { return DataComponentMap.EMPTY; }
    @SuppressWarnings("unused")
    private static Object unused2() { return ModComponents.LIQUID; }
}
