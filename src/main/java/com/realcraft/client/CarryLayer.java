package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realcraft.RCConfig;
import com.realcraft.packaging.PackageRules;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemStack;

/** A full crate, barrel or bundle carried in front of the chest with both arms (third person). */
public class CarryLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public CarryLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> p) { super(p); }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer pl, float limb, float limbAmt, float pt, float age, float yaw, float pitch) {
        if (!RCConfig.HEAVY_CARRY.get() || !RCConfig.EXTRA_RENDERING.get() || pl.isInvisible()) return;
        ItemStack s = pl.getMainHandItem();
        if (!PackageRules.isHeavyLoad(s)) s = pl.getOffhandItem();
        if (!PackageRules.isHeavyLoad(s)) return;
        float sc = 0.62f;
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        ps.translate(0, 13.5f / 16f, -2.4f / 16f);
        ps.mulPose(Axis.XP.rotationDegrees(180));      // model space has y down; turn so the crate stands upright in front
        ps.scale(sc, sc, sc);
        ps.translate(0, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180));
        ps.translate(-0.5, 0, -0.5);
        PackageRenderer.drawItem(s, ps, buf, light);
        ps.popPose();
    }
}
