package com.realcraft.casting;

import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModParticles;
import com.realcraft.registry.ModRecipes;
import com.realcraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Smelter: melts ores, ingots, nuggets, scrap tools and sand into molten material.
 * Faucets drain it into casting tables.
 */
public class SmelterBlockEntity extends BlockEntity {
    public static final int SLOTS = 4;
    public static final int CAPACITY = 40 * Metal.INGOT;
    public static final int FUEL_CAP = 64000;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final int[] timers = new int[SLOTS];
    /** Molten contents in pouring order. */
    private final LinkedHashMap<String, Integer> tank = new LinkedHashMap<>();
    private int fuel, temperature = 20;
    private boolean dirty;

    public SmelterBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.SMELTER.get(), pos, state); }

    public ItemStack getSlot(int i) { return items.get(i); }
    public int getTimer(int i) { return timers[i]; }
    public int getFuel() { return fuel; }
    public int getTemperature() { return temperature; }
    public Map<String, Integer> getTank() { return tank; }
    public int totalMolten() { int t = 0; for (int v : tank.values()) t += v; return t; }

    @Nullable
    public MeltingRecipe recipeFor(ItemStack s) {
        if (level == null || s.isEmpty()) return null;
        for (RecipeHolder<MeltingRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipes.MELTING.get())) {
            if (h.value().input().test(s)) return h.value();
        }
        return null;
    }

    public boolean isFuel(ItemStack s) { return s.getBurnTime(RecipeType.SMELTING) > 0 && recipeFor(s) == null; }

    /** Adds fuel; returns true if accepted. */
    public boolean addFuel(ItemStack s) {
        int burn = s.getBurnTime(RecipeType.SMELTING);
        if (burn <= 0 || fuel + burn > FUEL_CAP) return false;
        fuel += burn;
        sync();
        return true;
    }

    /** Inserts as many items as fit; returns the inserted count. */
    public int insert(ItemStack s, boolean simulate) {
        if (recipeFor(s) == null) return 0;
        int left = s.getCount();
        for (int i = 0; i < SLOTS && left > 0; i++) {
            ItemStack cur = items.get(i);
            if (cur.isEmpty()) {
                int n = Math.min(left, s.getMaxStackSize());
                if (!simulate) items.set(i, s.copyWithCount(n));
                left -= n;
            } else if (ItemStack.isSameItemSameComponents(cur, s)) {
                int n = Math.min(left, cur.getMaxStackSize() - cur.getCount());
                if (!simulate) cur.grow(n);
                left -= n;
            }
        }
        int done = s.getCount() - left;
        if (done > 0 && !simulate) sync();
        return done;
    }

    public ItemStack takeLast() {
        for (int i = SLOTS - 1; i >= 0; i--) {
            if (!items.get(i).isEmpty()) {
                ItemStack r = items.get(i);
                items.set(i, ItemStack.EMPTY);
                timers[i] = 0;
                sync();
                return r;
            }
        }
        return ItemStack.EMPTY;
    }

    @Nullable
    public String firstMetal() { return tank.isEmpty() ? null : tank.keySet().iterator().next(); }

    /** Drains molten metal of the given kind (first in the tank). */
    public int drain(String metal, int max, boolean simulate) {
        Integer have = tank.get(metal);
        if (have == null) return 0;
        int n = Math.min(max, have);
        if (!simulate && n > 0) {
            if (have - n <= 0) tank.remove(metal); else tank.put(metal, have - n);
            dirty = true;
        }
        return n;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SmelterBlockEntity be) {
        boolean lit = be.fuel > 0;
        if (lit) be.fuel--;
        int target = lit ? 1250 : 20;
        int before = be.temperature;
        if (be.temperature < target) be.temperature = Math.min(target, be.temperature + 7);
        else if (be.temperature > target) be.temperature = Math.max(target, be.temperature - 3);
        if (before != be.temperature) be.dirty = true;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = be.items.get(i);
            if (s.isEmpty()) { be.timers[i] = 0; continue; }
            MeltingRecipe r = be.recipeFor(s);
            Metal m = r == null ? null : Metal.get(r.metal());
            if (m == null || be.temperature < m.meltTemp()) continue;
            if (be.totalMolten() + r.amount() > CAPACITY) continue;
            be.timers[i]++;
            be.dirty = true;
            if (be.timers[i] >= r.time()) {
                be.timers[i] = 0;
                s.shrink(1);
                if (s.isEmpty()) be.items.set(i, ItemStack.EMPTY);
                be.tank.merge(r.metal(), r.amount(), Integer::sum);
                level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.6f, 0.8f + level.random.nextFloat() * 0.4f);
                if (level instanceof ServerLevel sl)
                    sl.sendParticles(ModParticles.EMBER.get(), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.2, 0.05, 0.2, 0.02);
            }
        }
        if (level.getGameTime() % 10 == 0 && Alloying.step(level, be.tank, be.temperature) != null) {
            be.dirty = true;
            level.playSound(null, pos, SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 0.5f, 1.2f);
            if (level instanceof ServerLevel sl)
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 3, 0.2, 0.05, 0.2, 0);
        }
        if (lit && level.getGameTime() % 40 == 0) level.playSound(null, pos, ModSounds.get("forge_roar"), SoundSource.BLOCKS, 0.3f, 0.8f);
        if (state.getValue(BlockStateProperties.LIT) != be.fuel > 0) level.setBlock(pos, state.setValue(BlockStateProperties.LIT, be.fuel > 0), Block.UPDATE_ALL);
        if (be.dirty && level.getGameTime() % 5 == 0) { be.dirty = false; be.sync(); }
    }

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public void dropAll() {
        if (level == null) return;
        for (ItemStack s : items) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, s);
        items.clear();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        ContainerHelper.saveAllItems(tag, items, true, reg);
        tag.putIntArray("Timers", timers);
        tag.putInt("Fuel", fuel);
        tag.putInt("Temp", temperature);
        ListTag l = new ListTag();
        tank.forEach((k, v) -> { CompoundTag c = new CompoundTag(); c.putString("Metal", k); c.putInt("Amount", v); l.add(c); });
        tag.put("Tank", l);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        for (int i = 0; i < SLOTS; i++) items.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, reg);
        int[] t = tag.getIntArray("Timers");
        for (int i = 0; i < SLOTS && i < t.length; i++) timers[i] = t[i];
        fuel = tag.getInt("Fuel");
        temperature = tag.contains("Temp") ? tag.getInt("Temp") : 20;
        tank.clear();
        for (Tag x : tag.getList("Tank", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            tank.put(c.getString("Metal"), c.getInt("Amount"));
        }
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg) { CompoundTag t = new CompoundTag(); saveAdditional(t, reg); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
