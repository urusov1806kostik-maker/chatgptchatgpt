package com.realcraft.liquid;

import com.realcraft.RCConfig;
import com.realcraft.data.LiquidStack;
import com.realcraft.item.RealToolItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/**
 * Clay jug (1000 mB). RMB water to fill, hold RMB on a cauldron / jug / tub / alchemy table to pour slowly,
 * with an empty bottle or bucket in the other hand RMB the air to fill it. Sneak+RMB places the jug.
 */
public class JugItem extends BlockItem {
    public static final int CAPACITY = 1000;
    public static final int POUR_RATE = 25;

    public JugItem(Block block, Properties p) { super(block, p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getPlayer() != null && ctx.getPlayer().isSecondaryUseActive()) return super.useOn(ctx);
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack jug = player.getItemInHand(hand);
        if (!RCConfig.LIQUIDS.get()) return InteractionResultHolder.pass(jug);
        LiquidStack l = Liquids.get(jug);
        // fill a bottle / bucket held in the other hand
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        int need = Liquids.containerSize(other);
        if (need > 0 && !l.isEmpty() && l.amount() >= need) {
            ItemStack filled = Liquids.fillContainer(other, l);
            if (!filled.isEmpty()) {
                if (!level.isClientSide) {
                    Liquids.set(jug, l.withAmount(l.amount() - need));
                    other.shrink(1);
                    if (!player.addItem(filled)) player.drop(filled, false);
                    level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8f, 1f);
                }
                return InteractionResultHolder.sidedSuccess(jug, level.isClientSide);
            }
        }
        // scoop from water
        BlockHitResult water = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (water.getType() == HitResult.Type.BLOCK && level.getFluidState(water.getBlockPos()).is(Fluids.WATER)
                && (l.isEmpty() || l.id().equals("water")) && l.amount() < CAPACITY) {
            if (!level.isClientSide) {
                Liquids.set(jug, new LiquidStack("water", CAPACITY));
                level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.8f, 1.2f);
                if (level instanceof ServerLevel sl) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE_POP,
                        water.getLocation().x, water.getLocation().y, water.getLocation().z, 8, 0.2, 0.05, 0.2, 0.02);
            }
            return InteractionResultHolder.sidedSuccess(jug, level.isClientSide);
        }
        BlockHitResult hit = RealToolItem.targetedBlock(player);
        if (hit == null) return InteractionResultHolder.pass(jug);
        BlockPos pos = hit.getBlockPos();
        // take from the target (cauldron, jug, crucible) when the jug is not full
        if (l.amount() < CAPACITY) {
            LiquidStack can = Liquids.drain(level, pos, l.id(), CAPACITY - l.amount(), true);
            if (!can.isEmpty() && !can.isMetal() && (l.isEmpty() || Liquids.fill(level, pos, l, true) == 0)) {
                if (!level.isClientSide) {
                    LiquidStack got = Liquids.drain(level, pos, l.id(), CAPACITY - l.amount(), false);
                    Liquids.set(jug, new LiquidStack(got.id(), l.amount() + got.amount()));
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.7f, 1.1f);
                }
                return InteractionResultHolder.sidedSuccess(jug, level.isClientSide);
            }
        }
        if (!l.isEmpty() && Liquids.fill(level, pos, l.withAmount(Math.min(l.amount(), 1000)), true) > 0) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(jug);
        }
        return InteractionResultHolder.pass(jug);
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.BRUSH; }

    @Override
    public void onUseTick(Level level, LivingEntity e, ItemStack jug, int remaining) {
        if (!(e instanceof Player p)) return;
        BlockHitResult hit = RealToolItem.targetedBlock(p);
        LiquidStack l = Liquids.get(jug);
        if (hit == null || l.isEmpty()) { p.releaseUsingItem(); return; }
        if (level.isClientSide) return;
        int elapsed = getUseDuration(jug, e) - remaining;
        // cauldron levels need 333 mB at once: tip for a moment, then pour the chunk
        int chunk = Liquids.fill(level, hit.getBlockPos(), l, true);
        if (chunk <= 0) { p.releaseUsingItem(); return; }
        if (chunk >= 250 && elapsed % 10 != 9) return;
        int n = chunk >= 250 ? chunk : Math.min(POUR_RATE, chunk);
        int done = Liquids.fill(level, hit.getBlockPos(), l.withAmount(n), false);
        Liquids.set(jug, l.withAmount(l.amount() - done));
        if (elapsed % 6 == 0) level.playSound(null, hit.getBlockPos(), l.id().equals("lava") ? SoundEvents.LAVA_POP : SoundEvents.BOTTLE_EMPTY,
                SoundSource.PLAYERS, 0.4f, 0.9f + level.random.nextFloat() * 0.3f);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        LiquidStack l = Liquids.get(s);
        if (l.isEmpty()) tip.add(Component.translatable("tooltip.realcraft.empty").withStyle(ChatFormatting.GRAY));
        else tip.add(Component.translatable("liquid.realcraft." + l.id().replace(':', '.')).append(": " + l.amount() + " / " + CAPACITY + " mB").withStyle(ChatFormatting.AQUA));
        tip.add(Component.translatable("tooltip.realcraft.jug").withStyle(ChatFormatting.DARK_GRAY));
    }
}
