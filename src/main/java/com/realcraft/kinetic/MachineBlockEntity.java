package com.realcraft.kinetic;

import com.realcraft.recipe.RecipeIndex;
import com.realcraft.recipe.WorkingRecipe;
import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModItems;
import com.realcraft.station.StationBlockEntity;
import com.realcraft.station.StationType;
import com.realcraft.station.WorkAction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class MachineBlockEntity extends KineticBlockEntity {
    public final MachineType type;
    private ItemStack input = ItemStack.EMPTY, output = ItemStack.EMPTY;
    private float progress;
    public long strikeTime = -100;

    public MachineBlockEntity(BlockPos p, BlockState s) {
        super(ModBlockEntities.MACHINE.get(), p, s);
        type = ((MachineBlock) s.getBlock()).type;
    }

    public ItemStack getInput() { return input; }
    public ItemStack getOutput() { return output; }
    public float getProgress() { return progress; }
    @Override public int demand() { return getBlockState().getValue(BlockStateProperties.POWERED) ? 0 : type.demand; }

    public ItemStack insert(ItemStack s, boolean simulate) {
        if (type.head || s.isEmpty() || recipeFor(s) == null) return s;
        if (!input.isEmpty() && !ItemStack.isSameItemSameComponents(input, s)) return s;
        int n = Math.min(s.getCount(), s.getMaxStackSize() - input.getCount());
        if (n <= 0) return s;
        if (!simulate) { if (input.isEmpty()) input = s.copyWithCount(n); else input.grow(n); sync(); }
        return s.copyWithCount(s.getCount() - n);
    }

    public ItemStack extract(int n, boolean simulate) {
        if (output.isEmpty()) return ItemStack.EMPTY;
        ItemStack r = output.copyWithCount(Math.min(n, output.getCount()));
        if (!simulate) { output.shrink(r.getCount()); if (output.isEmpty()) output = ItemStack.EMPTY; sync(); }
        return r;
    }

    public ItemStack takeAll() {
        ItemStack r = !output.isEmpty() ? output : input;
        if (!output.isEmpty()) output = ItemStack.EMPTY; else input = ItemStack.EMPTY;
        progress = 0;
        sync();
        return r;
    }

    record Plan(ItemStack result, int consume, float work) {}

    static final java.util.Map<Item, Item> ORE_TO_RAW = java.util.Map.of(Items.IRON_ORE, Items.RAW_IRON, Items.DEEPSLATE_IRON_ORE, Items.RAW_IRON,
            Items.GOLD_ORE, Items.RAW_GOLD, Items.DEEPSLATE_GOLD_ORE, Items.RAW_GOLD, Items.COPPER_ORE, Items.RAW_COPPER, Items.DEEPSLATE_COPPER_ORE, Items.RAW_COPPER);

    @Nullable
    Plan recipeFor(ItemStack s) {
        if (level == null || s.isEmpty()) return null;
        switch (type) {
            case MECHANICAL_SAW -> { return station(StationType.SAWMILL, s, null); }
            case CRUSHER -> {
                if (ORE_TO_RAW.containsKey(s.getItem())) return new Plan(new ItemStack(ORE_TO_RAW.get(s.getItem()), 2), 1, 6);
                Plan p = station(StationType.STONEMASON_TABLE, s, WorkAction.CRUSH);
                return p != null ? p : station(StationType.MILLSTONE, s, null);
            }
            case PRESS -> {
                Plan p = station(StationType.CARPENTER_TABLE, s, WorkAction.PRESS);
                if (p != null) return p;
                if (s.getCount() >= 9) {
                    var in = CraftingInput.of(3, 3, Collections.nCopies(9, s.copyWithCount(1)));
                    var r = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level);
                    if (r.isPresent()) {
                        ItemStack res = r.get().value().assemble(in, level.registryAccess());
                        if (!res.isEmpty()) return new Plan(res, 9, 8);
                    }
                }
                return null;
            }
            default -> { return null; }
        }
    }

    @Nullable
    private Plan station(StationType st, ItemStack s, @Nullable WorkAction action) {
        for (RecipeHolder<WorkingRecipe> h : RecipeIndex.forStation(level.getRecipeManager(), st)) {
            WorkingRecipe r = h.value();
            if (r.ingredients().size() != 1 || r.time() > 0 || r.heat() > 0) continue;
            if (action != null && r.action() != action) continue;
            if (!r.ingredients().get(0).ingredient().test(s) || s.getCount() < r.ingredients().get(0).count()) continue;
            return new Plan(r.result().copy(), r.ingredients().get(0).count(), r.work());
        }
        return null;
    }

    private ItemStack headTool() {
        return switch (type) {
            case AUTO_HAMMER -> new ItemStack(ModItems.IRON_HAMMER.get());
            case DRILL_PRESS -> new ItemStack(ModItems.IRON_DRILL.get());
            default -> ItemStack.EMPTY;
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity be) {
        float sp = Math.abs(be.speed) / KineticNetwork.BASE_SPEED;
        if (sp <= 0 || state.getValue(BlockStateProperties.POWERED)) return;
        if (be.type.head) {
            be.progress += sp;
            if (be.progress < 24) return;
            be.progress = 0;
            if (level.getBlockEntity(pos.below()) instanceof StationBlockEntity st) {
                level.blockEvent(pos, state.getBlock(), 1, 0);
                if (be.type == MachineType.MIXER && (st.type == StationType.KITCHEN_STOVE || st.type == StationType.ALCHEMY_TABLE)) st.machineStir();
                else st.applyWork(null, be.headTool(), 1f, true);
            }
            return;
        }
        Plan p = be.recipeFor(be.input);
        if (p == null || (!be.output.isEmpty() && !(ItemStack.isSameItemSameComponents(be.output, p.result()) && be.output.getCount() + p.result().getCount() <= be.output.getMaxStackSize()))) {
            be.progress = 0;
            be.push();
            return;
        }
        be.progress += sp;
        if (level.getGameTime() % 10 == 0) {
            level.blockEvent(pos, state.getBlock(), 1, 0);
            if (level instanceof ServerLevel sl) sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, be.input.copyWithCount(1)),
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.15, 0.05, 0.15, 0.05);
            level.playSound(null, pos, com.realcraft.registry.ModSounds.get(be.type == MachineType.MECHANICAL_SAW ? "saw" : be.type == MachineType.CRUSHER ? "crush" : "join"),
                    SoundSource.BLOCKS, 0.5f, 1.1f);
        }
        if (be.progress >= p.work() * 10) {
            be.progress = 0;
            be.input.shrink(p.consume());
            if (be.input.isEmpty()) be.input = ItemStack.EMPTY;
            if (be.output.isEmpty()) be.output = p.result().copy(); else be.output.grow(p.result().getCount());
            be.sync();
            be.push();
        }
    }

    /** Hands finished items to whatever is in front (conveyor, chest, station). */
    void push() {
        if (output.isEmpty()) return;
        Direction f = getBlockState().getValue(KineticBlocks.FACING);
        BlockPos front = worldPosition.relative(f);
        if (level.getBlockEntity(front) instanceof ConveyorBlockEntity c) {
            if (c.accept(output.copyWithCount(1), f)) { output.shrink(1); if (output.isEmpty()) output = ItemStack.EMPTY; sync(); }
            return;
        }
        var h = level.getCapability(Capabilities.ItemHandler.BLOCK, front, f.getOpposite());
        if (h == null) return;
        ItemStack rest = net.neoforged.neoforge.items.ItemHandlerHelper.insertItem(h, output.copy(), false);
        if (rest.getCount() != output.getCount()) { output = rest; sync(); }
    }

    public void dropAll() {
        Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, input);
        Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, output);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == 1 && level != null && level.isClientSide) { strikeTime = level.getGameTime(); return true; }
        return super.triggerEvent(id, param);
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (!input.isEmpty()) t.put("In", input.save(r));
        if (!output.isEmpty()) t.put("Out", output.save(r));
        t.putFloat("Progress", progress);
    }

    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        input = t.contains("In") ? ItemStack.parseOptional(r, t.getCompound("In")) : ItemStack.EMPTY;
        output = t.contains("Out") ? ItemStack.parseOptional(r, t.getCompound("Out")) : ItemStack.EMPTY;
        progress = t.getFloat("Progress");
    }

    @SuppressWarnings("unused") private static final List<TagKey<Item>> UNUSED = List.of();
}
