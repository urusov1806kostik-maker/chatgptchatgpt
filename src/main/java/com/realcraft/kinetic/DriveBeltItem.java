package com.realcraft.kinetic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Leather drive belt: RMB one pulley, then another pulley with the same axis up to 8 blocks away. */
public class DriveBeltItem extends Item {
    public DriveBeltItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof KineticBlocks.Pulley)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack s = ctx.getItemInHand();
        CompoundTag tag = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var first = NbtUtils.readBlockPos(tag, "First");
        var player = ctx.getPlayer();
        if (first.isEmpty() || first.get().equals(pos)) {
            tag.put("First", NbtUtils.writeBlockPos(pos));
            s.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            if (player != null) player.displayClientMessage(Component.translatable("message.realcraft.belt_first"), true);
            return InteractionResult.CONSUME;
        }
        BlockPos a = first.get();
        s.remove(DataComponents.CUSTOM_DATA);
        var sa = level.getBlockState(a);
        var sb = level.getBlockState(pos);
        boolean ok = sa.getBlock() instanceof KineticBlocks.Pulley && sa.getValue(KineticBlocks.AXIS) == sb.getValue(KineticBlocks.AXIS)
                && a.distManhattan(pos) <= 8 && axisCoord(a, sa.getValue(KineticBlocks.AXIS)) == axisCoord(pos, sb.getValue(KineticBlocks.AXIS))
                && level.getBlockEntity(a) instanceof KineticBlockEntity ka && ka.beltLink() == null
                && level.getBlockEntity(pos) instanceof KineticBlockEntity kb && kb.beltLink() == null;
        if (!ok) {
            if (player != null) player.displayClientMessage(Component.translatable("message.realcraft.belt_bad"), true);
            return InteractionResult.FAIL;
        }
        ((KineticBlockEntity) level.getBlockEntity(a)).setBeltLink(pos);
        ((KineticBlockEntity) level.getBlockEntity(pos)).setBeltLink(a);
        KineticNetwork.schedule(level, a);
        level.playSound(null, pos, SoundEvents.LEASH_KNOT_PLACE, SoundSource.BLOCKS, 1f, 1f);
        if (player == null || !player.getAbilities().instabuild) s.shrink(1);
        return InteractionResult.CONSUME;
    }

    private static int axisCoord(BlockPos p, net.minecraft.core.Direction.Axis a) { return a.choose(p.getX(), p.getY(), p.getZ()); }
}
