package com.realcraft.storage;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** RMB puts the held item where you point, Sneak+RMB takes the item you point at. */
public class StorageBlock extends BaseEntityBlock {
    public static final MapCodec<StorageBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            net.minecraft.util.StringRepresentable.fromEnum(() -> StorageType.values()).fieldOf("storage").forGetter(b -> b.type), propertiesCodec()).apply(i, StorageBlock::new));
    public final StorageType type;

    public StorageBlock(StorageType type, Properties p) {
        super(p);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HorizontalDirectionalBlock.FACING); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new StorageBlockEntity(p, s); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getHorizontalDirection().getOpposite();
        if (type.wall && c.getClickedFace().getAxis().isHorizontal()) f = c.getClickedFace();
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, f);
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        if (!type.wall) return true;
        Direction f = s.getValue(HorizontalDirectionalBlock.FACING);
        return l.getBlockState(p.relative(f.getOpposite())).isFaceSturdy(l, p.relative(f.getOpposite()), f);
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState n, net.minecraft.world.level.LevelAccessor l, BlockPos p, BlockPos np) {
        return !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : super.updateShape(s, d, n, l, p, np);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        if (!type.wall) {
            return switch (type) {
                case PARTS_CRATE -> Block.box(1, 0, 1, 15, 10, 15);
                case PRODUCE_BASKET -> Block.box(2, 0, 2, 14, 8, 14);
                case SWORD_STAND, TOOL_STAND -> Block.box(2, 0, 4, 14, 14, 12);
                default -> Block.box(0, 0, 1, 16, 14, 15);
            };
        }
        Direction f = s.getValue(HorizontalDirectionalBlock.FACING);
        double d = type == StorageType.SHELF ? 7 : 4;
        return switch (f) {
            case SOUTH -> Block.box(0, 2, 0, 16, 14, d);
            case WEST -> Block.box(16 - d, 2, 0, 16, 14, 16);
            case EAST -> Block.box(0, 2, 0, d, 14, 16);
            default -> Block.box(0, 2, 16 - d, 16, 14, 16);
        };
    }

    /** Slot under the cursor: positions are spread evenly across the block's front/top. */
    public static int slotAt(StorageBlockEntity be, BlockState st, Vec3 hit) {
        Vec3 l = hit.subtract(be.getBlockPos().getX(), be.getBlockPos().getY(), be.getBlockPos().getZ());
        Direction f = st.getValue(HorizontalDirectionalBlock.FACING);
        double across = switch (f) { case NORTH -> 1 - l.x; case SOUTH -> l.x; case WEST -> l.z; default -> 1 - l.z; };
        double depth = switch (f) { case NORTH -> 1 - l.z; case SOUTH -> l.z; case WEST -> 1 - l.x; default -> l.x; };
        int n = be.size();
        if (be.type == StorageType.PARTS_CRATE) {
            int cx = Math.min(2, (int) (across * 3)), cz = Math.min(2, (int) (depth * 3));
            return cz * 3 + cx;
        }
        if (be.type == StorageType.INGOT_RACK || be.type == StorageType.WOOD_RACK) {
            int cols = n / 2;
            int col = Math.min(cols - 1, (int) (across * cols));
            int row = l.y > (be.type == StorageType.INGOT_RACK ? 0.45 : 0.4) ? 1 : 0;
            return row * cols + col;
        }
        if (be.type == StorageType.PRODUCE_BASKET) return Math.min(3, (int) (across * 2) + 2 * Math.min(1, (int) (depth * 2)));
        return Math.min(n - 1, (int) (across * n));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StorageBlockEntity be) || player.isSecondaryUseActive()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!type.filter.test(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        int slot = slotAt(be, state, hit.getLocation());
        ItemStack rest = be.insert(slot, stack, true);
        if (rest.getCount() == stack.getCount()) rest = be.insert(-1, stack, true);
        if (rest.getCount() == stack.getCount()) return ItemInteractionResult.CONSUME;
        if (!level.isClientSide) {
            ItemStack r = be.insert(slot, stack, false);
            if (r.getCount() == stack.getCount()) r = be.insert(-1, stack, false);
            if (!player.getAbilities().instabuild) player.setItemInHand(hand, r);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7f, 1f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StorageBlockEntity be)) return InteractionResult.PASS;
        int slot = slotAt(be, state, hit.getLocation());
        if (be.get(slot).isEmpty()) for (int i = be.size() - 1; i >= 0 && be.get(slot).isEmpty(); i--) if (!be.get(i).isEmpty()) slot = i;
        if (be.get(slot).isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            ItemStack r = be.extract(slot, player.isSecondaryUseActive() ? 64 : 1, false);
            if (!player.addItem(r)) player.drop(r, false);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.7f, 1f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) {
        if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof StorageBlockEntity be) be.dropAll();
        super.onRemove(s, l, p, n, m);
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }

    @Override
    protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
        if (!(l.getBlockEntity(p) instanceof StorageBlockEntity be)) return 0;
        int n = 0;
        for (int i = 0; i < be.size(); i++) if (!be.get(i).isEmpty()) n++;
        return n * 15 / be.size();
    }
}
