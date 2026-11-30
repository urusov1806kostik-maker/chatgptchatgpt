package com.realcraft.sharpen;

import com.mojang.serialization.MapCodec;
import com.realcraft.RCConfig;
import com.realcraft.data.Sharpness;
import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Treadle sharpening wheel. Hold RMB with an edged tool: the stone spins, sparks fly and the tool gains a temporary
 * sharp edge (faster work, +1 damage) and a few points of durability — never more than 6% of its maximum between real repairs.
 */
public class SharpeningWheel extends BaseEntityBlock {
    public static final MapCodec<SharpeningWheel> CODEC = simpleCodec(SharpeningWheel::new);
    private static final VoxelShape SHAPE = Block.box(1, 0, 3, 15, 15, 13);

    public SharpeningWheel(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HorizontalDirectionalBlock.FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BE(p, s); }

    @Nullable @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? createTickerHelper(t, ModBlockEntities.SHARPENING_WHEEL.get(), (lv, p, st, be) -> be.clientTick()) : null;
    }

    public static boolean sharpenable(ItemStack s) {
        return s.isDamageableItem() && (s.getItem() instanceof TieredItem || s.getItem() instanceof com.realcraft.item.RealToolItem
                || s.getItem() instanceof ShearsItem || s.getItem() instanceof TridentItem);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!RCConfig.SHARPENING.get() || !sharpenable(stack) || !(level.getBlockEntity(pos) instanceof BE be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        level.blockEvent(pos, this, 1, 0);
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        stroke(stack, player, (ServerLevel) level, pos, be.power());
        return ItemInteractionResult.CONSUME;
    }

    /** One pass of the edge across the stone. power > 1 when driven by a machine. */
    public static void stroke(ItemStack stack, @Nullable Player player, ServerLevel level, BlockPos pos, float power) {
        Sharpness sh = stack.getOrDefault(ModComponents.SHARPNESS.get(), new Sharpness(0, 0));
        int charges = Math.min(Sharpness.MAX_CHARGES, sh.charges() + Math.max(1, Math.round(2 * power)));
        int repaired = sh.repaired();
        int cap = Math.max(1, stack.getMaxDamage() * 6 / 100);
        if (stack.getDamageValue() > 0 && repaired < cap && level.random.nextFloat() < 0.5f * power) {
            stack.setDamageValue(stack.getDamageValue() - 1);
            repaired++;
        }
        stack.set(ModComponents.SHARPNESS.get(), new Sharpness(charges, repaired));
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.35f, 1.4f + level.random.nextFloat() * 0.3f);
        level.sendParticles(ModParticles.SPARK.get(), pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 6, 0.1, 0.05, 0.1, 0.25);
        if (player != null && charges >= Sharpness.MAX_CHARGES) player.displayClientMessage(Component.translatable("message.realcraft.sharp"), true);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        if (level.getBlockEntity(pos) instanceof BE be) { be.spinSpeed = Math.min(be.spinSpeed + 6f, 40f); return true; }
        return super.triggerEvent(state, level, pos, id, param);
    }

    public static class BE extends BlockEntity {
        public float spin, spinO, spinSpeed;

        public BE(BlockPos p, BlockState s) { super(ModBlockEntities.SHARPENING_WHEEL.get(), p, s); }

        /** Mechanical drive below/behind the wheel spins it faster. */
        public float power() {
            if (level == null) return 1f;
            for (Direction d : Direction.values()) {
                if (level.getBlockEntity(worldPosition.relative(d)) instanceof com.realcraft.kinetic.KineticBlockEntity k && Math.abs(k.getSpeed()) > 0) return 2f;
            }
            return 1f;
        }

        void clientTick() {
            spinO = spin;
            if (power() > 1f) spinSpeed = Math.max(spinSpeed, 24f);
            spin += spinSpeed;
            spinSpeed *= 0.94f;
            if (spinSpeed < 0.1f) spinSpeed = 0;
        }

        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return new CompoundTag(); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
