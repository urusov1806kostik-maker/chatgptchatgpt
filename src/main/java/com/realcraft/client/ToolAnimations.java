package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realcraft.item.RealToolItem;
import com.realcraft.item.ToolKind;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * First-person tool motions: the saw and plane stroke back and forth, the drill spins, the knife slices,
 * the rolling pin rolls, the pestle grinds in circles, the needle stitches and the hammer swings overhead.
 * Third-person and other players see the matching brush/arm-swing poses, which are synced by vanilla.
 */
public class ToolAnimations implements IClientItemExtensions {
    private final ToolKind kind;

    public ToolAnimations(ToolKind kind) { this.kind = kind; }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partial, float equip, float swing) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        if (player.isUsingItem() && player.getUseItem() == stack && stack.getItem() instanceof RealToolItem) {
            float t = stack.getUseDuration(player) - player.getUseItemRemainingTicks() + partial;
            float ph = t * (float) (Math.PI * 2 / RealToolItem.STROKE_INTERVAL);
            float s = Mth.sin(ph);
            pose.translate(side * 0.56f, -0.52f, -0.72f);
            switch (kind) {
                case SAW -> {
                    pose.translate(-side * 0.12f, -0.08f, s * 0.16f);
                    pose.mulPose(Axis.XP.rotationDegrees(-25 + s * 4));
                    pose.mulPose(Axis.YP.rotationDegrees(side * 10));
                }
                case PLANE -> {
                    pose.translate(-side * 0.1f, -0.14f - Math.abs(s) * 0.02f, s * 0.2f);
                    pose.mulPose(Axis.XP.rotationDegrees(-35));
                }
                case DRILL -> {
                    pose.translate(-side * 0.08f, -0.05f, -0.05f + Math.abs(s) * 0.03f);
                    pose.mulPose(Axis.XP.rotationDegrees(-60));
                    pose.mulPose(Axis.YP.rotationDegrees(t * 48f));
                }
                case KNIFE -> {
                    pose.translate(-side * 0.08f, -Math.abs(s) * 0.14f, -0.05f);
                    pose.mulPose(Axis.XP.rotationDegrees(-30 - Math.abs(s) * 25));
                }
                case ROLLING_PIN -> {
                    pose.translate(-side * 0.15f, -0.15f, s * 0.14f);
                    pose.mulPose(Axis.YP.rotationDegrees(side * 90));
                    pose.mulPose(Axis.ZP.rotationDegrees(s * 40));
                }
                case PESTLE -> {
                    float c = Mth.cos(ph);
                    pose.translate(-side * 0.1f + c * 0.06f, -0.1f, s * 0.06f);
                    pose.mulPose(Axis.XP.rotationDegrees(-70));
                }
                case NEEDLE -> {
                    float poke = s * s;
                    pose.translate(-side * 0.08f, -0.05f - poke * 0.08f, -poke * 0.12f);
                    pose.mulPose(Axis.XP.rotationDegrees(-40 - poke * 30));
                }
                case PAINT_BRUSH -> {
                    pose.translate(-side * 0.1f + s * 0.12f, -0.1f, -0.05f);
                    pose.mulPose(Axis.XP.rotationDegrees(-45));
                    pose.mulPose(Axis.ZP.rotationDegrees(s * 25));
                }
                case PINCERS -> {
                    pose.translate(-side * 0.08f, -0.08f, -0.05f);
                    pose.mulPose(Axis.XP.rotationDegrees(-40));
                    pose.mulPose(Axis.YP.rotationDegrees(s * 20));
                }
                default -> {}
            }
            return true;
        }
        if ((kind == ToolKind.HAMMER || kind == ToolKind.CHISEL) && swing > 0) {
            float k = Mth.sin(swing * (float) Math.PI);
            float rise = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
            pose.translate(side * 0.56f, -0.52f + equip * -0.6f, -0.72f);
            pose.translate(0, rise * 0.2f - k * 0.15f, -k * 0.1f);
            pose.mulPose(Axis.XP.rotationDegrees(rise * 50f - k * 85f));
            pose.mulPose(Axis.ZP.rotationDegrees(side * k * 10f));
            return true;
        }
        return false;
    }
}
