package com.realcraft.storage;

import com.realcraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class StorageBlockEntity extends BlockEntity {
    public final StorageType type;
    private final NonNullList<ItemStack> items;
    private int paint = -1, coverage;

    public StorageBlockEntity(BlockPos p, BlockState s) {
        super(ModBlockEntities.STORAGE.get(), p, s);
        this.type = ((StorageBlock) s.getBlock()).type;
        this.items = NonNullList.withSize(type.slots, ItemStack.EMPTY);
    }

    public ItemStack get(int i) { return items.get(i); }
    public int size() { return items.size(); }
    public int paintColor() { return paint; }
    public int paintCoverage() { return coverage; }

    public void paint(DyeColor c) {
        coverage = paint == c.getId() ? Math.min(3, coverage + 1) : 1;
        paint = c.getId();
        sync();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL_IMMEDIATE);
    }

    /** Inserts one stack into slot i (or the first free slot when i < 0). Returns what is left. */
    public ItemStack insert(int i, ItemStack s, boolean simulate) {
        if (s.isEmpty() || !type.filter.test(s)) return s;
        int max = type == StorageType.PARTS_CRATE || type == StorageType.PRODUCE_BASKET || type == StorageType.INGOT_RACK || type == StorageType.WOOD_RACK
                || type == StorageType.SHELF ? s.getMaxStackSize() : 1;
        int from = i < 0 ? 0 : i, to = i < 0 ? items.size() : i + 1;
        ItemStack rest = s.copy();
        for (int k = from; k < to && !rest.isEmpty(); k++) {
            ItemStack cur = items.get(k);
            if (cur.isEmpty()) {
                int n = Math.min(max, rest.getCount());
                if (!simulate) items.set(k, rest.copyWithCount(n));
                rest.shrink(n);
            } else if (ItemStack.isSameItemSameComponents(cur, rest) && cur.getCount() < Math.min(max, cur.getMaxStackSize())) {
                int n = Math.min(Math.min(max, cur.getMaxStackSize()) - cur.getCount(), rest.getCount());
                if (!simulate) cur.grow(n);
                rest.shrink(n);
            }
        }
        if (!simulate && rest.getCount() != s.getCount()) sync();
        return rest;
    }

    public ItemStack extract(int i, int n, boolean simulate) {
        if (i < 0 || i >= items.size() || items.get(i).isEmpty()) return ItemStack.EMPTY;
        ItemStack r = items.get(i).copyWithCount(Math.min(n, items.get(i).getCount()));
        if (!simulate) { items.get(i).shrink(r.getCount()); if (items.get(i).isEmpty()) items.set(i, ItemStack.EMPTY); sync(); }
        return r;
    }

    public void dropAll() {
        for (ItemStack s : items) Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, s);
        items.clear();
    }

    void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        ContainerHelper.saveAllItems(t, items, true, r);
        t.putInt("Paint", paint);
        t.putInt("Coverage", coverage);
    }

    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        for (int i = 0; i < items.size(); i++) items.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(t, items, r);
        paint = t.contains("Paint") ? t.getInt("Paint") : -1;
        coverage = t.getInt("Coverage");
        if (level != null && level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL_IMMEDIATE);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
