package com.realcraft.casting;

import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModParticles;
import com.realcraft.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Faucet on the side of a smelter. Pours molten metal into the casting table below:
 * RMB = pour until the mold is full, Sneak+RMB = toggle automatic mode, a redstone signal also pours automatically.
 */
public class FaucetBlockEntity extends BlockEntity {
    public static final int RATE = 6;
    private boolean pouring, auto;
    private String streamMetal = "";
    private boolean streaming;

    public FaucetBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.FAUCET.get(), pos, state); }

    public boolean isStreaming() { return streaming; }
    public String getStreamMetal() { return streamMetal; }
    public boolean isAuto() { return auto; }

    public void startPour() { pouring = true; setChanged(); }

    public void toggleAuto() { auto = !auto; sync(); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FaucetBlockEntity be) {
        boolean powered = state.getValue(BlockStateProperties.POWERED);
        if (!be.pouring && !be.auto && !powered) { be.setStreaming(false, ""); return; }
        Direction out = state.getValue(HorizontalDirectionalBlock.FACING);
        BlockEntity src = level.getBlockEntity(pos.relative(out.getOpposite()));
        BlockEntity dst = level.getBlockEntity(pos.below());
        if (!(src instanceof SmelterBlockEntity smelter) || !(dst instanceof StationBlockEntity table)) {
            be.pouring = false;
            be.setStreaming(false, "");
            return;
        }
        // pour the first molten material the mold below accepts (a half-filled mold keeps its metal)
        String metal = null;
        int accept = 0;
        for (String m : smelter.getTank().keySet()) {
            int a = table.fillMetal(m, Math.min(RATE, smelter.drain(m, RATE, true)), true);
            if (a > 0) { metal = m; accept = a; break; }
        }
        if (metal == null || accept <= 0) {
            be.pouring = false;
            be.setStreaming(false, "");
            return;
        }
        int got = smelter.drain(metal, accept, false);
        table.fillMetal(metal, got, false);
        be.setStreaming(true, metal);
        if (level.getGameTime() % 8 == 0) level.playSound(null, pos, SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 0.35f, 1.4f);
        if (level instanceof ServerLevel sl && level.getGameTime() % 3 == 0) {
            var c = table.surfaceCenter();
            sl.sendParticles(ModParticles.EMBER.get(), pos.getX() + 0.5, c.y + 0.05, pos.getZ() + 0.5, 2, 0.08, 0.02, 0.08, 0.02);
        }
    }

    private void setStreaming(boolean s, String metal) {
        if (s != streaming || !metal.equals(streamMetal)) {
            streaming = s;
            streamMetal = metal;
            sync();
        }
    }

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        t.putBoolean("Pouring", pouring);
        t.putBoolean("Auto", auto);
        t.putBoolean("Streaming", streaming);
        t.putString("Metal", streamMetal);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        pouring = t.getBoolean("Pouring");
        auto = t.getBoolean("Auto");
        streaming = t.getBoolean("Streaming");
        streamMetal = t.getString("Metal");
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
