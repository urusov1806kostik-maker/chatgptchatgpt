package com.realcraft.kinetic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Anything that turns: shafts, gears, pulleys, sources and machines. The network solver sets one shared speed
 * (sign = direction) for every connected part; parts only render and work according to it.
 */
public class KineticBlockEntity extends BlockEntity {
    protected float speed;
    @Nullable protected BlockPos beltLink;
    public boolean overloaded;

    public KineticBlockEntity(BlockEntityType<?> t, BlockPos p, BlockState s) { super(t, p, s); }

    public float getSpeed() { return speed; }

    public void setSpeed(float s, boolean over) {
        if (s != speed || over != overloaded) {
            speed = s;
            overloaded = over;
            sync();
        }
    }

    public KineticBlock kineticBlock() { return (KineticBlock) getBlockState().getBlock(); }

    @Nullable public BlockPos beltLink() { return beltLink; }

    public void setBeltLink(@Nullable BlockPos p) { beltLink = p; sync(); }

    public int supply() { return 0; }

    public int demand() { return kineticBlock().demand(getBlockState()); }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) KineticNetwork.schedule(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
    }

    protected void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        t.putFloat("Speed", speed);
        t.putBoolean("Over", overloaded);
        if (beltLink != null) t.put("Belt", NbtUtils.writeBlockPos(beltLink));
    }

    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        speed = t.getFloat("Speed");
        overloaded = t.getBoolean("Over");
        beltLink = NbtUtils.readBlockPos(t, "Belt").orElse(null);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    /** Rotation angle in degrees for rendering. */
    public float angle(float partialTime) {
        float a = partialTime * speed * 0.6f;
        if (kineticBlock().isGear(getBlockState())) {
            Direction.Axis ax = kineticBlock().axis(getBlockState());
            int parity = switch (ax) {
                case X -> worldPosition.getY() + worldPosition.getZ();
                case Y -> worldPosition.getX() + worldPosition.getZ();
                default -> worldPosition.getX() + worldPosition.getY();
            };
            if ((parity & 1) == 1) a += 22.5f;
        }
        return a;
    }
}
