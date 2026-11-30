package com.realcraft.kinetic;

import com.mojang.serialization.MapCodec;
import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Shafts, gears, pulleys and power sources. All moving parts are drawn by block entity renderers. */
public final class KineticBlocks {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private KineticBlocks() {}

    /** Base for axis-aligned parts. */
    public abstract static class Axial extends BaseEntityBlock implements KineticBlock {
        protected Axial(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(AXIS, c.getClickedFace().getAxis()); }
        @Override public Direction.Axis axis(BlockState s) { return s.getValue(AXIS); }
        @Override public boolean connects(BlockState s, Direction face) { return face.getAxis() == s.getValue(AXIS); }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new KineticBlockEntity(ModBlockEntities.KINETIC.get(), p, s); }
        @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState o, boolean m) { KineticBlock.changed(l, p); }
        @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) {
            if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof KineticBlockEntity be && be.beltLink() != null
                    && l.getBlockEntity(be.beltLink()) instanceof KineticBlockEntity o) {
                o.setBeltLink(null);
                Block.popResource(l, p, new ItemStack(ModItems.DRIVE_BELT.get()));
            }
            super.onRemove(s, l, p, n, m);
            KineticBlock.changed(l, p);
        }
        @Override protected BlockState rotate(BlockState s, Rotation r) {
            if (r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90) {
                return switch (s.getValue(AXIS)) { case X -> s.setValue(AXIS, Direction.Axis.Z); case Z -> s.setValue(AXIS, Direction.Axis.X); default -> s; };
            }
            return s;
        }
    }

    public static class Shaft extends Axial {
        public static final MapCodec<Shaft> CODEC = simpleCodec(Shaft::new);
        public Shaft(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return switch (s.getValue(AXIS)) {
                case X -> Block.box(0, 6, 6, 16, 10, 10);
                case Y -> Block.box(6, 0, 6, 10, 16, 10);
                default -> Block.box(6, 6, 0, 10, 10, 16);
            };
        }
    }

    public static class Gear extends Axial {
        public static final MapCodec<Gear> CODEC = simpleCodec(Gear::new);
        public Gear(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override public boolean isGear(BlockState s) { return true; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return switch (s.getValue(AXIS)) {
                case X -> Block.box(5, 0, 0, 11, 16, 16);
                case Y -> Block.box(0, 5, 0, 16, 11, 16);
                default -> Block.box(0, 0, 5, 16, 16, 11);
            };
        }
    }

    /** Pulley: links to another pulley with a drive belt (same axis, up to 8 blocks apart). */
    public static class Pulley extends Axial {
        public static final MapCodec<Pulley> CODEC = simpleCodec(Pulley::new);
        public Pulley(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Block.box(2, 2, 2, 14, 14, 14); }
    }

    /** Base for horizontally-facing sources/consumers: they connect through their back face. */
    public abstract static class Facing extends BaseEntityBlock implements KineticBlock {
        protected Facing(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BlockStateProperties.POWERED, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, BlockStateProperties.POWERED); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
        @Override public Direction.Axis axis(BlockState s) { return s.getValue(FACING).getAxis(); }
        @Override public boolean connects(BlockState s, Direction face) { return face == s.getValue(FACING).getOpposite(); }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
        @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState o, boolean m) { KineticBlock.changed(l, p); }
        @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) { super.onRemove(s, l, p, n, m); KineticBlock.changed(l, p); }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override protected void neighborChanged(BlockState s, Level l, BlockPos p, Block b, BlockPos from, boolean m) {
            boolean pw = l.hasNeighborSignal(p);
            if (pw != s.getValue(BlockStateProperties.POWERED)) { l.setBlock(p, s.setValue(BlockStateProperties.POWERED, pw), Block.UPDATE_ALL); KineticBlock.changed(l, p); }
        }
    }

    /** Hand crank: RMB (or hold) to turn — 4 units of power for 2 seconds per turn. */
    public static class Crank extends Facing {
        public static final MapCodec<Crank> CODEC = simpleCodec(Crank::new);
        public Crank(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Block.box(3, 3, 3, 13, 13, 13); }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new SourceBlockEntity(ModBlockEntities.CRANK.get(), p, s, SourceBlockEntity.Kind.CRANK); }
        @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide ? null : createTickerHelper(t, ModBlockEntities.CRANK.get(), SourceBlockEntity::serverTick);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult h) {
            if (l.getBlockEntity(p) instanceof SourceBlockEntity be) {
                if (!l.isClientSide) { be.crank(); l.playSound(null, p, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.4f, 0.6f); }
                return InteractionResult.sidedSuccess(l.isClientSide);
            }
            return InteractionResult.PASS;
        }
    }

    /** Water wheel: 8 units while flowing water touches it. */
    public static class WaterWheel extends Axial {
        public static final MapCodec<WaterWheel> CODEC = simpleCodec(WaterWheel::new);
        public WaterWheel(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(AXIS, c.getHorizontalDirection().getClockWise().getAxis());
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.block(); }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new SourceBlockEntity(ModBlockEntities.WATER_WHEEL.get(), p, s, SourceBlockEntity.Kind.WATER); }
        @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide ? null : createTickerHelper(t, ModBlockEntities.WATER_WHEEL.get(), SourceBlockEntity::serverTick);
        }
    }

    /** Windmill: power grows with altitude and weather; needs open sky. */
    public static class Windmill extends Facing {
        public static final MapCodec<Windmill> CODEC = simpleCodec(Windmill::new);
        public Windmill(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.block(); }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new SourceBlockEntity(ModBlockEntities.WINDMILL.get(), p, s, SourceBlockEntity.Kind.WIND); }
        @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide ? null : createTickerHelper(t, ModBlockEntities.WINDMILL.get(), SourceBlockEntity::serverTick);
        }
    }

    public static Component powerInfo(KineticBlockEntity be) {
        return Component.translatable(be.overloaded ? "message.realcraft.kinetic.overloaded" : "message.realcraft.kinetic.speed", String.format("%.0f", Math.abs(be.getSpeed())));
    }

    @SuppressWarnings("unused") private static ItemInteractionResult x(InteractionHand h, ItemStack s) { return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; }
}
