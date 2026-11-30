package com.realcraft.station;

import com.mojang.serialization.MapCodec;
import com.realcraft.paint.PaintBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Decorative fired ceramic vase made on the pottery wheel; can be painted with a brush. */
public class VaseBlock extends Block {
    public static final MapCodec<VaseBlock> CODEC = simpleCodec(VaseBlock::new);
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 14, 12);

    public VaseBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(PaintBlocks.COLOR, DyeColor.WHITE).setValue(PaintBlocks.COVERAGE, 1)
                .setValue(BlockStateProperties.ATTACHED, false));
    }

    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PaintBlocks.COLOR, PaintBlocks.COVERAGE, BlockStateProperties.ATTACHED); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
}
