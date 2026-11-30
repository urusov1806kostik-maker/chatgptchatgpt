package com.realcraft.station;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class StationBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public static final MapCodec<StationBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            StationType.CODEC.fieldOf("station").forGetter(b -> b.type),
            propertiesCodec()).apply(i, StationBlock::new));

    public final StationType type;
    private final VoxelShape shape;

    public StationBlock(StationType type, Properties props) {
        super(props);
        this.type = type;
        this.shape = makeShape(type);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    private static VoxelShape makeShape(StationType t) {
        return switch (t) {
            case GROUND_SPOT -> Block.box(1, 0, 1, 15, 1, 15);
            case CHOPPING_STUMP -> Block.box(1, 0, 1, 15, 12, 15);
            case MORTAR -> Block.box(4, 0, 4, 12, 5, 12);
            case POTTERY_WHEEL -> Shapes.or(Block.box(0, 0, 0, 16, 7, 16), Block.box(2, 7, 2, 14, 10, 14));
            case QUENCH_TUB -> Block.box(1, 0, 1, 15, 12, 15);
            case MILLSTONE -> Block.box(1, 0, 1, 15, 13, 15);
            case WEAVING_LOOM -> Block.box(0, 0, 0, 16, 16, 16);
            case FORGE -> Shapes.or(Block.box(0, 0, 0, 16, 11, 16), Block.box(4, 11, 12, 12, 16, 16));
            case CASTING_TABLE -> Block.box(0, 0, 0, 16, 12, 16);
            case SMITHING_ANVIL, KITCHEN_STOVE -> Block.box(0, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 0, 16, 14, 16);
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return type == StationType.GROUND_SPOT ? Shapes.empty() : shape;
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        if (type != StationType.GROUND_SPOT) return true;
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
        if (type == StationType.GROUND_SPOT && d == Direction.DOWN && !canSurvive(s, l, p)) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        return super.updateShape(s, d, n, l, p, np);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StationBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> bet) {
        if (level.isClientSide) {
            if (type == StationType.POTTERY_WHEEL || type == StationType.MILLSTONE || type == StationType.MORTAR)
                return createTickerHelper(bet, ModBlockEntities.STATION.get(), StationBlockEntity::clientTick);
            return null;
        }
        return type.ticks() ? createTickerHelper(bet, ModBlockEntities.STATION.get(), StationBlockEntity::serverTick) : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StationBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (hand == InteractionHand.OFF_HAND && stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        ItemInteractionResult r = be.interact(player, hand, stack, hit);
        return r == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : r;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StationBlockEntity be)) return InteractionResult.PASS;
        ItemInteractionResult r = be.interact(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit);
        return r.result();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof StationBlockEntity be) {
            be.dropAll();
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        double x = pos.getX() + 0.5, y = pos.getY() + type.surface, z = pos.getZ() + 0.5;
        boolean lit = state.getValue(LIT);
        if (type == StationType.FORGE && lit) {
            for (int i = 0; i < 2; i++) level.addParticle(ParticleTypes.FLAME, x + (r.nextDouble() - 0.5) * 0.6, y, z + (r.nextDouble() - 0.5) * 0.5, 0, 0.02, 0);
            if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.05, z + 0.3, 0, 0.05, 0);
            if (r.nextInt(4) == 0) level.addParticle(ModParticles.EMBER.get(), x + (r.nextDouble() - 0.5) * 0.5, y + 0.05, z + (r.nextDouble() - 0.5) * 0.5, 0, 0.03, 0);
            if (r.nextInt(30) == 0) level.addParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0);
        } else if (type == StationType.KITCHEN_STOVE && lit) {
            Direction f = state.getValue(FACING);
            level.addParticle(ParticleTypes.SMALL_FLAME, x + f.getStepX() * 0.52, pos.getY() + 0.3, z + f.getStepZ() * 0.52, 0, 0.005, 0);
            if (r.nextInt(3) == 0 && level.getBlockEntity(pos) instanceof StationBlockEntity be && !be.nonEmptyStacks().isEmpty())
                level.addParticle(ModParticles.STEAM.get(), x + (r.nextDouble() - 0.5) * 0.5, y + 0.1, z + (r.nextDouble() - 0.5) * 0.5, 0, 0.03, 0);
        } else if (type == StationType.ALCHEMY_TABLE && lit && level.getBlockEntity(pos) instanceof StationBlockEntity be) {
            for (int i = 0; i < 3; i++) {
                ItemStack b = be.getSlot(i);
                if (b.isEmpty()) continue;
                float[] o = StationRenderMath.worldOffset(type, i, state.getValue(FACING));
                int col = b.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY).getColor();
                if (r.nextInt(2) == 0) level.addParticle(net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | col),
                        x + o[0], y + 0.35, z + o[1], 0, 0.02, 0);
                if (r.nextInt(5) == 0) level.addParticle(ParticleTypes.BUBBLE_POP, x + o[0], y + 0.3, z + o[1], 0, 0.02, 0);
            }
            level.addParticle(ParticleTypes.SMALL_FLAME, x, y - 0.25, z - 0.12, 0, 0.003, 0);
        }
        // glowing embers from any hot workpiece
        if (type.acceptsHot() && r.nextInt(3) == 0 && level.getBlockEntity(pos) instanceof StationBlockEntity be) {
            for (ItemStack s : be.nonEmptyStacks()) {
                if (Heat.get(s) > 600) {
                    level.addParticle(ModParticles.EMBER.get(), x + (r.nextDouble() - 0.5) * 0.3, y + 0.1, z + (r.nextDouble() - 0.5) * 0.3, 0, 0.02, 0);
                    break;
                }
            }
        }
    }
}
