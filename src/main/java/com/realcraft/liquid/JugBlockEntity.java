package com.realcraft.liquid;

import com.realcraft.data.LiquidStack;
import com.realcraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A placed clay jug holding up to 1000 mB of water, milk, honey or lava. */
public class JugBlockEntity extends BlockEntity {
    public static final int CAPACITY = 1000;
    private LiquidStack liquid = LiquidStack.EMPTY;
    /** client-side smoothed level for rendering */
    public float shownLevel;

    public JugBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.JUG.get(), pos, state); }

    public LiquidStack getLiquid() { return liquid; }

    public void setLiquid(LiquidStack l) { liquid = l; sync(); }

    public int fill(LiquidStack offer, boolean simulate) {
        if (offer.isMetal()) return 0;
        if (!liquid.isEmpty() && !liquid.id().equals(offer.id())) return 0;
        int n = Math.min(offer.amount(), CAPACITY - liquid.amount());
        if (n > 0 && !simulate) { liquid = new LiquidStack(offer.id(), liquid.amount() + n); sync(); }
        return Math.max(0, n);
    }

    public LiquidStack drain(String kind, int max, boolean simulate) {
        if (liquid.isEmpty() || (!kind.isEmpty() && !kind.equals(liquid.id()))) return LiquidStack.EMPTY;
        int n = Math.min(max, liquid.amount());
        LiquidStack out = new LiquidStack(liquid.id(), n);
        if (!simulate) { liquid = liquid.withAmount(liquid.amount() - n); sync(); }
        return out;
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput in) {
        LiquidStack l = in.get(com.realcraft.registry.ModComponents.LIQUID.get());
        if (l != null) liquid = l;
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putString("Liquid", liquid.id()); t.putInt("Amount", liquid.amount()); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); liquid = new LiquidStack(t.getString("Liquid"), t.getInt("Amount")); if (liquid.amount() <= 0) liquid = LiquidStack.EMPTY; }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
