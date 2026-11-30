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
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.SMELTER.get(), (be, side) -> new SmelterHandler(be));
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PACKAGE.get(), (be, side) -> be.handler);
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.STORAGE.get(), (be, side) -> new IItemHandler() {
            @Override public int getSlots() { return be.size(); }
            @Override public ItemStack getStackInSlot(int i) { return be.get(i); }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { return be.insert(i, s, sim); }
            @Override public ItemStack extractItem(int i, int n, boolean sim) { return be.extract(i, n, sim); }
            @Override public int getSlotLimit(int i) { return 64; }
            @Override public boolean isItemValid(int i, ItemStack s) { return be.type.filter.test(s); }
        });
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MACHINE.get(), (be, side) -> new IItemHandler() {
            @Override public int getSlots() { return 2; }
            @Override public ItemStack getStackInSlot(int i) { return i == 0 ? be.getInput() : be.getOutput(); }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { return i == 0 ? be.insert(s, sim) : s; }
            @Override public ItemStack extractItem(int i, int n, boolean sim) { return i == 1 ? be.extract(n, sim) : ItemStack.EMPTY; }
            @Override public int getSlotLimit(int i) { return 64; }
            @Override public boolean isItemValid(int i, ItemStack s) { return i == 0; }
        });
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CONVEYOR.get(), (be, side) -> new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int i) { return be.getItem(); }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) {
                if (s.isEmpty() || !be.getItem().isEmpty()) return s;
                if (!sim) be.accept(s.copyWithCount(1), be.getBlockState().getValue(com.realcraft.kinetic.KineticBlocks.FACING));
                return s.copyWithCount(s.getCount() - 1);
            }
            @Override public ItemStack extractItem(int i, int n, boolean sim) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int i) { return 1; }
            @Override public boolean isItemValid(int i, ItemStack s) { return true; }
        });
    }

    /** Hoppers feed ores/ingots into the smelter (and fuel from below/sides). */
    record SmelterHandler(com.realcraft.casting.SmelterBlockEntity be) implements IItemHandler {
        @Override public int getSlots() { return com.realcraft.casting.SmelterBlockEntity.SLOTS + 1; }
        @Override public ItemStack getStackInSlot(int slot) { return slot < com.realcraft.casting.SmelterBlockEntity.SLOTS ? be.getSlot(slot) : ItemStack.EMPTY; }
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return stack;
            if (slot == com.realcraft.casting.SmelterBlockEntity.SLOTS) {
                if (!be.isFuel(stack)) return stack;
                if (simulate) return stack.copyWithCount(stack.getCount() - 1);
                return be.addFuel(stack) ? stack.copyWithCount(stack.getCount() - 1) : stack;
            }
            int n = be.insert(stack, simulate);
            return n <= 0 ? stack : stack.copyWithCount(stack.getCount() - n);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == com.realcraft.casting.SmelterBlockEntity.SLOTS ? be.isFuel(stack) : be.recipeFor(stack) != null; }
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
