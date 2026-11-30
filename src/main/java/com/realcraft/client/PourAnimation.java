package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Jug / ladle tilt forward smoothly while pouring. */
public class PourAnimation implements IClientItemExtensions {
    @Override
    public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer p, HumanoidArm arm, ItemStack s, float pt, float equip, float swing) {
        if (!(p.isUsingItem() && p.getUseItem() == s)) return false;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float t = Math.min(1f, (p.getTicksUsingItem() + pt) / 8f);
        float wob = Mth.sin((p.getTicksUsingItem() + pt) * 0.3f) * 2f;
        ps.translate(side * 0.5f, -0.45f, -0.75f);
        ps.mulPose(Axis.ZP.rotationDegrees(side * -(55f * t) + wob));
        ps.mulPose(Axis.XP.rotationDegrees(-15f * t));
        return true;
    }
}
