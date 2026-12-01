package com.realcraft.station;

import com.realcraft.item.RealToolItem;
import com.realcraft.item.TongsItem;
import com.realcraft.item.Tools;
import com.realcraft.recipe.RecipeIndex;
import com.realcraft.recipe.WorkingRecipe;
import com.realcraft.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.*;

/**
 * The single block entity behind every RealCraft station.
 * All mutations happen server side; clients only render the synced state.
 */
public class StationBlockEntity extends BlockEntity {
    public static final int EVENT_STRIKE = 1;
    public static final int EVENT_COMPLETE = 2;
    public static final int BREW_TIME = 200;
    public static final int FUEL_CAP = 32000;
    private static final Map<UUID, Long> LAST_WORK = new HashMap<>();

    public final StationType type;
    private final NonNullList<ItemStack> items;
    private ItemStack output = ItemStack.EMPTY;
    private float progress;
    private String planKey = "";
    private int selected;
    // heat stations
    private int fuel, fuelMax, temperature = Heat.AMBIENT, bellows;
    private final int[] timers;
    private final Item[] timerItem;
    private int brew;   // stove pot / alchemy / casting progress
    private int water;  // quench tub
    // placement acceleration
    private long lastPlaceTime;
    private int placeStreak;
    private boolean syncDirty;
    // ---- Advanced Crafting Expansion
    public static final int MAX_CONDITION = 200;
    private int condition = MAX_CONDITION, tier;
    private int strokes, goodStrokes;
    private long lastStrokeTime;
    private String helperName = "";
    private long helperUntil;
    private int clamp;
    private ItemStack blueprint = ItemStack.EMPTY;
    @Nullable private com.realcraft.data.Engraving pendingEngraving;
    private int quenchTarget = -1;

    @Nullable private List<WorkPlan> cachedPlans;
    // free layout: where each stack lies on the surface (local, facing north)
    private final float[] posX, posZ;
    private final boolean[] hasPos;
    private float aimX, aimZ;
    private boolean aimSet;
    // metal casting (casting table + faucet)
    private String castMetal = "";
    private int castAmount, castNeed, castCool, castTime;

    // ---- client animation state
    public long strikeTime = -100;
    public int lastAction;
    public float spin, spinO, spinSpeed;
    public long completeTime = -100;

    public StationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STATION.get(), pos, state);
        this.type = ((StationBlock) state.getBlock()).type;
        this.items = NonNullList.withSize(type.slots, ItemStack.EMPTY);
        this.timers = new int[type.slots];
        this.timerItem = new Item[type.slots];
        this.posX = new float[type.slots];
        this.posZ = new float[type.slots];
        this.hasPos = new boolean[type.slots];
    }

    // =====================================================================================
    // Free layout
    // =====================================================================================

    /** Local (north-facing) surface coordinates of a world hit, {x, z} relative to the block centre. */
    public float[] localHit(Vec3 world) {
        Vec3 loc = world.subtract(worldPosition.getX() + 0.5, 0, worldPosition.getZ() + 0.5);
        Direction facing = getBlockState().getValue(StationBlock.FACING);
        double lx, lz;
        switch (facing) {
            case SOUTH -> { lx = -loc.x; lz = -loc.z; }
            case WEST -> { lx = -loc.z; lz = loc.x; }
            case EAST -> { lx = loc.z; lz = -loc.x; }
            default -> { lx = loc.x; lz = loc.z; }
        }
        return new float[]{(float) lx, (float) lz};
    }

    /** Where the next placed item will land (clamped to the work surface). */
    public void setAim(Vec3 worldHit) {
        float[] l = localHit(worldHit);
        float[] b = type.bounds();
        aimX = Math.max(-b[0], Math.min(b[0], l[0]));
        aimZ = Math.max(-b[1], Math.min(b[1], l[1]));
        aimSet = type.freeLayout();
    }

    public void clearAim() { aimSet = false; }

    /** Position of a slot on the surface, {x, z} local. */
    public float[] slotPos(int i) {
        if (i >= 0 && i < hasPos.length && hasPos[i]) return new float[]{posX[i], posZ[i]};
        return type.slotOffset(i);
    }

    /** The stack nearest to where the player points (grid: the cell). -1 if nothing is close. */
    public int slotAt(BlockHitResult hit) {
        if (type.isGrid()) return cellFromHit(hit);
        float[] l = localHit(hit.getLocation());
        int best = -1;
        double bd = 0.3 * 0.3;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).isEmpty()) continue;
            float[] p = slotPos(i);
            double d = (p[0] - l[0]) * (p[0] - l[0]) + (p[1] - l[1]) * (p[1] - l[1]);
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    // =====================================================================================
    // Accessors
    // =====================================================================================

    public ItemStack getSlot(int i) { return i >= 0 && i < items.size() ? items.get(i) : ItemStack.EMPTY; }
    public ItemStack getOutput() { return output; }
    public float getProgress() { return progress; }
    public int getFuel() { return fuel; }
    public int getFuelMax() { return fuelMax; }
    public int getTemperature() { return temperature; }
    public int getWater() { return water; }
    public int getBrew() { return brew; }
    public int getTimer(int i) { return timers[i]; }
    public boolean isEmpty() { return output.isEmpty() && nonEmptyStacks().isEmpty() && blueprint.isEmpty(); }

    public int getCondition() { return condition; }
    public int getTier() { return tier; }
    public int getClamp() { return clamp; }
    public boolean isClamped() { return clamp >= 4; }
    public ItemStack getBlueprint() { return blueprint; }
    public boolean hasHelper() { return level != null && level.getGameTime() < helperUntil && !helperName.isEmpty(); }
    public String getHelperName() { return helperName; }
    @Nullable public com.realcraft.data.Engraving getPendingEngraving() { return pendingEngraving; }

    /** Cooperative crafting: another player holds the workpiece. */
    public void addHelper(Player p) {
        if (!com.realcraft.RCConfig.COOP.get() || level == null) return;
        boolean was = hasHelper();
        helperName = p.getGameProfile().getName();
        helperUntil = level.getGameTime() + 12;
        if (!was) sync();
    }

    public void setPendingEngraving(com.realcraft.data.Engraving e) {
        pendingEngraving = e;
        cachedPlans = null;
        sync();
    }

    /** Water from jugs / buckets: 333 mB per level. */
    public int fillWaterMb(int amount, boolean simulate) {
        if (type != StationType.QUENCH_TUB || water >= 3 || amount < 333) return 0;
        if (!simulate) { water++; sync(); }
        return 333;
    }

    /** Fills one empty glass bottle on the alchemy table with 250 mB of water. */
    public int fillBottlesMb(int amount, boolean simulate) {
        if (type != StationType.ALCHEMY_TABLE || amount < 250) return 0;
        for (int i = 0; i < 3; i++) if (items.get(i).is(Items.GLASS_BOTTLE)) {
            if (!simulate) { items.set(i, PotionContents.createItemStack(Items.POTION, Potions.WATER)); contentsChanged(); }
            return 250;
        }
        return 0;
    }

    /** A mixer machine stirs the pot / alchemy table. */
    public void machineStir() { if (level != null && !level.isClientSide) stir(); }

    public List<ItemStack> nonEmptyStacks() {
        List<ItemStack> l = new ArrayList<>();
        for (ItemStack s : items) if (!s.isEmpty()) l.add(s);
        return l;
    }

    public List<WorkPlan> getPlans() {
        if (cachedPlans == null) cachedPlans = level == null ? List.of() : PlanFinder.find(this, level);
        return cachedPlans;
    }

    /** Selects the plan producing the given item (used by tests and automation). Returns false if none. */
    public boolean selectResult(Item item) {
        List<WorkPlan> p = getPlans();
        for (int i = 0; i < p.size(); i++) {
            if (p.get(i).result().is(item)) { selected = i; progress = 0; planKey = ""; return true; }
        }
        return false;
    }

    /** Selects the first plan the held tool can perform if the current one needs something else. */
    public void selectForTool(ItemStack held) {
        List<WorkPlan> p = getPlans();
        WorkPlan cur = currentPlan();
        if (cur == null || cur.toolMatches(held)) return;
        for (int i = 0; i < p.size(); i++) {
            if (p.get(i).toolMatches(held)) { selected = i; progress = 0; planKey = ""; return; }
        }
    }

    @Nullable
    public WorkPlan currentPlan() {
        List<WorkPlan> p = getPlans();
        if (p.isEmpty()) return null;
        return p.get(Math.floorMod(selected, p.size()));
    }

    public int selectedIndex() { List<WorkPlan> p = getPlans(); return p.isEmpty() ? 0 : Math.floorMod(selected, p.size()); }

    private void contentsChanged() {
        cachedPlans = null;
        sync();
    }

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // =====================================================================================
    // Inventory mutation helpers (server)
    // =====================================================================================

    public void shrinkSlot(int i, int n) {
        ItemStack s = items.get(i);
        if (s.isEmpty()) return;
        s.shrink(n);
        if (s.isEmpty()) items.set(i, ItemStack.EMPTY);
    }

    public void replaceSlot(int i, ItemStack s) { items.set(i, s); }

    public void putRemainder(int i, ItemStack rem) {
        if (items.get(i).isEmpty()) items.set(i, rem.copy());
        else popOut(rem.copy());
    }

    /** Consumes {@code k} times the counted ingredients, returning container items (buckets, molds) to the station. */
    public void consumeIngredients(List<SizedIngredient> ings, int k) {
        List<ItemStack> remainders = new ArrayList<>();
        for (SizedIngredient ing : ings) {
            int need = ing.count() * k;
            for (int i = 0; i < items.size() && need > 0; i++) {
                ItemStack s = items.get(i);
                if (s.isEmpty() || !ing.ingredient().test(s)) continue;
                int take = Math.min(need, s.getCount());
                if (s.hasCraftingRemainingItem()) {
                    ItemStack rem = s.getCraftingRemainingItem();
                    for (int n = 0; n < take; n++) remainders.add(rem.copy());
                }
                s.shrink(take);
                need -= take;
                if (s.isEmpty()) items.set(i, ItemStack.EMPTY);
            }
        }
        for (ItemStack rem : remainders) {
            ItemStack left = insertInto(rem, true);
            if (!left.isEmpty()) popOut(left);
        }
    }

    /** Merges into matching slots / empty slots, returns what didn't fit. */
    private ItemStack insertInto(ItemStack stack, boolean anySlot) {
        ItemStack s = stack.copy();
        for (int i = 0; i < items.size() && !s.isEmpty(); i++) {
            ItemStack cur = items.get(i);
            if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, s)) {
                int room = cur.getMaxStackSize() - cur.getCount();
                int n = Math.min(room, s.getCount());
                cur.grow(n);
                s.shrink(n);
            }
        }
        for (int i = 0; i < items.size() && !s.isEmpty(); i++) {
            if (items.get(i).isEmpty()) { items.set(i, s.copy()); s = ItemStack.EMPTY; }
        }
        return s;
    }

    public void popOut(ItemStack stack) {
        if (level == null || stack.isEmpty()) return;
        Block.popResource(level, worldPosition.above(), stack);
    }

    public boolean canAccept(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (Heat.isHot(stack) && !type.acceptsHot()) return false;
        if (stack.getItem() instanceof TongsItem) return false;
        if (type.isVise() && !items.get(0).isEmpty()) return false;
        return switch (type) {
            case FORGE -> stack.is(ModTags.HEATABLE) || (level != null && RecipeIndex.singleInput(level.getRecipeManager(), StationType.FORGE, stack) != null);
            case QUENCH_TUB -> true;
            default -> true;
        };
    }

    private boolean isBottle(ItemStack s) {
        return s.is(Items.GLASS_BOTTLE) || s.is(Items.POTION) || s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION);
    }

    /**
     * Places up to {@code amount} items from {@code src} on the station.
     * @param cell target grid cell for grid stations (-1 = first free)
     * @return number of items placed
     */
    public int place(ItemStack src, int amount, int cell, boolean simulate) {
        if (!canAccept(src)) return 0;
        if (type.isGrid()) {
            int target = cell;
            if (target < 0 || !items.get(target).isEmpty()) {
                target = -1;
                for (int i = 0; i < 9; i++) if (items.get(i).isEmpty()) { target = i; break; }
            }
            if (target < 0 || !items.get(target).isEmpty()) return 0;
            if (!simulate) { items.set(target, src.copyWithCount(1)); contentsChanged(); }
            return 1;
        }
        if (type == StationType.ALCHEMY_TABLE) {
            if (isBottle(src)) {
                for (int i = 0; i < 3; i++) if (items.get(i).isEmpty()) {
                    if (!simulate) { items.set(i, src.copyWithCount(1)); contentsChanged(); }
                    return 1;
                }
                return 0;
            }
            ItemStack ing = items.get(3);
            if (!ing.isEmpty() && !ItemStack.isSameItemSameComponents(ing, src)) return 0;
            int n = Math.min(amount, src.getMaxStackSize() - ing.getCount());
            if (n <= 0) return 0;
            if (!simulate) {
                if (ing.isEmpty()) items.set(3, src.copyWithCount(n)); else ing.grow(n);
                contentsChanged();
            }
            return n;
        }
        if (type == StationType.QUENCH_TUB || type == StationType.SMITHING_ANVIL && Heat.isHot(src)) {
            // only one workpiece stack at a time in the tub
            if (type == StationType.QUENCH_TUB && !items.get(0).isEmpty() && !ItemStack.isSameItemSameComponents(items.get(0), src)) return 0;
        }
        int placed = 0;
        ItemStack probe = src.copyWithCount(1);
        for (int n = 0; n < amount; n++) {
            boolean ok = false;
            for (int i = 0; i < items.size(); i++) {
                ItemStack cur = items.get(i);
                if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, probe) && cur.getCount() < cur.getMaxStackSize()) {
                    if (!simulate) cur.grow(1);
                    ok = true;
                    break;
                }
            }
            if (!ok) {
                for (int i = 0; i < items.size(); i++) {
                    if (items.get(i).isEmpty()) {
                        if (!simulate) {
                            items.set(i, probe.copy());
                            hasPos[i] = aimSet;
                            if (aimSet) { posX[i] = aimX; posZ[i] = aimZ; }
                        }
                        ok = true;
                        break;
                    }
                }
            }
            if (!ok) break;
            placed++;
            if (simulate) break;
        }
        if (placed > 0 && !simulate) {
            for (int i = 0; i < timers.length; i++) if (items.get(i).isEmpty()) timers[i] = 0;
            contentsChanged();
        }
        return placed;
    }

    /** Removes the output, or the targeted / last stack. */
    public ItemStack take(int preferredCell) {
        ItemStack r;
        if (!output.isEmpty()) {
            r = output;
            output = ItemStack.EMPTY;
        } else {
            int idx = -1;
            if (preferredCell >= 0 && preferredCell < items.size() && !items.get(preferredCell).isEmpty()) idx = preferredCell;
            for (int i = items.size() - 1; i >= 0 && idx < 0; i--) if (!items.get(i).isEmpty()) idx = i;
            if (idx < 0) {
                if (blueprint.isEmpty()) return ItemStack.EMPTY;
                r = blueprint;
                blueprint = ItemStack.EMPTY;
                contentsChanged();
                return r;
            }
            r = items.get(idx);
            clamp = 0;
            items.set(idx, ItemStack.EMPTY);
            timers[idx] = 0;
            hasPos[idx] = false;
            if (castAmount > 0 && castCool == 0 && findCast(castMetal) == null) resetCast();
        }
        progress = 0;
        planKey = "";
        contentsChanged();
        return r;
    }

    public ItemStack peekTake(int preferredCell) {
        if (!output.isEmpty()) return output;
        if (nonEmptyStacks().isEmpty()) return blueprint;
        if (preferredCell >= 0 && preferredCell < items.size() && !items.get(preferredCell).isEmpty()) return items.get(preferredCell);
        for (int i = items.size() - 1; i >= 0; i--) if (!items.get(i).isEmpty()) return items.get(i);
        return ItemStack.EMPTY;
    }

    // =====================================================================================
    // Player interaction
    // =====================================================================================

    public int cellFromHit(BlockHitResult hit) {
        if (!type.isGrid()) return -1;
        Vec3 loc = hit.getLocation().subtract(worldPosition.getX() + 0.5, 0, worldPosition.getZ() + 0.5);
        Direction facing = getBlockState().getValue(StationBlock.FACING);
        // rotate world offset into local (north-facing) space
        double lx, lz;
        switch (facing) {
            case SOUTH -> { lx = -loc.x; lz = -loc.z; }
            case WEST -> { lx = -loc.z; lz = loc.x; }
            case EAST -> { lx = loc.z; lz = -loc.x; }
            default -> { lx = loc.x; lz = loc.z; }
        }
        int cx = Math.max(0, Math.min(2, (int) Math.floor((lx + 0.39) / 0.26)));
        int cz = Math.max(0, Math.min(2, (int) Math.floor((lz + 0.39) / 0.26)));
        return cz * 3 + cx;
    }

    /** Right click (both sides). Mutations only happen server side. */
    public ItemInteractionResult interact(Player player, InteractionHand hand, ItemStack held, BlockHitResult hit) {
        boolean client = level.isClientSide;

        // --- liquids are handled by the jug / ladle items themselves
        if (held.getItem() instanceof com.realcraft.liquid.JugItem || held.getItem() instanceof com.realcraft.liquid.LadleItem)
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;

        // --- maintenance & upgrades
        if (held.is(ModItems.MAINTENANCE_KIT.get()) && com.realcraft.RCConfig.STATION_WEAR.get()) {
            if (condition >= MAX_CONDITION) { if (!client) msg(player, "message.realcraft.condition_full"); return ItemInteractionResult.CONSUME; }
            if (!client) {
                condition = MAX_CONDITION;
                if (!player.getAbilities().instabuild) held.shrink(1);
                level.playSound(null, worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8f, 1.2f);
                msg(player, "message.realcraft.maintained");
                sync();
            }
            return ItemInteractionResult.sidedSuccess(client);
        }
        if ((held.is(ModItems.BRONZE_FITTINGS.get()) && tier == 0) || (held.is(ModItems.STEEL_FITTINGS.get()) && tier == 1)) {
            if (!client) {
                tier++;
                if (!player.getAbilities().instabuild) held.shrink(1);
                level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.3f);
                msg(player, "message.realcraft.upgraded", tier);
                sync();
            }
            return ItemInteractionResult.sidedSuccess(client);
        }

        // --- blueprints: draw one from the current plan, or lay one out on the station
        if (com.realcraft.RCConfig.BLUEPRINTS.get() && held.is(ModItems.BLANK_BLUEPRINT.get()) && currentPlan() != null && !currentPlan().source().equals("copy")) {
            if (!client) {
                WorkPlan pl = currentPlan();
                ItemStack bp = new ItemStack(ModItems.BLUEPRINT.get());
                bp.set(ModComponents.BLUEPRINT.get(), new com.realcraft.data.Blueprint(pl.key(), type.id(), pl.result().getHoverName().getString(), ""));
                if (!player.getAbilities().instabuild) held.shrink(1);
                if (!player.addItem(bp)) player.drop(bp, false);
                level.playSound(null, worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1f, 1f);
                msg(player, "message.realcraft.blueprint_drawn");
            }
            return ItemInteractionResult.sidedSuccess(client);
        }
        if (held.is(ModItems.BLUEPRINT.get()) && blueprint.isEmpty()) {
            var bpd = held.get(ModComponents.BLUEPRINT.get());
            if (bpd != null && bpd.station().equals(type.id())) {
                if (!client) {
                    blueprint = held.split(1);
                    level.playSound(null, worldPosition, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1f, 1f);
                    sync();
                }
                return ItemInteractionResult.sidedSuccess(client);
            }
        }

        // --- vise: turn the handle with a bare hand to clamp the workpiece
        if (type.isVise() && held.isEmpty() && !items.get(0).isEmpty() && clamp < 4) {
            if (!client) {
                clamp++;
                level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5f, 0.6f + clamp * 0.15f);
                level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_STRIKE, WorkAction.PRESS.ordinal());
                if (clamp >= 4) msg(player, "message.realcraft.clamped");
                cachedPlans = null;
                sync();
            }
            return ItemInteractionResult.sidedSuccess(client);
        }

        // --- engraving: the engraver opens the design editor for the item on the jeweller's table
        if (type == StationType.JEWELER_TABLE && held.is(ModItems.ENGRAVER.get()) && pendingEngraving == null
                && nonEmptyStacks().size() == 1 && com.realcraft.RCConfig.ENGRAVING.get()) {
            if (client) com.realcraft.client.ClientAccess.openEngraving(worldPosition);
            return ItemInteractionResult.sidedSuccess(client);
        }

        // --- tongs: pick up / put down workpieces
        if (held.getItem() instanceof TongsItem) {
            ItemStack inTongs = TongsItem.getHeld(held);
            if (inTongs.isEmpty()) {
                ItemStack peek = peekTake(slotAt(hit));
                if (peek.isEmpty()) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
                if (!client) {
                    ItemStack got = take(slotAt(hit));
                    TongsItem.setHeld(held, got);
                    level.playSound(null, worldPosition, ModSounds.get("take"), SoundSource.BLOCKS, 0.7f, 0.8f);
                    removeIfEmptyGroundSpot();
                }
                return ItemInteractionResult.sidedSuccess(client);
            }
            if (place(inTongs, inTongs.getCount(), cellFromHit(hit), true) <= 0) {
                if (!client) msg(player, "message.realcraft.cant_place");
                return ItemInteractionResult.CONSUME;
            }
            if (!client) {
                setAim(hit.getLocation());
                int n = 0;
                ItemStack rest = inTongs.copy();
                while (!rest.isEmpty() && place(rest, 1, cellFromHit(hit), false) > 0) { rest.shrink(1); n++; }
                TongsItem.setHeld(held, rest);
                clearAim();
                if (n > 0) {
                    level.playSound(null, worldPosition, Heat.isHot(inTongs) && type == StationType.QUENCH_TUB ? ModSounds.get("quench") : ModSounds.get("place"),
                            SoundSource.BLOCKS, 0.8f, 1f);
                    held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                }
            }
            return ItemInteractionResult.sidedSuccess(client);
        }

        // --- fuel
        if (type.usesFuel() && isFuel(held)) {
            if (!client) addFuel(player, held);
            return ItemInteractionResult.sidedSuccess(client);
        }

        // --- water
        if (held.is(Items.WATER_BUCKET) && (type == StationType.QUENCH_TUB || type == StationType.ALCHEMY_TABLE)) {
            if (!client) fillWater(player, hand, held);
            return ItemInteractionResult.sidedSuccess(client);
        }

        // --- tool or hand work
        selectForTool(held);
        WorkPlan plan = currentPlan();
        if (plan != null && plan.toolMatches(held)) {
            if (!held.isEmpty() && Tools.isContinuous(held)) {
                player.startUsingItem(hand);
                return ItemInteractionResult.CONSUME;
            }
            if (!client) applyWork(player, held, 1f, false);
            return ItemInteractionResult.sidedSuccess(client);
        }

        if (held.isEmpty()) {
            if (type == StationType.FORGE) {
                if (!client) pumpBellows();
                return ItemInteractionResult.sidedSuccess(client);
            }
            if (type == StationType.KITCHEN_STOVE || type == StationType.ALCHEMY_TABLE) {
                if (!client) stir();
                return ItemInteractionResult.sidedSuccess(client);
            }
            if (plan != null && !client) msg(player, "message.realcraft.need_tool", toolName(plan));
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }

        // --- place material
        if (Heat.isHot(held) && !type.acceptsHot()) {
            if (!client) msg(player, "message.realcraft.too_hot");
            return ItemInteractionResult.CONSUME;
        }
        if (place(held, 1, cellFromHit(hit), true) > 0) {
            if (!client) {
                long now = level.getGameTime();
                placeStreak = (now - lastPlaceTime <= 6) ? placeStreak + 1 : 0;
                lastPlaceTime = now;
                int amount = placeStreak < 3 ? 1 : placeStreak < 6 ? 2 : placeStreak < 9 ? 4 : 8;
                if (player.isCreative()) amount = Math.min(amount, held.getCount());
                amount = Math.min(amount, held.getCount());
                setAim(hit.getLocation());
                int placed = place(held, amount, cellFromHit(hit), false);
                clearAim();
                if (!player.getAbilities().instabuild) held.shrink(placed);
                level.playSound(null, worldPosition, ModSounds.get("place"), SoundSource.BLOCKS, 0.6f, 0.9f + level.random.nextFloat() * 0.2f);
            }
            return ItemInteractionResult.sidedSuccess(client);
        }
        if (held.getItem() instanceof RealToolItem || held.getItem() instanceof TieredItem || held.getItem() instanceof ShearsItem) {
            if (!client) {
                if (plan == null) msg(player, "message.realcraft.nothing_to_do");
                else msg(player, "message.realcraft.need_tool", toolName(plan));
            }
            return ItemInteractionResult.CONSUME;
        }
        if (!client) msg(player, "message.realcraft.cant_place");
        return ItemInteractionResult.CONSUME;
    }

    /** Left click with an empty hand cycles between possible results. */
    public void cycle(Player player) {
        List<WorkPlan> p = getPlans();
        if (p.size() <= 1) {
            if (p.size() == 1) msg(player, "message.realcraft.making", p.get(0).result().getHoverName());
            return;
        }
        selected = Math.floorMod(selected + 1, p.size());
        progress = 0;
        planKey = "";
        WorkPlan cur = currentPlan();
        level.playSound(null, worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.25f, 1.6f);
        if (cur != null) msg(player, "message.realcraft.selected", cur.result().getHoverName(), selectedIndex() + 1, p.size());
        sync();
    }

    private static Component toolName(WorkPlan plan) {
        if (plan.tool() == null) return Component.translatable("message.realcraft.bare_hands");
        ItemStack[] it = plan.tool().getItems();
        return it.length == 0 ? Component.literal("?") : it[0].getHoverName();
    }

    private void msg(Player p, String key, Object... args) {
        if (p != null) p.displayClientMessage(Component.translatable(key, args), true);
    }

    // =====================================================================================
    // Work
    // =====================================================================================

    /**
     * Applies one stroke of work. Server side only.
     * @param player may be null for automation (trip hammer)
     * @return false if work is impossible and continuous use should stop
     */
    public boolean applyWork(@Nullable Player player, ItemStack tool, float power, boolean continuous) {
        if (level == null || level.isClientSide) return true;
        if (player != null) {
            long now = level.getGameTime();
            Long last = LAST_WORK.get(player.getUUID());
            int cd = com.realcraft.RCConfig.HIT_COOLDOWN.get();
            if (last != null && now - last < cd && now >= last) return true;
            LAST_WORK.put(player.getUUID(), now);
        }
        selectForTool(tool);
        WorkPlan plan = currentPlan();
        if (plan == null) {
            msg(player, isEmpty() ? "message.realcraft.empty" : "message.realcraft.nothing_to_do");
            return false;
        }
        if (!plan.toolMatches(tool)) {
            msg(player, "message.realcraft.need_tool", toolName(plan));
            return false;
        }
        if (!output.isEmpty() && !(ItemStack.isSameItemSameComponents(output, plan.result())
                && output.getCount() + plan.result().getCount() <= output.getMaxStackSize())) {
            msg(player, "message.realcraft.take_result");
            return false;
        }
        int maxHeat = 0;
        for (ItemStack s : nonEmptyStacks()) maxHeat = Math.max(maxHeat, Heat.get(s));
        if (plan.minHeat() > 0 && maxHeat < plan.minHeat()) {
            msg(player, "message.realcraft.too_cold", plan.minHeat());
            return false;
        }
        if (type.isVise() && !isClamped()) {
            msg(player, "message.realcraft.clamp_first");
            return false;
        }
        if (!planKey.equals(plan.key())) {
            planKey = plan.key();
            progress = 0;
            strokes = goodStrokes = 0;
        }
        long now = level.getGameTime();
        long dt = now - lastStrokeTime;
        strokes++;
        if (minigameGood != null) { if (minigameGood) goodStrokes++; }
        else if (continuous || player == null || (dt >= 6 && dt <= 24)) goodStrokes++;
        minigameGood = null;
        lastStrokeTime = now;
        lastToolEfficiency = plan.tool() == null ? 1f : Tools.efficiency(tool);
        float eff = (plan.tool() == null ? 1f : Tools.efficiency(tool)) * power * com.realcraft.RCConfig.WORK_SPEED.get().floatValue();
        eff *= 1f + 0.1f * tier;
        if (hasHelper() && (player == null || !player.getGameProfile().getName().equals(helperName))) eff *= 1.5f;
        if (com.realcraft.RCConfig.STATION_WEAR.get() && condition <= 0) eff *= 0.5f;
        progress += eff;
        strikeEffects(plan.action(), maxHeat);
        if (!tool.isEmpty() && tool.isDamageableItem()) {
            if (player != null) {
                tool.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.OFF_HAND && continuous ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
            } else if (level instanceof ServerLevel sl) {
                tool.hurtAndBreak(1, sl, null, i -> {});
            }
        }
        if (progress >= plan.work()) complete(plan, player, maxHeat);
        sync();
        return true;
    }

    private float lastToolEfficiency = 1f;
    /** Set for one stroke by the mini-game: whether it was an accurate hit (counts towards quality like good rhythm). */
    private Boolean minigameGood;

    /**
     * A stroke from the skill mini-game. accuracy 0..1 (sent by the client, clamped): a perfect hit works twice as hard as
     * a plain click, a miss only a quarter, and accurate hits count as well-made strokes for the quality.
     */
    public boolean applyMinigameStroke(Player player, ItemStack tool, float accuracy) {
        float a = net.minecraft.util.Mth.clamp(accuracy, 0f, 1f);
        minigameGood = a >= 0.7f;
        boolean ok = applyWork(player, tool, 0.25f + 1.75f * a * a, false);
        minigameGood = null;
        return ok;
    }

    private void complete(WorkPlan plan, @Nullable Player player, int heat) {
        ItemStack res = plan.result().copy();
        if (plan.minHeat() > 0 && heat > Heat.HOT) Heat.set(res, heat);
        // ---- workmanship quality
        if (!plan.keepQuality() && com.realcraft.quality.QualityRules.qualifies(res)) {
            var ctx = new com.realcraft.quality.Quality.Context();
            ctx.toolEfficiency = lastToolEfficiency;
            ctx.hand = plan.tool() == null;
            ctx.minHeat = plan.minHeat();
            ctx.heat = heat;
            ctx.strokes = strokes;
            ctx.goodStrokes = goodStrokes;
            ctx.condition = com.realcraft.RCConfig.STATION_WEAR.get() ? condition / (float) MAX_CONDITION : 1f;
            ctx.tier = tier;
            ctx.clamped = type.isVise() && isClamped();
            ctx.helper = hasHelper() && (player == null || !player.getGameProfile().getName().equals(helperName));
            float qs = 0; int qn = 0;
            for (ItemStack st : nonEmptyStacks()) {
                if (com.realcraft.quality.QualityRules.qualifies(st) || st.has(ModComponents.QUALITY.get())) { qs += com.realcraft.quality.Quality.of(st).ordinal(); qn++; }
                if (st.is(ModItems.SEASONED_TIMBER.get()) || st.has(ModComponents.DRIED.get())) ctx.bonuses = 1;
                if (Heat.isOverheated(st)) ctx.overheated = true;
            }
            if (qn > 0) ctx.partsQuality = qs / qn;
            com.realcraft.quality.Quality.apply(res, ctx.compute());
        }
        plan.consume().accept(this);
        if (output.isEmpty()) output = res;
        else output.grow(res.getCount());
        for (ItemStack ex : plan.extras()) {
            ItemStack left = insertInto(ex.copy(), true);
            if (!left.isEmpty()) popOut(left);
        }
        if (plan.source().equals("engrave")) pendingEngraving = null;
        if (com.realcraft.RCConfig.STATION_WEAR.get() && condition > 0) condition--;
        strokes = goodStrokes = 0;
        progress = 0;
        planKey = "";
        cachedPlans = null;
        if (player != null) {
            res.onCraftedBy(level, player, res.getCount());
            player.awardStat(Stats.ITEM_CRAFTED.get(res.getItem()), res.getCount());
        }
        level.playSound(null, worldPosition, ModSounds.get("complete"), SoundSource.BLOCKS, 0.7f, 1.0f + level.random.nextFloat() * 0.2f);
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_COMPLETE, 0);
        if (level instanceof ServerLevel sl) {
            Vec3 c = surfaceCenter();
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 0.15, c.z, 4, 0.2, 0.1, 0.2, 0.0);
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, res.copyWithCount(1)), c.x, c.y + 0.1, c.z, 8, 0.15, 0.05, 0.15, 0.08);
        }
    }

    /** Replays the strike effects of the current plan without doing work (showcase / automation feedback). */
    public void triggerAnim() {
        WorkPlan p = currentPlan();
        if (p == null || level == null || level.isClientSide) return;
        int maxHeat = 0;
        for (ItemStack s : nonEmptyStacks()) maxHeat = Math.max(maxHeat, Heat.get(s));
        strikeEffects(p.action(), maxHeat);
    }

    public Vec3 surfaceCenter() {
        return new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + type.surface + 0.05, worldPosition.getZ() + 0.5);
    }

    private void strikeEffects(WorkAction action, int heat) {
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_STRIKE, action.ordinal());
        float pitch = 0.85f + level.random.nextFloat() * 0.3f;
        level.playSound(null, worldPosition, ModSounds.get(action.sound), SoundSource.BLOCKS, 0.75f, pitch);
        if (!(level instanceof ServerLevel sl)) return;
        Vec3 c = surfaceCenter();
        ItemStack primary = nonEmptyStacks().isEmpty() ? new ItemStack(Items.OAK_PLANKS) : nonEmptyStacks().get(0).copyWithCount(1);
        ItemParticleOption itemFx = new ItemParticleOption(ParticleTypes.ITEM, primary);
        BlockState blockFx = primary.getItem() instanceof BlockItem bi ? bi.getBlock().defaultBlockState() : net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        switch (action.fx) {
            case CHIPS -> sl.sendParticles(itemFx, c.x, c.y, c.z, 9, 0.12, 0.05, 0.12, 0.09);
            case SAWDUST -> {
                sl.sendParticles(itemFx, c.x, c.y, c.z, 5, 0.2, 0.02, 0.05, 0.06);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, blockFx), c.x, c.y, c.z, 4, 0.25, 0.02, 0.1, 0.0);
            }
            case CRIT -> {
                sl.sendParticles(ParticleTypes.CRIT, c.x, c.y + 0.05, c.z, 4, 0.15, 0.05, 0.15, 0.15);
                sl.sendParticles(itemFx, c.x, c.y, c.z, 3, 0.1, 0.03, 0.1, 0.05);
            }
            case SPARKS -> {
                if (heat >= Heat.HOT) {
                    sl.sendParticles(ModParticles.SPARK.get(), c.x, c.y + 0.05, c.z, 14, 0.06, 0.02, 0.06, 0.28);
                    sl.sendParticles(ModParticles.EMBER.get(), c.x, c.y + 0.05, c.z, 3, 0.1, 0.02, 0.1, 0.02);
                } else {
                    sl.sendParticles(ModParticles.SPARK.get(), c.x, c.y + 0.05, c.z, 3, 0.05, 0.02, 0.05, 0.18);
                    sl.sendParticles(ParticleTypes.CRIT, c.x, c.y + 0.05, c.z, 3, 0.1, 0.05, 0.1, 0.12);
                }
            }
            case STONE_DUST -> {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, blockFx), c.x, c.y, c.z, 10, 0.12, 0.05, 0.12, 0.1);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, blockFx), c.x, c.y + 0.1, c.z, 4, 0.2, 0.05, 0.2, 0.0);
                sl.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y + 0.1, c.z, 6, 0.2, 0.1, 0.2, 0.01);
            }
            case FLOUR -> {
                sl.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y + 0.1, c.z, 12, 0.2, 0.1, 0.2, 0.02);
                sl.sendParticles(itemFx, c.x, c.y, c.z, 4, 0.1, 0.03, 0.1, 0.05);
            }
            case FIBRES -> sl.sendParticles(itemFx, c.x, c.y, c.z, 6, 0.15, 0.04, 0.15, 0.04);
            case CLAY -> {
                sl.sendParticles(itemFx, c.x, c.y, c.z, 6, 0.15, 0.04, 0.15, 0.08);
                sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 0.1, c.z, 4, 0.2, 0.05, 0.2, 0.1);
            }
            case PAINT -> {
                int col = 0xFFFFFF;
                for (ItemStack s : nonEmptyStacks()) if (s.getItem() instanceof DyeItem d) col = d.getDyeColor().getTextureDiffuseColor();
                Vector3f v = new Vector3f(((col >> 16) & 255) / 255f, ((col >> 8) & 255) / 255f, (col & 255) / 255f);
                sl.sendParticles(new DustParticleOptions(v, 1.0f), c.x, c.y + 0.05, c.z, 8, 0.15, 0.05, 0.15, 0.0);
            }
            case STEAM -> sl.sendParticles(ModParticles.STEAM.get(), c.x, c.y + 0.1, c.z, 4, 0.15, 0.05, 0.15, 0.02);
        }
    }

    // =====================================================================================
    // Heat stations
    // =====================================================================================

    private boolean isFuel(ItemStack s) {
        if (s.isEmpty()) return false;
        if (type == StationType.ALCHEMY_TABLE) return s.is(Items.BLAZE_POWDER) && fuel <= 0;
        return s.getBurnTime(RecipeType.SMELTING) > 0 && !(type == StationType.KITCHEN_STOVE && isFoodish(s));
    }

    private boolean isFoodish(ItemStack s) { return s.has(net.minecraft.core.component.DataComponents.FOOD); }

    private void addFuel(Player player, ItemStack held) {
        if (type == StationType.ALCHEMY_TABLE) {
            fuel = 20;
            fuelMax = 20;
        } else {
            int burn = held.getBurnTime(RecipeType.SMELTING);
            if (fuel + burn > FUEL_CAP) { msg(player, "message.realcraft.fuel_full"); return; }
            fuel += burn;
            fuelMax = Math.max(fuel, fuelMax);
        }
        ItemStack rem = held.hasCraftingRemainingItem() ? held.getCraftingRemainingItem() : ItemStack.EMPTY;
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
            if (!rem.isEmpty() && !player.addItem(rem)) player.drop(rem, false);
        }
        level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 1.2f);
        updateLit();
        sync();
    }

    private void fillWater(Player player, InteractionHand hand, ItemStack held) {
        if (type == StationType.QUENCH_TUB) {
            water = 3;
        } else {
            boolean any = false;
            for (int i = 0; i < 3; i++) if (items.get(i).is(Items.GLASS_BOTTLE)) {
                items.set(i, PotionContents.createItemStack(Items.POTION, Potions.WATER));
                any = true;
            }
            if (!any) { msg(player, "message.realcraft.no_bottles"); return; }
            cachedPlans = null;
        }
        if (!player.getAbilities().instabuild) player.setItemInHand(hand, new ItemStack(Items.BUCKET));
        level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 1f);
        if (level instanceof ServerLevel sl) {
            Vec3 c = surfaceCenter();
            sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y, c.z, 12, 0.2, 0.05, 0.2, 0.1);
        }
        sync();
    }

    private void pumpBellows() {
        if (fuel <= 0) return;
        bellows = 100;
        level.playSound(null, worldPosition, ModSounds.get("bellows"), SoundSource.BLOCKS, 0.8f, 0.9f + level.random.nextFloat() * 0.2f);
        if (level instanceof ServerLevel sl) {
            Vec3 c = surfaceCenter();
            sl.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 8, 0.2, 0.05, 0.2, 0.03);
            sl.sendParticles(ModParticles.SPARK.get(), c.x, c.y + 0.1, c.z, 6, 0.1, 0.05, 0.1, 0.15);
        }
    }

    private void stir() {
        if (brew > 0) brew = Math.min(brew + 12, Integer.MAX_VALUE - 1);
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_STRIKE, WorkAction.MIX.ordinal());
        level.playSound(null, worldPosition, ModSounds.get(type == StationType.ALCHEMY_TABLE ? "bubble" : "mix"), SoundSource.BLOCKS, 0.6f, 1f);
        sync();
    }

    private void updateLit() {
        BlockState st = getBlockState();
        boolean lit = type == StationType.ALCHEMY_TABLE ? brew > 0 : fuel > 0;
        if (st.hasProperty(BlockStateProperties.LIT) && st.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(worldPosition, st.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_ALL);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StationBlockEntity be) {
        boolean changed = switch (be.type.kind) {
            case FORGE -> be.forgeTick();
            case STOVE -> be.stoveTick();
            case BREWER -> be.brewTick();
            case TUB -> be.tubTick();
            case CASTING -> be.castTick();
            case DRYER -> be.dryTick();
            default -> be.coolTick();
        };
        if (changed) be.syncDirty = true;
        if (be.syncDirty && level.getGameTime() % (be.type == StationType.CASTING_TABLE ? 3 : 10) == 0) {
            be.syncDirty = false;
            be.sync();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, StationBlockEntity be) {
        be.spinO = be.spin;
        be.spin += be.spinSpeed;
        be.spinSpeed *= 0.92f;
        if (be.spinSpeed < 0.05f) be.spinSpeed = 0;
    }

    /**
     * Hot items on a station cool lazily (see {@link Heat}); once a second they are told how fast this spot cools
     * (an anvil draws heat out quicker), and plans are refreshed because they depend on the workpiece temperature.
     */
    private boolean coolTick() {
        if ((level.getGameTime() + worldPosition.asLong()) % 20 != 0) return false;
        boolean any = false, ch = false;
        float rate = -1;
        for (int i = -1; i < items.size(); i++) {
            ItemStack s = i < 0 ? output : items.get(i);
            if (s.isEmpty() || !s.has(ModComponents.HEAT.get())) continue;
            if (rate < 0) rate = Heat.envRate(level, worldPosition, false) * (type == StationType.SMITHING_ANVIL || type == StationType.SMITH_VISE ? 1.6f : 1f);
            ch |= Heat.setRate(s, rate);
            any = true;
        }
        if (any) cachedPlans = null;
        return ch;
    }

    private boolean forgeTick() {
        boolean lit = fuel > 0;
        if (lit) fuel--;
        if (bellows > 0) bellows--;
        int target = lit ? (bellows > 0 ? 1350 : 1100) : Heat.AMBIENT;
        int before = temperature;
        if (temperature < target) temperature = Math.min(target, temperature + (bellows > 0 ? 14 : 8));
        else if (temperature > target) temperature = Math.max(target, temperature - 4);
        boolean ch = before != temperature || (lit != fuel > 0);
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) { timers[i] = 0; continue; }
            ch |= Heat.approach(s, temperature, 7);
            if (Heat.checkOverheat(s)) {
                level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 0.6f);
                if (level instanceof ServerLevel sl) sl.sendParticles(ModParticles.SPARK.get(), worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 16, 0.2, 0.1, 0.2, 0.15);
            }
            RecipeHolder<WorkingRecipe> h = RecipeIndex.singleInput(level.getRecipeManager(), StationType.FORGE, s);
            if (h != null && Heat.get(s) >= h.value().heat()) {
                timers[i]++;
                if (timers[i] >= Math.max(1, h.value().time())) {
                    WorkingRecipe r = h.value();
                    int units = s.getCount() / Math.max(1, r.ingredients().get(0).count());
                    if (units > 0) {
                        ItemStack res = r.result().copyWithCount(Math.min(r.result().getMaxStackSize(), r.result().getCount() * units));
                        if (r.result().getItem() == ModItems.MOLTEN_GLASS.get() || Heat.get(s) > Heat.HOT) Heat.set(res, Heat.get(s));
                        items.set(i, res);
                        level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4f, 1.5f);
                        cachedPlans = null;
                    }
                    timers[i] = 0;
                }
                ch = true;
            } else timers[i] = 0;
        }
        if (lit != fuel > 0 || level.getGameTime() % 20 == 0) updateLit();
        if (lit && level.getGameTime() % 40 == 0) level.playSound(null, worldPosition, ModSounds.get("forge_roar"), SoundSource.BLOCKS, 0.35f, 1f);
        return ch;
    }

    @Nullable
    private WorkingRecipe stoveMulti() {
        List<ItemStack> st = nonEmptyStacks();
        if (st.size() < 2) return null;
        for (RecipeHolder<WorkingRecipe> h : RecipeIndex.forStation(level.getRecipeManager(), StationType.KITCHEN_STOVE)) {
            WorkingRecipe r = h.value();
            if (r.ingredients().size() >= 2 && r.maxBatch(st) > 0) return r;
        }
        return null;
    }

    /** Cooking time and per-item result for one stove slot (null = can't cook). */
    @Nullable
    private Object[] cookInfo(ItemStack s) {
        RecipeHolder<WorkingRecipe> j = RecipeIndex.singleInput(level.getRecipeManager(), StationType.KITCHEN_STOVE, s);
        if (j != null && j.value().ingredients().get(0).count() <= s.getCount())
            return new Object[]{Math.max(20, j.value().time()), j.value().result(), j.value().ingredients().get(0).count()};
        SingleRecipeInput in = new SingleRecipeInput(s);
        var smoke = level.getRecipeManager().getRecipeFor(RecipeType.SMOKING, in, level);
        if (smoke.isPresent()) return new Object[]{smoke.get().value().getCookingTime(), smoke.get().value().getResultItem(level.registryAccess()), 1};
        var camp = level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, in, level);
        if (camp.isPresent()) return new Object[]{Math.max(100, camp.get().value().getCookingTime() / 3), camp.get().value().getResultItem(level.registryAccess()), 1};
        return null;
    }

    private boolean stoveTick() {
        boolean lit = fuel > 0;
        if (lit) fuel--;
        int before = temperature;
        int target = lit ? 260 : Heat.AMBIENT;
        if (temperature < target) temperature = Math.min(target, temperature + 4);
        else if (temperature > target) temperature = Math.max(target, temperature - 2);
        boolean ch = before != temperature;
        boolean hot = temperature >= 150;
        WorkingRecipe pot = stoveMulti();
        if (pot != null) {
            if (hot) {
                brew++;
                ch = true;
                if (brew >= Math.max(20, pot.time())) {
                    if (output.isEmpty() || ItemStack.isSameItemSameComponents(output, pot.result()) && output.getCount() + pot.result().getCount() <= output.getMaxStackSize()) {
                        consumeIngredients(pot.ingredients(), 1);
                        if (output.isEmpty()) output = pot.result().copy(); else output.grow(pot.result().getCount());
                        level.playSound(null, worldPosition, ModSounds.get("complete"), SoundSource.BLOCKS, 0.7f, 1.1f);
                        cachedPlans = null;
                    }
                    brew = 0;
                }
                if (level.getGameTime() % 30 == 0) level.playSound(null, worldPosition, ModSounds.get("bubble"), SoundSource.BLOCKS, 0.5f, 1f);
            }
        } else {
            brew = 0;
            for (int i = 0; i < items.size(); i++) {
                ItemStack s = items.get(i);
                if (s.isEmpty()) { timers[i] = 0; timerItem[i] = null; continue; }
                if (timerItem[i] != s.getItem()) { timerItem[i] = s.getItem(); timers[i] = 0; }
                if (!hot) continue;
                Object[] info = cookInfo(s);
                if (info == null) { timers[i] = 0; continue; }
                timers[i]++;
                ch = true;
                if (timers[i] >= (int) info[0]) {
                    ItemStack per = (ItemStack) info[1];
                    int units = s.getCount() / (int) info[2];
                    ItemStack res = per.copyWithCount(Math.min(per.getMaxStackSize(), per.getCount() * units));
                    items.set(i, res);
                    timers[i] = 0;
                    timerItem[i] = res.getItem();
                    cachedPlans = null;
                    level.playSound(null, worldPosition, ModSounds.get("complete"), SoundSource.BLOCKS, 0.5f, 1.3f);
                }
            }
            boolean anyCooking = false;
            for (int t : timers) if (t > 0) anyCooking = true;
            if (anyCooking && level.getGameTime() % 25 == 0) level.playSound(null, worldPosition, ModSounds.get("sizzle"), SoundSource.BLOCKS, 0.5f, 1f);
        }
        if (level.getGameTime() % 20 == 0) updateLit();
        return ch;
    }

    private boolean brewTick() {
        ItemStack ing = items.get(3);
        boolean can = false;
        if (!ing.isEmpty() && ing.has(ModComponents.GROUND.get())) {
            for (int i = 0; i < 3; i++) if (!items.get(i).isEmpty() && level.potionBrewing().hasMix(items.get(i), ing)) can = true;
        }
        boolean ch = false;
        if (!can) {
            if (brew != 0) { brew = 0; ch = true; updateLit(); }
            return ch;
        }
        if (brew == 0) {
            if (fuel <= 0) return false;
            fuel--;
            brew = 1;
            updateLit();
        } else brew++;
        if (brew >= BREW_TIME) {
            for (int i = 0; i < 3; i++) {
                ItemStack b = items.get(i);
                if (!b.isEmpty() && level.potionBrewing().hasMix(b, ing)) items.set(i, level.potionBrewing().mix(ing, b));
            }
            ItemStack rem = ing.hasCraftingRemainingItem() ? ing.getCraftingRemainingItem() : ItemStack.EMPTY;
            ing.shrink(1);
            if (ing.isEmpty()) items.set(3, rem); else popOut(rem);
            brew = 0;
            cachedPlans = null;
            level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1f, 1f);
            updateLit();
        } else if (level.getGameTime() % 40 == 0) {
            level.playSound(null, worldPosition, ModSounds.get("bubble"), SoundSource.BLOCKS, 0.5f, 0.9f + level.random.nextFloat() * 0.3f);
        }
        return true;
    }

    /** Drying rack: speed depends on sun, roof, rain, biome temperature and nearby heat. */
    public float dryingFactor() {
        if (level == null) return 0;
        BlockPos above = worldPosition.above();
        boolean open = level.canSeeSky(above);
        if (open && level.isRainingAt(above)) return 0f;
        float f = open ? (level.isDay() ? 1.25f : 0.6f) : 0.8f;
        float temp = level.getBiome(worldPosition).value().getBaseTemperature();
        if (temp >= 1.0f) f *= 1.5f; else if (temp < 0.3f) f *= 0.6f;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-2, -1, -2), worldPosition.offset(2, 1, 2))) {
            BlockState b = level.getBlockState(p);
            if (b.hasProperty(BlockStateProperties.LIT) && b.getValue(BlockStateProperties.LIT)) { f *= 1.5f; break; }
        }
        return f;
    }

    @Nullable
    public Object[] dryInfo(ItemStack s) {
        if (s.isEmpty() || level == null) return null;
        if (s.has(ModComponents.WET.get())) {
            ItemStack r = s.copy();
            r.remove(ModComponents.WET.get());
            return new Object[]{200, r};
        }
        RecipeHolder<WorkingRecipe> h = RecipeIndex.singleInput(level.getRecipeManager(), StationType.DRYING_RACK, s);
        if (h == null) return null;
        if (s.has(ModComponents.DRIED.get()) && h.value().result().is(s.getItem())) return null;
        return new Object[]{Math.max(20, h.value().time()), h.value().result().copyWithCount(h.value().result().getCount() * s.getCount())};
    }

    private boolean dryTick() {
        if (!com.realcraft.RCConfig.DRYING.get()) return false;
        float f = level.getGameTime() % 20 == 0 || dryFactor < 0 ? (dryFactor = dryingFactor()) : dryFactor;
        boolean ch = false;
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            Object[] info = dryInfo(s);
            if (info == null) { timers[i] = 0; continue; }
            if (f <= 0) {
                if (timers[i] > 0 && level.getGameTime() % 10 == 0) { timers[i] = Math.max(0, timers[i] - 1); ch = true; }
                continue;
            }
            dryAcc[i] += f;
            while (dryAcc[i] >= 1f) { dryAcc[i] -= 1f; timers[i]++; }
            ch = true;
            if (timers[i] >= (int) info[0]) {
                ItemStack r = (ItemStack) info[1];
                items.set(i, r);
                timers[i] = 0;
                cachedPlans = null;
                level.playSound(null, worldPosition, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.4f, 1.4f);
            }
        }
        return ch;
    }

    private float dryFactor = -1f;
    private final float[] dryAcc = new float[8];

    /** Drying progress 0..1 of slot i (rendering). */
    public float dryProgress(int i) {
        Object[] info = dryInfo(items.get(i));
        return info == null ? 0 : Math.min(1f, timers[i] / (float) (int) info[0]);
    }

    private boolean tubTick() {
        ItemStack s = items.get(0);
        if (s.isEmpty() || !s.has(ModComponents.HEAT.get())) { quenchTarget = -1; return false; }
        int h = Heat.get(s);
        if (water > 0 && quenchTarget < 0) {
            RecipeHolder<WorkingRecipe> q = RecipeIndex.singleInput(level.getRecipeManager(), StationType.QUENCH_TUB, s);
            quenchTarget = q != null && h >= q.value().heat() ? 1 : 0;
        }
        if (water > 0) {
            Heat.approach(s, Heat.AMBIENT, 45);
            Heat.setRate(s, Heat.RATE_WATER);
            if (level instanceof ServerLevel sl && level.getGameTime() % 3 == 0) {
                Vec3 c = surfaceCenter();
                sl.sendParticles(ModParticles.STEAM.get(), c.x, c.y, c.z, 3, 0.15, 0.02, 0.15, 0.03);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y - 0.05, c.z, 2, 0.15, 0.0, 0.15, 0.02);
                if (h > 500) sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y, c.z, 3, 0.15, 0.02, 0.15, 0.1);
            }
            if (level.getGameTime() % 12 == 0) level.playSound(null, worldPosition, ModSounds.get("quench"), SoundSource.BLOCKS, 0.7f, 0.9f + level.random.nextFloat() * 0.2f);
            if (!s.has(ModComponents.HEAT.get())) {
                if (quenchTarget == 1) {
                    RecipeHolder<WorkingRecipe> q = RecipeIndex.singleInput(level.getRecipeManager(), StationType.QUENCH_TUB, s);
                    if (q != null) {
                        ItemStack res = q.value().result().copyWithCount(s.getCount() * q.value().result().getCount());
                        if (s.has(ModComponents.QUALITY.get())) res.set(ModComponents.QUALITY.get(), s.get(ModComponents.QUALITY.get()));
                        items.set(0, res);
                        level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.3f, 1.8f);
                    }
                }
                quenchTarget = -1;
                if (level.random.nextInt(4) == 0) water--;
            }
        } else {
            if ((level.getGameTime() + worldPosition.asLong()) % 20 == 0) Heat.setRate(s, Heat.envRate(level, worldPosition, false));
        }
        cachedPlans = null;
        return true;
    }

    // ---- molten metal from a faucet

    public String getCastMetal() { return castMetal; }
    public int getCastAmount() { return castAmount; }
    public int getCastNeed() { return castNeed; }
    public float castCoolFraction() { return castTime <= 0 ? 0f : Math.min(1f, castCool / (float) castTime); }

    @Nullable
    public com.realcraft.casting.CastingRecipe findCast(String metal) {
        if (level == null || type != StationType.CASTING_TABLE) return null;
        for (RecipeHolder<com.realcraft.casting.CastingRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipes.CASTING.get())) {
            var r = h.value();
            if (!r.metal().equals(metal)) continue;
            for (ItemStack s : items) if (!s.isEmpty() && r.mold().test(s)) return r;
        }
        return null;
    }

    /** Accepts molten metal poured by a faucet. Returns the accepted amount (mB). */
    public int fillMetal(String metal, int amount, boolean simulate) {
        if (type != StationType.CASTING_TABLE || amount <= 0 || castCool > 0) return 0;
        if (!castMetal.isEmpty() && !castMetal.equals(metal)) return 0;
        var r = findCast(metal);
        if (r == null) return 0;
        if (!output.isEmpty() && !(ItemStack.isSameItemSameComponents(output, r.result()) && output.getCount() + r.result().getCount() <= output.getMaxStackSize()))
            return 0;
        int n = Math.min(amount, r.amount() - castAmount);
        if (n <= 0) return 0;
        if (!simulate) {
            castMetal = metal;
            castAmount += n;
            castNeed = r.amount();
            castTime = r.time();
            syncDirty = true;
        }
        return n;
    }

    private void resetCast() {
        castMetal = "";
        castAmount = castNeed = castCool = castTime = 0;
    }

    private boolean metalCastTick() {
        if (castAmount <= 0) return false;
        var r = findCast(castMetal);
        if (r == null) { resetCast(); return true; }
        if (castAmount < castNeed) return false;
        castCool++;
        if (level instanceof ServerLevel sl && level.getGameTime() % 4 == 0) {
            Vec3 c = surfaceCenter();
            sl.sendParticles(ModParticles.STEAM.get(), c.x, c.y + 0.05, c.z, 1, 0.12, 0.0, 0.12, 0.01);
        }
        if (castCool >= Math.max(1, r.time())) {
            ItemStack res = r.result().copy();
            var m = com.realcraft.casting.Metal.get(castMetal);
            if (r.hot() && m != null) Heat.set(res, m.meltTemp());
            if (output.isEmpty()) output = res; else output.grow(res.getCount());
            resetCast();
            cachedPlans = null;
            level.playSound(null, worldPosition, ModSounds.get("quench"), SoundSource.BLOCKS, 0.6f, 1.4f);
            level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_COMPLETE, 0);
        }
        return true;
    }

    @Nullable
    private WorkingRecipe castingRecipe() {
        List<ItemStack> st = nonEmptyStacks();
        if (st.isEmpty()) return null;
        for (RecipeHolder<WorkingRecipe> h : RecipeIndex.forStation(level.getRecipeManager(), StationType.CASTING_TABLE)) {
            WorkingRecipe r = h.value();
            if (r.maxBatch(st) > 0) return r;
        }
        return null;
    }

    private boolean castTick() {
        if (metalCastTick()) return true;
        WorkingRecipe r = castingRecipe();
        boolean ch = coolTick();
        if (r == null) {
            if (brew != 0) { brew = 0; ch = true; }
            return ch;
        }
        if (brew == 0) {
            int maxHeat = 0;
            for (ItemStack s : nonEmptyStacks()) maxHeat = Math.max(maxHeat, Heat.get(s));
            if (maxHeat < r.heat()) return ch;
            if (!output.isEmpty() && !(ItemStack.isSameItemSameComponents(output, r.result()) && output.getCount() + r.result().getCount() <= output.getMaxStackSize()))
                return ch;
            level.playSound(null, worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.6f, 1.2f);
        }
        brew++;
        if (level instanceof ServerLevel sl && level.getGameTime() % 5 == 0) {
            Vec3 c = surfaceCenter();
            sl.sendParticles(ModParticles.STEAM.get(), c.x, c.y, c.z, 1, 0.1, 0.0, 0.1, 0.01);
        }
        if (brew >= Math.max(20, r.time())) {
            consumeIngredients(r.ingredients(), 1);
            ItemStack res = r.result().copy();
            if (output.isEmpty()) output = res; else output.grow(res.getCount());
            brew = 0;
            cachedPlans = null;
            level.playSound(null, worldPosition, ModSounds.get("quench"), SoundSource.BLOCKS, 0.7f, 1.3f);
        }
        return true;
    }

    public void removeIfEmptyGroundSpot() {
        if (type == StationType.GROUND_SPOT && level != null && !level.isClientSide && isEmpty()) {
            level.removeBlock(worldPosition, false);
        }
    }

    public void dropAll() {
        if (level == null) return;
        for (ItemStack s : items) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, s);
        Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, output);
        items.clear();
        output = ItemStack.EMPTY;
    }

    // ---- automation access (hoppers etc.)
    public ItemStack extractOutput(int amount, boolean simulate) {
        if (output.isEmpty()) return ItemStack.EMPTY;
        ItemStack r = output.copyWithCount(Math.min(amount, output.getCount()));
        if (!simulate) {
            output.shrink(r.getCount());
            if (output.isEmpty()) output = ItemStack.EMPTY;
            contentsChanged();
        }
        return r;
    }

    /** Extracts finished stove/forge/alchemy items (they stay in slots on heat stations). */
    public ItemStack extractFinished(int slot, int amount, boolean simulate) {
        if (slot < 0 || slot >= items.size()) return ItemStack.EMPTY;
        ItemStack s = items.get(slot);
        if (s.isEmpty()) return ItemStack.EMPTY;
        boolean finished = switch (type) {
            case KITCHEN_STOVE -> stoveMulti() == null && cookInfo(s) == null;
            case ALCHEMY_TABLE -> slot < 3 && (items.get(3).isEmpty() || !level.potionBrewing().hasMix(s, items.get(3)));
            case QUENCH_TUB -> !Heat.isHot(s);
            default -> false;
        };
        if (!finished) return ItemStack.EMPTY;
        ItemStack r = s.copyWithCount(Math.min(amount, s.getCount()));
        if (!simulate) { shrinkSlot(slot, r.getCount()); contentsChanged(); }
        return r;
    }

    // =====================================================================================
    // Persistence & sync
    // =====================================================================================

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        net.minecraft.world.ContainerHelper.saveAllItems(tag, items, true, reg);
        if (!output.isEmpty()) tag.put("Output", output.save(reg));
        tag.putFloat("Progress", progress);
        tag.putString("Plan", planKey);
        tag.putInt("Selected", selected);
        tag.putInt("Fuel", fuel);
        tag.putInt("FuelMax", fuelMax);
        tag.putInt("Temp", temperature);
        tag.putInt("Bellows", bellows);
        tag.putIntArray("Timers", timers);
        tag.putInt("Brew", brew);
        tag.putInt("Water", water);
        tag.putString("CastMetal", castMetal);
        tag.putInt("CastAmount", castAmount);
        tag.putInt("CastNeed", castNeed);
        tag.putInt("CastCool", castCool);
        tag.putInt("CastTime", castTime);
        tag.putInt("Condition", condition);
        tag.putInt("Tier", tier);
        tag.putInt("Clamp", clamp);
        tag.putInt("Strokes", strokes);
        tag.putInt("GoodStrokes", goodStrokes);
        tag.putString("Helper", hasHelper() ? helperName : "");
        if (!blueprint.isEmpty()) tag.put("Blueprint", blueprint.save(reg));
        if (pendingEngraving != null) tag.put("Engraving", com.realcraft.data.Engraving.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, pendingEngraving).getOrThrow());
        int[] has = new int[hasPos.length];
        int[] px = new int[hasPos.length], pz = new int[hasPos.length];
        for (int i = 0; i < hasPos.length; i++) {
            has[i] = hasPos[i] ? 1 : 0;
            px[i] = Math.round(posX[i] * 1000);
            pz[i] = Math.round(posZ[i] * 1000);
        }
        tag.putIntArray("PosSet", has);
        tag.putIntArray("PosX", px);
        tag.putIntArray("PosZ", pz);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        for (int i = 0; i < items.size(); i++) items.set(i, ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(tag, items, reg);
        output = tag.contains("Output") ? ItemStack.parseOptional(reg, tag.getCompound("Output")) : ItemStack.EMPTY;
        progress = tag.getFloat("Progress");
        planKey = tag.getString("Plan");
        selected = tag.getInt("Selected");
        fuel = tag.getInt("Fuel");
        fuelMax = tag.getInt("FuelMax");
        temperature = tag.contains("Temp") ? tag.getInt("Temp") : Heat.AMBIENT;
        bellows = tag.getInt("Bellows");
        int[] t = tag.getIntArray("Timers");
        for (int i = 0; i < timers.length && i < t.length; i++) timers[i] = t[i];
        brew = tag.getInt("Brew");
        water = tag.getInt("Water");
        castMetal = tag.getString("CastMetal");
        castAmount = tag.getInt("CastAmount");
        castNeed = tag.getInt("CastNeed");
        castCool = tag.getInt("CastCool");
        castTime = tag.getInt("CastTime");
        condition = tag.contains("Condition") ? tag.getInt("Condition") : MAX_CONDITION;
        tier = tag.getInt("Tier");
        clamp = tag.getInt("Clamp");
        strokes = tag.getInt("Strokes");
        goodStrokes = tag.getInt("GoodStrokes");
        helperName = tag.getString("Helper");
        helperUntil = helperName.isEmpty() ? 0 : (level == null ? Long.MAX_VALUE : level.getGameTime() + 12);
        blueprint = tag.contains("Blueprint") ? ItemStack.parseOptional(reg, tag.getCompound("Blueprint")) : ItemStack.EMPTY;
        pendingEngraving = tag.contains("Engraving") ? com.realcraft.data.Engraving.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get("Engraving")).result().orElse(null) : null;
        int[] has = tag.getIntArray("PosSet"), px = tag.getIntArray("PosX"), pz = tag.getIntArray("PosZ");
        for (int i = 0; i < hasPos.length; i++) {
            hasPos[i] = i < has.length && has[i] == 1;
            posX[i] = i < px.length ? px[i] / 1000f : 0f;
            posZ[i] = i < pz.length ? pz[i] / 1000f : 0f;
        }
        cachedPlans = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, reg);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (level != null && level.isClientSide) {
            if (id == EVENT_STRIKE) {
                strikeTime = level.getGameTime();
                lastAction = param;
                if (type == StationType.POTTERY_WHEEL || type == StationType.MILLSTONE || type == StationType.MORTAR) spinSpeed = Math.min(spinSpeed + 9f, 30f);
            } else if (id == EVENT_COMPLETE) {
                completeTime = level.getGameTime();
            }
            return true;
        }
        return id == EVENT_STRIKE || id == EVENT_COMPLETE;
    }

    /** Progress fraction of the current plan, 0..1 (client rendering). */
    public float progressFraction() {
        WorkPlan p = currentPlan();
        if (p == null || p.work() <= 0) return 0;
        if (!planKey.isEmpty() && !planKey.equals(p.key())) return 0;
        return Math.min(1f, progress / p.work());
    }

    public static void forgetPlayer(UUID id) { LAST_WORK.remove(id); }
}
