package com.realcraft.kinetic;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realcraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

/** Powered machine. Takes rotation from any side but its front (and from above). A redstone signal stops it. */
public class MachineBlock extends KineticBlocks.Facing {
    public static final MapCodec<MachineBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            net.minecraft.util.StringRepresentable.fromEnum(MachineType::values).fieldOf("machine").forGetter(b -> b.type), propertiesCodec()).apply(i, MachineBlock::new));
    public final MachineType type;

    public MachineBlock(MachineType type, Properties p) { super(p); this.type = type; }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public boolean connects(BlockState s, Direction face) {
        return face != s.getValue(KineticBlocks.FACING) && face != Direction.DOWN;
    }
    @Override public int demand(BlockState s) { return type.demand; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return type.head ? Block.box(1, 4, 1, 15, 16, 15) : Block.box(0, 0, 0, 16, 14, 16);
    }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new MachineBlockEntity(p, s); }
    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : createTickerHelper(t, ModBlockEntities.MACHINE.get(), MachineBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity be) || type.head) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        ItemStack rest = be.insert(stack, true);
        if (rest.getCount() == stack.getCount()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            player.setItemInHand(hand, be.insert(stack, false));
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6f, 0.8f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity be)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (player.isSecondaryUseActive()) {
                ItemStack r = be.takeAll();
                if (!r.isEmpty() && !player.addItem(r)) player.drop(r, false);
            } else player.displayClientMessage(KineticBlocks.powerInfo(be), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) {
        if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof MachineBlockEntity be) be.dropAll();
        super.onRemove(s, l, p, n, m);
    }

    @Override
    protected boolean triggerEvent(BlockState s, Level l, BlockPos p, int id, int param) {
        BlockEntity be = l.getBlockEntity(p);
        return be != null && be.triggerEvent(id, param);
    }
}
