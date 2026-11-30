package com.realcraft.kinetic;

import com.realcraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Conveyor belt carrying one item at a time toward its front. Powered conveyors pass power along the line. */
public class ConveyorBlockEntity extends KineticBlockEntity {
    private ItemStack item = ItemStack.EMPTY;
    private float pos;
    private Direction from = Direction.NORTH;

    public ConveyorBlockEntity(BlockPos p, BlockState s) { super(ModBlockEntities.CONVEYOR.get(), p, s); }

    public ItemStack getItem() { return item; }
    public float getPos() { return pos; }
    @Override public int demand() { return 1; }

    public boolean accept(ItemStack s, Direction movingDir) {
        if (!item.isEmpty() || s.isEmpty()) return false;
        item = s.copy();
        pos = 0;
        from = movingDir;
        sync();
        return true;
    }

    public ItemStack take() {
        ItemStack r = item;
        item = ItemStack.EMPTY;
        sync();
        return r;
    }

    public static void serverTick(Level level, BlockPos p, BlockState state, ConveyorBlockEntity be) {
        float sp = Math.abs(be.speed) / KineticNetwork.BASE_SPEED;
        if (sp <= 0 || state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED)) return;
        Direction f = state.getValue(KineticBlocks.FACING);
        if (be.item.isEmpty()) {
            if (level.getGameTime() % 8 == 0) {
                for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(p).expandTowards(0, 0.3, 0))) {
                    ItemStack s = e.getItem();
                    be.accept(s.split(1), f);
                    if (s.isEmpty()) e.discard(); else e.setItem(s);
                    break;
                }
            }
            return;
        }
        be.pos = Math.min(1f, be.pos + 0.05f * sp);
        if (be.pos >= 1f) {
            BlockPos front = p.relative(f);
            boolean moved = false;
            if (level.getBlockEntity(front) instanceof ConveyorBlockEntity c) moved = c.accept(be.item, f);
            else if (level.getBlockEntity(front) instanceof MachineBlockEntity m) {
                ItemStack rest = m.insert(be.item, false);
                moved = rest.isEmpty();
                if (!moved) be.item = rest;
            } else {
                var h = level.getCapability(Capabilities.ItemHandler.BLOCK, front, f.getOpposite());
                if (h != null) {
                    ItemStack rest = net.neoforged.neoforge.items.ItemHandlerHelper.insertItem(h, be.item, false);
                    moved = rest.isEmpty();
                } else if (level.getBlockState(front).isAir()) {
                    ItemEntity e = new ItemEntity(level, front.getX() + 0.5, front.getY() + 0.3, front.getZ() + 0.5, be.item);
                    e.setDeltaMovement(f.getStepX() * 0.1, 0.05, f.getStepZ() * 0.1);
                    level.addFreshEntity(e);
                    moved = true;
                }
            }
            if (moved) { be.item = ItemStack.EMPTY; be.pos = 0; }
            be.sync();
        } else if (level.getGameTime() % 5 == 0) be.sync();
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (!item.isEmpty()) t.put("Item", item.save(r));
        t.putFloat("Pos", pos);
    }

    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        item = t.contains("Item") ? ItemStack.parseOptional(r, t.getCompound("Item")) : ItemStack.EMPTY;
        pos = t.getFloat("Pos");
    }
}
