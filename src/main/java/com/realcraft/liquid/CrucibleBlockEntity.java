package com.realcraft.liquid;

import com.realcraft.casting.MeltingRecipe;
import com.realcraft.casting.Metal;
import com.realcraft.data.LiquidStack;
import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A clay crucible: set it on a lit forge, smelter, campfire, fire, magma or lava. Metal melts inside (one kind at a time),
 * is scooped with a ladle and poured into molds.
 */
public class CrucibleBlockEntity extends BlockEntity {
    public static final int CAPACITY = 900;
    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private final int[] timers = new int[2];
    private LiquidStack metal = LiquidStack.EMPTY;
    private int temperature = 20, heatSource;

    public CrucibleBlockEntity(BlockPos p, BlockState s) { super(ModBlockEntities.CRUCIBLE.get(), p, s); }

    public LiquidStack getMetal() { return metal; }
    public int getTemperature() { return temperature; }
    public ItemStack getSlot(int i) { return items.get(i); }
    public int getTimer(int i) { return timers[i]; }

    MeltingRecipe recipe(ItemStack s) {
        if (level == null || s.isEmpty()) return null;
        for (RecipeHolder<MeltingRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipes.MELTING.get())) if (h.value().input().test(s)) return h.value();
        return null;
    }

    public int insert(ItemStack s, boolean simulate) {
        if (recipe(s) == null) return 0;
        for (int i = 0; i < 2; i++) {
            ItemStack cur = items.get(i);
            if (cur.isEmpty() || ItemStack.isSameItemSameComponents(cur, s)) {
                int n = Math.min(s.getCount(), s.getMaxStackSize() - cur.getCount());
                if (n <= 0) continue;
                if (!simulate) { if (cur.isEmpty()) items.set(i, s.copyWithCount(n)); else cur.grow(n); sync(); }
                return n;
            }
        }
        return 0;
    }

    public ItemStack takeLast() {
        for (int i = 1; i >= 0; i--) if (!items.get(i).isEmpty()) { ItemStack r = items.get(i); items.set(i, ItemStack.EMPTY); timers[i] = 0; sync(); return r; }
        return ItemStack.EMPTY;
    }

    public int fillMetal(String m, int amount, boolean simulate) {
        if (!metal.isEmpty() && !metal.metal().equals(m)) return 0;
        int n = Math.min(amount, CAPACITY - metal.amount());
        if (n > 0 && !simulate) { metal = new LiquidStack("metal:" + m, metal.amount() + n); sync(); }
        return Math.max(0, n);
    }

    public LiquidStack drainAny(String kind, int max, boolean simulate) {
        if (metal.isEmpty() || (!kind.isEmpty() && !kind.equals(metal.id()))) return LiquidStack.EMPTY;
        int n = Math.min(max, metal.amount());
        LiquidStack out = new LiquidStack(metal.id(), n);
        if (!simulate) { metal = metal.withAmount(metal.amount() - n); sync(); }
        return out;
    }

    private int sourceHeat() {
        BlockState b = level.getBlockState(worldPosition.below());
        if (b.hasProperty(BlockStateProperties.LIT) && b.getValue(BlockStateProperties.LIT)) return b.getBlock() instanceof CampfireBlock ? 900 : 1250;
        if (b.is(Blocks.LAVA) || b.is(Blocks.LAVA_CAULDRON)) return 1200;
        if (b.is(Blocks.MAGMA_BLOCK) || b.is(BlockTagsFire.FIRES)) return 900;
        return 20;
    }

    private static final class BlockTagsFire { static final net.minecraft.tags.TagKey<Block> FIRES = net.minecraft.tags.BlockTags.FIRE; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrucibleBlockEntity be) {
        if (level.getGameTime() % 20 == 0) be.heatSource = be.sourceHeat();
        int target = be.heatSource;
        int before = be.temperature;
        be.temperature += Integer.signum(target - be.temperature) * Math.min(Math.abs(target - be.temperature), target > be.temperature ? 6 : 3);
        boolean ch = before != be.temperature;
        for (int i = 0; i < 2; i++) {
            ItemStack s = be.items.get(i);
            if (s.isEmpty()) { be.timers[i] = 0; continue; }
            MeltingRecipe r = be.recipe(s);
            Metal m = r == null ? null : Metal.get(r.metal());
            if (m == null || be.temperature < m.meltTemp()) continue;
            if (!be.metal.isEmpty() && !be.metal.metal().equals(r.metal())) continue;
            if (be.metal.amount() + r.amount() > CAPACITY) continue;
            if (++be.timers[i] >= r.time()) {
                be.timers[i] = 0;
                s.shrink(1);
                if (s.isEmpty()) be.items.set(i, ItemStack.EMPTY);
                be.metal = new LiquidStack("metal:" + r.metal(), be.metal.amount() + r.amount());
                level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.5f, 1.2f);
            }
            ch = true;
        }
        if (ch && level.getGameTime() % 5 == 0) be.sync();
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
        t.putIntArray("Timers", timers);
        t.putString("Metal", metal.id());
        t.putInt("Amount", metal.amount());
        t.putInt("Temp", temperature);
    }

    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        items.set(0, ItemStack.EMPTY); items.set(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(t, items, r);
        int[] tm = t.getIntArray("Timers");
        for (int i = 0; i < 2 && i < tm.length; i++) timers[i] = tm[i];
        metal = new LiquidStack(t.getString("Metal"), t.getInt("Amount"));
        if (metal.amount() <= 0) metal = LiquidStack.EMPTY;
        temperature = t.contains("Temp") ? t.getInt("Temp") : 20;
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
