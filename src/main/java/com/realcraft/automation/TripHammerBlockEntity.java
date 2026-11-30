package com.realcraft.automation;

import com.realcraft.registry.ModBlockEntities;
import com.realcraft.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TripHammerBlockEntity extends BlockEntity {
    private ItemStack tool = ItemStack.EMPTY;
    public long strikeTime = -100;

    public TripHammerBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.TRIP_HAMMER.get(), pos, state); }

    public ItemStack getTool() { return tool; }

    public void setTool(ItemStack t) {
        tool = t;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public void strike() {
        if (level == null || level.isClientSide || tool.isEmpty()) return;
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);
        if (level.getBlockEntity(worldPosition.below()) instanceof StationBlockEntity st) {
            st.applyWork(null, tool, 1f, false);
            if (tool.isEmpty()) setTool(ItemStack.EMPTY);
            else setChanged();
        } else {
            level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f, 1.2f);
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == 1) {
            if (level != null && level.isClientSide) strikeTime = level.getGameTime();
            return true;
        }
        return super.triggerEvent(id, param);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        if (!tool.isEmpty()) tag.put("Tool", tool.save(reg));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        tool = tag.contains("Tool") ? ItemStack.parseOptional(reg, tag.getCompound("Tool")) : ItemStack.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        CompoundTag t = new CompoundTag();
        saveAdditional(t, reg);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
