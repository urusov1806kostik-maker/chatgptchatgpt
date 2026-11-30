package com.realcraft.accessory;

import com.mojang.serialization.Codec;
import com.realcraft.jewelry.JewelryItem;
import com.realcraft.network.SyncAccessoriesPayload;
import com.realcraft.registry.ModAttachments;
import com.realcraft.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Player-worn craftsman gear: the belt, six belt tool loops, a pouch, and jewellery slots.
 * Stored as a player data attachment, synced to everyone who can see the player.
 */
public class Accessories {
    public static final int BELT = 0, TOOL0 = 1, TOOLS = 6, POUCH = 7, RING1 = 8, RING2 = 9, BRACELET = 10, NECK = 11, BROOCH = 12, CROWN = 13, SIZE = 14;

    public static final Codec<Accessories> CODEC = ItemStack.OPTIONAL_CODEC.listOf().xmap(Accessories::new, a -> new ArrayList<>(a.items));

    final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    public Accessories() {}

    public Accessories(List<ItemStack> l) {
        for (int i = 0; i < SIZE && i < l.size(); i++) items.set(i, l.get(i));
    }

    public static Accessories get(Player p) { return p.getData(ModAttachments.ACCESSORIES.get()); }

    public ItemStack get(int i) { return items.get(i); }

    public List<ItemStack> all() { return items; }

    public void set(int i, ItemStack s) { items.set(i, s); }

    public boolean hasBelt() { return !items.get(BELT).isEmpty(); }

    /** Which slot a given item may go to (-1 = none). */
    public static boolean allowed(int slot, ItemStack s) {
        if (s.isEmpty()) return true;
        if (slot == BELT) return s.is(ModItems.CRAFTSMANS_BELT.get());
        if (slot >= TOOL0 && slot < TOOL0 + TOOLS) return s.getMaxStackSize() == 1 && !(s.getItem() instanceof JewelryItem) && !s.is(ModItems.CRAFTSMANS_BELT.get());
        if (slot == POUCH) return s.is(ModItems.LEATHER_POUCH.get());
        if (s.getItem() instanceof JewelryItem j) return j.kind.slots().contains(slot);
        return false;
    }

    /** Server: equip a worn item from the hand into the first fitting free slot. Returns true if equipped. */
    public static boolean equip(ServerPlayer p, ItemStack s) {
        Accessories a = get(p);
        for (int i = 0; i < SIZE; i++) {
            if (i >= TOOL0 && i < TOOL0 + TOOLS) continue;
            if (a.items.get(i).isEmpty() && allowed(i, s)) {
                a.items.set(i, s.split(1));
                changed(p);
                return true;
            }
        }
        return false;
    }

    public static void changed(ServerPlayer p) {
        p.setData(ModAttachments.ACCESSORIES.get(), get(p));
        com.realcraft.jewelry.JewelryEffects.apply(p);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new SyncAccessoriesPayload(p.getId(), new ArrayList<>(get(p).items)));
    }
}
