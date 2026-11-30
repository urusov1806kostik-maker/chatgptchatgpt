package com.realcraft.kinetic;

import com.mojang.serialization.MapCodec;
import com.realcraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ConveyorBlock extends KineticBlocks.Facing {
    public static final MapCodec<ConveyorBlock> CODEC = simpleCodec(ConveyorBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 5, 16);

    public ConveyorBlock(Properties p) { super(p); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    /** Powered from the sides by a shaft, or by the next conveyor of the same line. */
    @Override
    public boolean connects(BlockState s, Direction face) {
        Direction f = s.getValue(KineticBlocks.FACING);
        return face.getAxis().isHorizontal();
    }

    @Override public Direction.Axis axis(BlockState s) { return s.getValue(KineticBlocks.FACING).getClockWise().getAxis(); }
    @Override public int demand(BlockState s) { return 1; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new ConveyorBlockEntity(p, s); }
    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : createTickerHelper(t, ModBlockEntities.CONVEYOR.get(), ConveyorBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ConveyorBlockEntity be) || !be.getItem().isEmpty() || player.isSecondaryUseActive())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) be.accept(stack.split(1), state.getValue(KineticBlocks.FACING));
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ConveyorBlockEntity be) || be.getItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) { ItemStack r = be.take(); if (!player.addItem(r)) player.drop(r, false); }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) {
        if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof ConveyorBlockEntity be)
            net.minecraft.world.Containers.dropItemStack(l, p.getX() + .5, p.getY() + .5, p.getZ() + .5, be.getItem());
        super.onRemove(s, l, p, n, m);
    }
}
