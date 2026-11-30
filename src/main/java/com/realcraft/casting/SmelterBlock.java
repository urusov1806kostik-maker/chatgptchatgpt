package com.realcraft.casting;

import com.mojang.serialization.MapCodec;
import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class SmelterBlock extends BaseEntityBlock {
    public static final MapCodec<SmelterBlock> CODEC = simpleCodec(SmelterBlock::new);

    public SmelterBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(BlockStateProperties.LIT, false));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HorizontalDirectionalBlock.FACING, BlockStateProperties.LIT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new SmelterBlockEntity(p, s); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> t) {
        return level.isClientSide ? null : createTickerHelper(t, ModBlockEntities.SMELTER.get(), SmelterBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SmelterBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (be.insert(stack, true) > 0) {
            if (!level.isClientSide) {
                int n = be.insert(stack, false);
                if (!player.getAbilities().instabuild) stack.shrink(n);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6f, 0.7f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (be.isFuel(stack)) {
            if (!level.isClientSide) {
                if (be.addFuel(stack)) {
                    ItemStack rem = stack.hasCraftingRemainingItem() ? stack.getCraftingRemainingItem() : ItemStack.EMPTY;
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                        if (!rem.isEmpty() && !player.addItem(rem)) player.drop(rem, false);
                    }
                    level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 1f);
                } else player.displayClientMessage(Component.translatable("message.realcraft.fuel_full"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SmelterBlockEntity be)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (player.isSecondaryUseActive()) {
                ItemStack r = be.takeLast();
                if (!r.isEmpty() && !player.addItem(r)) player.drop(r, false);
            } else {
                StringBuilder sb = new StringBuilder();
                be.getTank().forEach((k, v) -> {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(Component.translatable("metal.realcraft." + k).getString()).append(' ').append(v).append(" mB");
                });
                player.displayClientMessage(Component.translatable("message.realcraft.smelter", be.getTemperature(),
                        sb.length() == 0 ? Component.translatable("message.realcraft.smelter_empty").getString() : sb.toString()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SmelterBlockEntity be) be.dropAll();
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(BlockStateProperties.LIT)) return;
        Direction f = state.getValue(HorizontalDirectionalBlock.FACING);
        double x = pos.getX() + 0.5 + f.getStepX() * 0.52, z = pos.getZ() + 0.5 + f.getStepZ() * 0.52;
        level.addParticle(ParticleTypes.FLAME, x + (r.nextDouble() - 0.5) * 0.3, pos.getY() + 0.2, z + (r.nextDouble() - 0.5) * 0.3, 0, 0, 0);
        if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.04, 0);
        if (r.nextInt(4) == 0) level.addParticle(ModParticles.EMBER.get(), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, 0.03, 0);
    }
}
