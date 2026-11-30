package com.realcraft.packaging;

import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A package standing in the world. Items are put in physically, then it is closed step by step (fold, tie, buckle,
 * cover, wrap or nail); a closed package can be labelled, sealed and gift wrapped, picked up with everything inside,
 * and opened again in place. All changes happen on the server; the client only animates.
 */
public class PackageBlockEntity extends BlockEntity {
    public final PackageType type;
    private final NonNullList<ItemStack> items;
    private int progress, openProgress;
    private String label = "", sender = "", recipient = "", seal = "";
    private boolean sealBroken;
    private int gift = -1;
    /** Set right before the block is removed by picking it up, so nothing is dropped twice. */
    boolean skipDrops;

    // client-side animation
    public float lid, lidO, fillShown, fillShownO;
    public long actionTime = -100, popTime = -100;
    public int actionKind;

    public PackageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PACKAGE.get(), pos, state);
        this.type = state.getBlock() instanceof PackageBlock b ? b.type : PackageType.CARDBOARD_BOX;
        this.items = NonNullList.withSize(type.slots, ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------------------------------ state

    public boolean isClosed() { return progress >= type.closeSteps; }
    public int closeProgress() { return progress; }
    public int openProgress() { return openProgress; }
    public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    public List<ItemStack> contents() { return items; }
    public String label() { return label; }
    public String sender() { return sender; }
    public String recipient() { return recipient; }

    public PackageInfo info() { return new PackageInfo(isClosed(), label, sender, recipient, seal, sealBroken, gift); }

    /** 0..1 how full the package is (by stacks). */
    public float fill() {
        float f = 0;
        for (ItemStack s : items) if (!s.isEmpty()) f += s.getCount() / (float) s.getMaxStackSize();
        return Math.min(1f, f / type.slots);
    }

    public int itemCount() { int n = 0; for (ItemStack s : items) n += s.getCount(); return n; }

    // ------------------------------------------------------------------------------------------ contents

    /** True if this stack may go in now (open, fits the type, bundles take one kind of item only). */
    public boolean canAccept(ItemStack s) {
        if (isClosed() || progress > 0 || !type.accepts(s)) return false;
        if (type.single) for (ItemStack in : items) if (!in.isEmpty() && !ItemStack.isSameItemSameComponents(in, s)) return false;
        return true;
    }

    /** Puts as much of the stack in as fits; returns what is left. */
    public ItemStack insert(ItemStack s, boolean simulate) {
        if (s.isEmpty() || !canAccept(s)) return s;
        ItemStack rest = s.copy();
        for (int pass = 0; pass < 2 && !rest.isEmpty(); pass++) {
            for (int i = 0; i < items.size() && !rest.isEmpty(); i++) {
                ItemStack in = items.get(i);
                if (pass == 0 && !in.isEmpty() && ItemStack.isSameItemSameComponents(in, rest)) {
                    int n = Math.min(rest.getCount(), in.getMaxStackSize() - in.getCount());
                    if (n > 0) { if (!simulate) in.grow(n); rest.shrink(n); }
                } else if (pass == 1 && in.isEmpty()) {
                    int n = Math.min(rest.getCount(), rest.getMaxStackSize());
                    if (!simulate) items.set(i, rest.copyWithCount(n));
                    rest.shrink(n);
                }
            }
        }
        if (!simulate && rest.getCount() != s.getCount()) changed();
        return rest;
    }

    /** Takes the last stack out (open packages only). */
    public ItemStack takeLast(int max) {
        if (isClosed() || progress > 0) return ItemStack.EMPTY;
        for (int i = items.size() - 1; i >= 0; i--) {
            ItemStack in = items.get(i);
            if (in.isEmpty()) continue;
            ItemStack r = in.split(Math.min(max, in.getCount()));
            if (in.isEmpty()) items.set(i, ItemStack.EMPTY);
            changed();
            return r;
        }
        return ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------------------------------ closing & opening

    /** One closing step done. Returns true when the package became closed. */
    public boolean stepClose() {
        progress = Math.min(type.closeSteps, progress + 1);
        openProgress = 0;
        if (level != null) level.blockEvent(worldPosition, getBlockState().getBlock(), 1, 1);
        changed();
        return isClosed();
    }

    /** One opening step done. Returns true when the package is open again. */
    public boolean stepOpen() {
        openProgress++;
        boolean done = openProgress >= type.openSteps();
        if (done) {
            progress = 0;
            openProgress = 0;
            if (!seal.isEmpty()) sealBroken = true;
            gift = -1;
        }
        if (level != null) level.blockEvent(worldPosition, getBlockState().getBlock(), done ? 2 : 1, done ? 0 : 2);
        changed();
        return done;
    }

    /** Undoes started closing (e.g. untying a knot before it is finished). */
    public void resetClosing() { progress = 0; openProgress = 0; changed(); }

    public void setLabel(String label, String sender, String recipient) {
        this.label = clip(label, PackageInfo.MAX_LABEL);
        this.sender = clip(sender, PackageInfo.MAX_NAME);
        this.recipient = clip(recipient, PackageInfo.MAX_NAME);
        changed();
    }

    public void setSeal(String by) { seal = clip(by, PackageInfo.MAX_NAME); sealBroken = false; changed(); }
    public void setGift(int dye) { gift = dye; changed(); }
    public boolean hasSeal() { return !seal.isEmpty() && !sealBroken; }
    public boolean isGift() { return gift >= 0; }

    static String clip(String s, int n) {
        s = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "").trim();
        return s.length() > n ? s.substring(0, n) : s;
    }

    // ------------------------------------------------------------------------------------------ item form

    /** The package as an item, with everything inside. */
    public ItemStack toItem() {
        ItemStack st = new ItemStack(getBlockState().getBlock().asItem());
        boolean any = !isEmpty();
        if (any) st.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        PackageInfo i = info();
        if (!i.isDefault()) st.set(ModComponents.PACKAGE.get(), i);
        if (any || isClosed()) st.set(DataComponents.MAX_STACK_SIZE, 1);
        return st;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput in) {
        super.applyImplicitComponents(in);
        for (int i = 0; i < items.size(); i++) items.set(i, ItemStack.EMPTY);
        ItemContainerContents c = in.get(DataComponents.CONTAINER);
        if (c != null) c.copyInto(items);
        PackageInfo i = in.getOrDefault(ModComponents.PACKAGE.get(), PackageInfo.EMPTY);
        progress = i.closed() ? type.closeSteps : 0;
        label = i.label(); sender = i.sender(); recipient = i.recipient(); seal = i.seal(); sealBroken = i.sealBroken(); gift = i.gift();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder b) {
        super.collectImplicitComponents(b);
        if (!isEmpty()) b.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        if (!info().isDefault()) b.set(ModComponents.PACKAGE.get(), info());
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Items"); tag.remove("Progress"); tag.remove("Label"); tag.remove("Sender"); tag.remove("Recipient");
        tag.remove("Seal"); tag.remove("SealBroken"); tag.remove("Gift");
    }

    /** Called when the block goes away without being picked up: a closed package drops whole, an open one spills. */
    void dropOnRemoval(Level level, BlockPos pos) {
        if (skipDrops) return;
        if (isClosed()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, toItem());
        } else {
            for (ItemStack s : items) if (!s.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, s.copy());
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, new ItemStack(getBlockState().getBlock().asItem()));
        }
        for (int i = 0; i < items.size(); i++) items.set(i, ItemStack.EMPTY);
        skipDrops = true;
    }

    // ------------------------------------------------------------------------------------------ hoppers / pipes

    public final IItemHandler handler = new IItemHandler() {
        @Override public int getSlots() { return items.size(); }
        @Override public ItemStack getStackInSlot(int slot) { return items.get(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack s, boolean sim) { return insert(s, sim); }
        @Override public ItemStack extractItem(int slot, int amount, boolean sim) {
            if (isClosed() || progress > 0 || slot < 0 || slot >= items.size()) return ItemStack.EMPTY;
            ItemStack in = items.get(slot);
            if (in.isEmpty()) return ItemStack.EMPTY;
            ItemStack r = in.copyWithCount(Math.min(amount, in.getCount()));
            if (!sim) { in.shrink(r.getCount()); if (in.isEmpty()) items.set(slot, ItemStack.EMPTY); changed(); }
            return r;
        }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack s) { return canAccept(s); }
    };

    // ------------------------------------------------------------------------------------------ sync & animation

    void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, PackageBlockEntity be) {
        be.lidO = be.lid;
        float target = be.isClosed() ? 1f : be.progress / (float) be.type.closeSteps;
        be.lid += (target - be.lid) * 0.25f;
        be.fillShownO = be.fillShown;
        be.fillShown += (be.fill() - be.fillShown) * 0.15f;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (level != null && level.isClientSide) {
            if (id == 1) { actionTime = level.getGameTime(); actionKind = param; }
            if (id == 2) { popTime = level.getGameTime(); actionTime = level.getGameTime(); actionKind = 2; }
        }
        return id == 1 || id == 2 || super.triggerEvent(id, param);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        ContainerHelper.saveAllItems(t, items, r);
        t.putInt("Progress", progress);
        t.putInt("OpenProgress", openProgress);
        t.putString("Label", label);
        t.putString("Sender", sender);
        t.putString("Recipient", recipient);
        t.putString("Seal", seal);
        t.putBoolean("SealBroken", sealBroken);
        t.putInt("Gift", gift);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        for (int i = 0; i < items.size(); i++) items.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(t, items, r);
        progress = t.getInt("Progress");
        openProgress = t.getInt("OpenProgress");
        label = t.getString("Label");
        sender = t.getString("Sender");
        recipient = t.getString("Recipient");
        seal = t.getString("Seal");
        sealBroken = t.getBoolean("SealBroken");
        gift = t.contains("Gift") ? t.getInt("Gift") : -1;
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Nullable @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    /** Names of the first few kinds of item inside, for labels and tooltips. */
    public static List<ItemStack> summary(List<ItemStack> items) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            boolean merged = false;
            for (ItemStack o : out) if (ItemStack.isSameItemSameComponents(o, s)) { o.grow(s.getCount()); merged = true; break; }
            if (!merged) out.add(s.copy());
        }
        return out;
    }
}
