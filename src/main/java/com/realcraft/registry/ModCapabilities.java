package com.realcraft.registry;

import com.realcraft.station.StationBlockEntity;
import com.realcraft.station.StationType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;

/** Hopper / pipe access to stations: insert into the work slots, extract finished products. */
public final class ModCapabilities {
    private ModCapabilities() {}

    public static void register(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.STATION.get(), (be, side) -> new Handler(be));
    }

    record Handler(StationBlockEntity be) implements IItemHandler {
        @Override public int getSlots() { return be.type.slots + 1; }

        @Override
        public ItemStack getStackInSlot(int slot) { return slot == be.type.slots ? be.getOutput() : be.getSlot(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || slot >= be.type.slots || be.type == StationType.GROUND_SPOT) return stack;
            int cell = be.type.isGrid() ? slot : -1;
            if (be.type.isGrid() && !be.getSlot(slot).isEmpty()) return stack;
            if (!be.type.isGrid() && !be.getSlot(slot).isEmpty() && !ItemStack.isSameItemSameComponents(be.getSlot(slot), stack)) return stack;
            int n = simulate ? Math.min(be.place(stack, 1, cell, true), stack.getCount()) : be.place(stack, be.type.isGrid() ? 1 : stack.getCount(), cell, false);
            if (simulate && n > 0 && !be.type.isGrid()) n = Math.min(stack.getCount(), stack.getMaxStackSize() - be.getSlot(slot).getCount());
            if (n <= 0) return stack;
            return stack.copyWithCount(stack.getCount() - n);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == be.type.slots) return be.extractOutput(amount, simulate);
            return be.extractFinished(slot, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) { return be.type.isGrid() && slot < 9 ? 1 : 64; }

        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot < be.type.slots && be.canAccept(stack); }
    }
}
