package com.realcraft.construction;

import com.realcraft.RCConfig;
import com.realcraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** A block being built in place. Stores the final block state(s), the item it was made from, and the build progress. */
public class ConstructionBlockEntity extends BlockEntity {
    public record Part(BlockPos offset, BlockState state) {}

    private final List<Part> parts = new ArrayList<>();
    private ItemStack refund = ItemStack.EMPTY;
    private ConstructionKind kind = ConstructionKind.GENERIC;
    private int step;
    public long strikeTime = -100;

    public ConstructionBlockEntity(BlockPos p, BlockState s) { super(ModBlockEntities.CONSTRUCTION.get(), p, s); }

    public void setup(ConstructionKind k, List<Part> ps, ItemStack refund) {
        this.kind = k;
        parts.clear();
        parts.addAll(ps);
        this.refund = refund;
        sync();
    }

    public ConstructionKind kind() { return kind; }
    public List<Part> parts() { return parts; }
    public BlockState target() { return parts.isEmpty() ? Blocks.AIR.defaultBlockState() : parts.get(0).state(); }
    public int step() { return step; }
    public int totalSteps() { return Math.max(1, (int) Math.ceil(kind.steps / RCConfig.FAST_BUILD.get())); }
    /** Visual progress 0..1 in "kind steps", independent of the fast-build multiplier. */
    public float progress() { return Math.min(1f, step / (float) totalSteps()); }
    public ItemStack refund() { return refund; }

    /** One building action (hammer or hands). Returns true when finished. */
    public boolean work() {
        if (!(level instanceof ServerLevel sl)) return false;
        step++;
        BlockState t = target();
        SoundType st = t.getSoundType();
        level.playSound(null, worldPosition, st.getPlaceSound(), SoundSource.BLOCKS, 0.8f, 0.9f + level.random.nextFloat() * 0.2f);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, t), worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                8, 0.3, 0.3, 0.3, 0.05);
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);
        if (step < totalSteps()) { sync(); return false; }
        finish();
        return true;
    }

    private void finish() {
        BlockPos base = worldPosition;
        List<Part> ps = new ArrayList<>(parts);
        parts.clear();
        for (Part p : ps) {
            BlockPos at = base.offset(p.offset());
            BlockState s = p.state();
            level.setBlock(at, s, Block.UPDATE_ALL);
        }
        for (Part p : ps) {
            BlockPos at = base.offset(p.offset());
            BlockState fixed = Block.updateFromNeighbourShapes(level.getBlockState(at), level, at);
            if (fixed != level.getBlockState(at)) level.setBlock(at, fixed, Block.UPDATE_ALL);
        }
    }

    void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == 1 && level != null && level.isClientSide) { strikeTime = level.getGameTime(); return true; }
        return super.triggerEvent(id, param);
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        t.putString("Kind", kind.name());
        t.putInt("Step", step);
        if (!refund.isEmpty()) t.put("Refund", refund.save(r));
        ListTag l = new ListTag();
        for (Part p : parts) {
            CompoundTag c = new CompoundTag();
            c.put("Off", NbtUtils.writeBlockPos(p.offset()));
            c.put("State", NbtUtils.writeBlockState(p.state()));
            l.add(c);
        }
        t.put("Parts", l);
    }

    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        try { kind = ConstructionKind.valueOf(t.getString("Kind")); } catch (Exception e) { kind = ConstructionKind.GENERIC; }
        step = t.getInt("Step");
        refund = t.contains("Refund") ? ItemStack.parseOptional(r, t.getCompound("Refund")) : ItemStack.EMPTY;
        parts.clear();
        var blocks = r.lookupOrThrow(Registries.BLOCK);
        for (Tag x : t.getList("Parts", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            parts.add(new Part(NbtUtils.readBlockPos(c, "Off").orElse(BlockPos.ZERO), NbtUtils.readBlockState(blocks, c.getCompound("State"))));
        }
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @SuppressWarnings("unused") private static final Object OPS = NbtOps.INSTANCE;
}
