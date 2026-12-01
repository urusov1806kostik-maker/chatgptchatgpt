package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.item.RealToolItem;
import com.realcraft.item.TongsItem;
import com.realcraft.liquid.JugItem;
import com.realcraft.liquid.LadleItem;
import com.realcraft.registry.ModBlocks;
import com.realcraft.station.StationBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * First-person two-handed work: the free hand holds the board while sawing, steadies the workpiece, helps carry
 * tongs, supports a pouring jug, draws the bowstring, both hands knead dough and turn a crank.
 * Uses the player's own arm model, so classic and slim skins both work.
 */
@EventBusSubscriber(modid = RealCraft.MODID, value = Dist.CLIENT)
public final class HandAnimations {
    private HandAnimations() {}

    /** Draws an arm with vanilla's first-person arm transform plus an offset and extra pitch. */
    static void arm(PoseStack ps, MultiBufferSource buf, int light, HumanoidArm side, float dx, float dy, float dz, float pitch, float yaw) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer p = mc.player;
        float f = side == HumanoidArm.RIGHT ? 1f : -1f;
        ps.pushPose();
        ps.translate(f * (0.64f + dx), -0.6f + dy, -0.72f + dz);
        ps.mulPose(Axis.YP.rotationDegrees(f * (45f + yaw)));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.translate(f * -1f, 3.6f, 3.5f);
        ps.mulPose(Axis.ZP.rotationDegrees(f * 120f));
        ps.mulPose(Axis.XP.rotationDegrees(200f));
        ps.mulPose(Axis.YP.rotationDegrees(f * -135f));
        ps.translate(f * 5.6f, 0f, 0f);
        PlayerRenderer r = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(p);
        if (side == HumanoidArm.RIGHT) r.renderRightHand(ps, buf, light, p); else r.renderLeftHand(ps, buf, light, p);
        ps.popPose();
    }

    enum Pose { NONE, HOLD_WORKPIECE, BOTH_HOLD, KNEAD, CRANK, POUR, BOW, TONGS_CARRY, CARRY }

    static Pose pose(AbstractClientPlayer p, ItemStack main) {
        Minecraft mc = Minecraft.getInstance();
        if (com.realcraft.packaging.PackageRules.isHeavyLoad(main) && com.realcraft.RCConfig.HEAVY_CARRY.get()) return Pose.CARRY;
        if (ClientKeys.holding) return Pose.BOTH_HOLD;
        if (p.isUsingItem() && p.getUsedItemHand() == InteractionHand.MAIN_HAND) {
            ItemStack u = p.getUseItem();
            if (u.getItem() instanceof RealToolItem) return Pose.HOLD_WORKPIECE;
            if (u.getItem() instanceof JugItem || u.getItem() instanceof LadleItem) return Pose.POUR;
            if (u.getItem() instanceof BowItem || u.getItem() instanceof CrossbowItem) return Pose.BOW;
        }
        boolean use = mc.options.keyUse.isDown();
        if (use && main.isEmpty() && mc.hitResult instanceof BlockHitResult bh && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            if (mc.level.getBlockState(bh.getBlockPos()).is(ModBlocks.HAND_CRANK.get())) return Pose.CRANK;
            if (mc.level.getBlockEntity(bh.getBlockPos()) instanceof StationBlockEntity be && be.currentPlan() != null && be.currentPlan().tool() == null)
                return Pose.KNEAD;
        }
        if (main.getItem() instanceof TongsItem && !TongsItem.getHeld(main).isEmpty() && p.getOffhandItem().isEmpty()) return Pose.TONGS_CARRY;
        return Pose.NONE;
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getHand() == InteractionHand.OFF_HAND && RCConfig.HAND_ANIMATIONS.get() && mc.player != null && com.realcraft.packaging.PackageRules.isHeavyLoad(mc.player.getMainHandItem())) {
            e.setCanceled(true);   // both hands are busy carrying
            return;
        }
        if (!RCConfig.HAND_ANIMATIONS.get() || e.getHand() != InteractionHand.MAIN_HAND) return;
        AbstractClientPlayer p = mc.player;
        if (p == null || p.isInvisible()) return;
        Pose pose = pose(p, e.getItemStack());
        if (pose == Pose.NONE) return;
        HumanoidArm main = p.getMainArm(), off = main.getOpposite();
        float t = p.tickCount + e.getPartialTick();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource buf = e.getMultiBufferSource();
        int light = e.getPackedLight();
        boolean offFree = p.getOffhandItem().isEmpty();
        switch (pose) {
            case HOLD_WORKPIECE -> {
                // the free hand presses the board / workpiece down while the tool hand works
                if (offFree) arm(ps, buf, light, off, -0.05f, -0.12f + Mth.sin(t * 0.6f) * 0.01f, -0.05f, -25f, 15f);
            }
            case BOTH_HOLD -> {
                arm(ps, buf, light, off, -0.1f, 0.02f, -0.1f, -15f, 20f);
                if (e.getItemStack().isEmpty()) { e.setCanceled(true); arm(ps, buf, light, main, -0.1f, 0.02f, -0.1f, -15f, 20f); }
            }
            case KNEAD -> {
                e.setCanceled(true);
                float s1 = Mth.sin(t * 0.7f), s2 = Mth.sin(t * 0.7f + Mth.PI);
                arm(ps, buf, light, main, -0.08f, -0.1f - Math.max(0, s1) * 0.12f, -0.1f + s1 * 0.05f, -30f - s1 * 12f, 18f);
                if (offFree) arm(ps, buf, light, off, -0.08f, -0.1f - Math.max(0, s2) * 0.12f, -0.1f + s2 * 0.05f, -30f - s2 * 12f, 18f);
            }
            case CRANK -> {
                e.setCanceled(true);
                float a = t * 0.35f;
                arm(ps, buf, light, main, -0.05f + Mth.cos(a) * 0.12f, -0.05f + Mth.sin(a) * 0.12f, -0.1f, -10f, 10f);
            }
            case POUR -> {
                if (offFree) arm(ps, buf, light, off, -0.2f, -0.18f, -0.05f, -40f, 35f);
            }
            case BOW -> {
                float draw = Math.min(1f, p.getTicksUsingItem() / 20f);
                if (offFree) arm(ps, buf, light, off, -0.25f, 0.05f, 0.1f + draw * 0.2f, -5f, 40f);
            }
            case CARRY -> {
                // a crate, barrel or bundle held in front with both arms
                e.setCanceled(true);
                float bob = Mth.sin(t * 0.25f) * 0.012f;
                arm(ps, buf, light, main, -0.3f, -0.08f + bob, 0.05f, -5f, 38f);
                arm(ps, buf, light, off, -0.3f, -0.08f + bob, 0.05f, -5f, 38f);
                ps.pushPose();
                ps.translate(0, -0.72 + bob, -1.25);
                ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(14));
                ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));   // front (label) towards the player
                ps.scale(0.5f, 0.5f, 0.5f);
                ps.translate(-0.5, 0, -0.5);
                PackageRenderer.drawItem(e.getItemStack(), ps, buf, light);
                ps.popPose();
            }
            case TONGS_CARRY -> {
                arm(ps, buf, light, off, -0.25f, -0.05f, -0.15f, -20f, 30f);
            }
            default -> {}
        }
    }
}
