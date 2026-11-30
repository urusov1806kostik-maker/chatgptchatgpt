package com.realcraft.liquid;

import com.realcraft.RCConfig;
import com.realcraft.casting.Metal;
import com.realcraft.data.LiquidStack;
import com.realcraft.item.RealToolItem;
import com.realcraft.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** Casting ladle: scoop molten metal from a smelter or crucible, carry it, hold RMB over a mold to pour. */
public class LadleItem extends Item {
    public static final int CAPACITY = 300;
    public static final int POUR_RATE = 6;

    public LadleItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack ladle = player.getItemInHand(hand);
        if (!RCConfig.LADLE.get()) return InteractionResultHolder.pass(ladle);
        BlockHitResult hit = RealToolItem.targetedBlock(player);
        if (hit == null) return InteractionResultHolder.pass(ladle);
        LiquidStack l = Liquids.get(ladle);
        if (l.amount() < CAPACITY) {
            LiquidStack can = Liquids.drain(level, hit.getBlockPos(), l.id(), CAPACITY - l.amount(), true);
            if (can.isMetal()) {
                if (!level.isClientSide) {
                    LiquidStack got = Liquids.drain(level, hit.getBlockPos(), l.id(), CAPACITY - l.amount(), false);
                    Liquids.set(ladle, new LiquidStack(got.id(), l.amount() + got.amount()));
                    level.playSound(null, hit.getBlockPos(), SoundEvents.LAVA_POP, SoundSource.PLAYERS, 0.8f, 0.8f);
                }
                return InteractionResultHolder.sidedSuccess(ladle, level.isClientSide);
            }
        }
        if (!l.isEmpty() && Liquids.fill(level, hit.getBlockPos(), l.withAmount(Math.min(l.amount(), POUR_RATE)), true) > 0) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(ladle);
        }
        return InteractionResultHolder.pass(ladle);
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.BRUSH; }

    @Override
    public void onUseTick(Level level, LivingEntity e, ItemStack ladle, int remaining) {
        if (!(e instanceof Player p)) return;
        BlockHitResult hit = RealToolItem.targetedBlock(p);
        LiquidStack l = Liquids.get(ladle);
        if (hit == null || l.isEmpty()) { p.releaseUsingItem(); return; }
        if (level.isClientSide) {
            // the glowing stream from the ladle lip to the mold
            var eye = p.getEyePosition();
            var look = p.getViewVector(1f);
            var target = hit.getLocation();
            for (int i = 0; i < 2; i++) {
                double t = level.random.nextDouble();
                double x = eye.x + look.x * 0.6 + (target.x - eye.x - look.x * 0.6) * t;
                double y = eye.y - 0.3 + (target.y - eye.y + 0.3) * t;
                double z = eye.z + look.z * 0.6 + (target.z - eye.z - look.z * 0.6) * t;
                level.addParticle(ModParticles.EMBER.get(), x, y, z, 0, -0.05, 0);
            }
            return;
        }
        int n = Liquids.fill(level, hit.getBlockPos(), l.withAmount(Math.min(POUR_RATE, l.amount())), false);
        if (n <= 0) { p.releaseUsingItem(); return; }
        Liquids.set(ladle, l.withAmount(l.amount() - n));
        if ((getUseDuration(ladle, e) - remaining) % 8 == 0) level.playSound(null, hit.getBlockPos(), SoundEvents.LAVA_AMBIENT, SoundSource.PLAYERS, 0.4f, 1.5f);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        LiquidStack l = Liquids.get(s);
        if (l.isEmpty()) tip.add(Component.translatable("tooltip.realcraft.empty").withStyle(ChatFormatting.GRAY));
        else tip.add(Component.translatable("metal.realcraft." + l.metal()).append(": " + l.amount() + " / " + CAPACITY + " mB").withStyle(ChatFormatting.GOLD));
        tip.add(Component.translatable("tooltip.realcraft.ladle").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static int color(ItemStack s) {
        LiquidStack l = Liquids.get(s);
        Metal m = Metal.get(l.metal());
        return m == null ? 0xFF8800 : m.liquidColor();
    }
}
