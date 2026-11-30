package com.realcraft.accessory;

import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

/** 3×3 pouch inventory saved straight back into the pouch item. */
public class PouchMenu extends AbstractContainerMenu {
    private final InteractionHand hand;
    private final Player player;
    private final SimpleContainer box = new SimpleContainer(9) {
        @Override public void setChanged() { super.setChanged(); save(); }
    };

    public PouchMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) { this(id, inv, buf.readEnum(InteractionHand.class)); }

    public PouchMenu(int id, Inventory inv, InteractionHand hand) {
        super(ModMenus.POUCH.get(), id);
        this.hand = hand;
        this.player = inv.player;
        ItemContainerContents c = pouch().getOrDefault(ModComponents.POUCH.get(), ItemContainerContents.EMPTY);
        net.minecraft.core.NonNullList<ItemStack> l = net.minecraft.core.NonNullList.withSize(9, ItemStack.EMPTY);
        c.copyInto(l);
        for (int i = 0; i < 9; i++) box.setItem(i, l.get(i));
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) addSlot(new Slot(box, x + y * 3, 62 + x * 18, 17 + y * 18) {
            @Override public boolean mayPlace(ItemStack s) { return PouchItem.isSmallPart(s); }
        });
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) addSlot(new Slot(inv, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
        for (int x = 0; x < 9; x++) {
            final boolean locked = hand == InteractionHand.MAIN_HAND && x == inv.selected;
            addSlot(new Slot(inv, x, 8 + x * 18, 142) {
                @Override public boolean mayPickup(Player p) { return !locked; }
            });
        }
    }

    private ItemStack pouch() { return player.getItemInHand(hand); }

    private void save() {
        ItemStack p = pouch();
        if (!(p.getItem() instanceof PouchItem)) return;
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < 9; i++) l.add(box.getItem(i));
        p.set(ModComponents.POUCH.get(), ItemContainerContents.fromItems(l));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player p) {
        if (type == ClickType.SWAP && hand == InteractionHand.MAIN_HAND && button == p.getInventory().selected) return;
        super.clicked(slot, button, type, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index < 9) {
            if (!moveItemStackTo(s, 9, 45, true)) return ItemStack.EMPTY;
        } else {
            if (!PouchItem.isSmallPart(s) || !moveItemStackTo(s, 0, 9, false)) return ItemStack.EMPTY;
        }
        if (s.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override public boolean stillValid(Player p) { return pouch().getItem() instanceof PouchItem; }
}
