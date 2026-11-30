package com.realcraft.accessory;

import com.realcraft.registry.ModMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Belt, belt loops, pouch and jewellery slots of the player. */
public class AccessoriesMenu extends AbstractContainerMenu {
    public static final int[][] POS = {
            {26, 20},                                                // belt
            {62, 20}, {80, 20}, {98, 20}, {116, 20}, {134, 20}, {152, 20}, // tools
            {26, 44},                                                // pouch
            {62, 50}, {80, 50}, {98, 50}, {116, 50}, {134, 50}, {152, 50}  // ring ring bracelet neck brooch crown
    };
    private final Player player;
    private final Container wrap;

    public AccessoriesMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) { this(id, inv); }

    public AccessoriesMenu(int id, Inventory inv) {
        super(ModMenus.ACCESSORIES.get(), id);
        this.player = inv.player;
        Accessories a = Accessories.get(player);
        wrap = new Container() {
            @Override public int getContainerSize() { return Accessories.SIZE; }
            @Override public boolean isEmpty() { return a.all().stream().allMatch(ItemStack::isEmpty); }
            @Override public ItemStack getItem(int i) { return a.get(i); }
            @Override public ItemStack removeItem(int i, int n) { ItemStack r = a.get(i).split(n); setChanged(); return r; }
            @Override public ItemStack removeItemNoUpdate(int i) { ItemStack r = a.get(i); a.set(i, ItemStack.EMPTY); return r; }
            @Override public void setItem(int i, ItemStack s) { a.set(i, s); setChanged(); }
            @Override public void setChanged() { if (player instanceof ServerPlayer sp) Accessories.changed(sp); }
            @Override public boolean stillValid(Player p) { return true; }
            @Override public void clearContent() {}
            @Override public int getMaxStackSize() { return 1; }
        };
        for (int i = 0; i < Accessories.SIZE; i++) {
            final int idx = i;
            addSlot(new Slot(wrap, i, POS[i][0], POS[i][1]) {
                @Override public boolean mayPlace(ItemStack s) {
                    if (idx >= Accessories.TOOL0 && idx < Accessories.TOOL0 + Accessories.TOOLS && wrap.getItem(Accessories.BELT).isEmpty()) return false;
                    if (idx == Accessories.POUCH && wrap.getItem(Accessories.BELT).isEmpty()) return false;
                    return Accessories.allowed(idx, s);
                }
                @Override public boolean mayPickup(Player p) {
                    if (idx == Accessories.BELT) {
                        for (int t = 1; t <= Accessories.POUCH; t++) if (!wrap.getItem(t).isEmpty()) return false;
                    }
                    return true;
                }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) addSlot(new Slot(inv, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
        for (int x = 0; x < 9; x++) addSlot(new Slot(inv, x, 8 + x * 18, 142));
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index < Accessories.SIZE) {
            if (!moveItemStackTo(s, Accessories.SIZE, Accessories.SIZE + 36, true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int i = 0; i < Accessories.SIZE && !moved; i++) {
                Slot t = slots.get(i);
                if (!t.hasItem() && t.mayPlace(s)) { t.set(s.split(1)); moved = true; }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (s.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override public boolean stillValid(Player p) { return true; }
}
