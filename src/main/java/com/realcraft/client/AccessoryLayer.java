package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realcraft.accessory.Accessories;
import com.realcraft.jewelry.JewelryItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the craftsman's belt with its tools and pouch, and worn jewellery, on the player model (seen by everyone). */
public class AccessoryLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public AccessoryLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    static final float P = 1 / 16f;

    static void b(VertexConsumer vc, PoseStack ps, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite sp, int rgb, int light) {
        RenderUtil.box(vc, ps.last(), x0 * P, y0 * P, z0 * P, x1 * P, y1 * P, z1 * P, sp, rgb, 255, light, 7);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer pl, float limb, float limbAmt, float pt, float age, float yaw, float pitch) {
        Accessories a = Accessories.get(pl);
        if (pl.isInvisible() || !com.realcraft.RCConfig.EXTRA_RENDERING.get()) return;
        VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        var leather = KineticRenderer.sprite("minecraft", "block/brown_terracotta");
        var gold = KineticRenderer.sprite("minecraft", "block/gold_block");
        var white = KineticRenderer.sprite("minecraft", "block/white_concrete");
        PlayerModel<AbstractClientPlayer> m = getParentModel();
        if (!a.get(Accessories.BELT).isEmpty()) {
            ps.pushPose();
            m.body.translateAndRotate(ps);
            b(vc, ps, -4.4f, 9.6f, -2.4f, 4.4f, 11.2f, 2.4f, leather, 0xFFFFFF, light);
            b(vc, ps, -1f, 9.4f, -2.7f, 1f, 11.4f, -2.3f, gold, 0xFFFFFF, light);
            float[][] spots = {{-4.6f, 0, 0}, {4.6f, 0, 0}, {-3f, 0, 2.6f}, {3f, 0, 2.6f}, {-2.6f, 0, -2.7f}, {2.6f, 0, -2.7f}};
            for (int i = 0; i < Accessories.TOOLS; i++) {
                ItemStack s = a.get(Accessories.TOOL0 + i);
                if (s.isEmpty()) continue;
                ps.pushPose();
                ps.translate(spots[i][0] * P, 12.5f * P, spots[i][2] * P);
                ps.mulPose(Axis.ZP.rotationDegrees(180));
                ps.mulPose(Axis.YP.rotationDegrees(spots[i][0] < 0 ? 90 : -90));
                ps.mulPose(Axis.ZP.rotationDegrees(135));
                ps.scale(0.42f, 0.42f, 0.42f);
                Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, buf, pl.level(), pl.getId() + i);
                ps.popPose();
            }
            if (!a.get(Accessories.POUCH).isEmpty()) {
                b(vc, ps, 1.2f, 10.5f, 2.3f, 3.8f, 13.5f, 3.6f, leather, 0xC08040, light);
                b(vc, ps, 1.2f, 10.2f, 2.2f, 3.8f, 11.2f, 3.7f, leather, 0x8A5A2A, light);
            }
            ps.popPose();
        }
        // ---- jewellery
        ItemStack crown = a.get(Accessories.CROWN);
        if (crown.getItem() instanceof JewelryItem) {
            ps.pushPose();
            m.head.translateAndRotate(ps);
            int gem = JewelryItem.gemColor(JewelryItem.gem(crown));
            b(vc, ps, -4.6f, -9.6f, -4.6f, 4.6f, -8.2f, 4.6f, gold, 0xFFFFFF, light);
            for (int i = 0; i < 4; i++) {
                float x = -3.5f + i * 2.33f;
                b(vc, ps, x - 0.5f, -11f, -4.7f, x + 0.5f, -9.6f, -4.2f, gold, 0xFFFFFF, light);
                b(vc, ps, x - 0.5f, -11f, 4.2f, x + 0.5f, -9.6f, 4.7f, gold, 0xFFFFFF, light);
            }
            b(vc, ps, -0.8f, -9.4f, -4.9f, 0.8f, -8.4f, -4.5f, white, gem, light);
            ps.popPose();
        }
        ItemStack neck = a.get(Accessories.NECK);
        if (neck.getItem() instanceof JewelryItem j) {
            ps.pushPose();
            m.body.translateAndRotate(ps);
            b(vc, ps, -3f, 0f, -2.25f, 3f, 0.4f, -2.05f, gold, 0xFFFFFF, light);
            b(vc, ps, -0.2f, 0.4f, -2.25f, 0.2f, 2.6f, -2.05f, gold, 0xFFFFFF, light);
            if (j.kind != JewelryItem.Kind.CHAIN) {
                float r = j.kind == JewelryItem.Kind.MEDALLION ? 1.4f : 0.9f;
                b(vc, ps, -r, 2.6f, -2.5f, r, 2.6f + r * 2, -2.1f, gold, 0xFFFFFF, light);
                b(vc, ps, -r * 0.5f, 2.6f + r * 0.5f, -2.7f, r * 0.5f, 2.6f + r * 1.5f, -2.4f, white, JewelryItem.gemColor(JewelryItem.gem(neck)), light);
            }
            ps.popPose();
        }
        ItemStack brooch = a.get(Accessories.BROOCH);
        if (brooch.getItem() instanceof JewelryItem) {
            ps.pushPose();
            m.body.translateAndRotate(ps);
            b(vc, ps, 1.5f, 2f, -2.4f, 2.7f, 3.2f, -2.05f, gold, 0xFFFFFF, light);
            b(vc, ps, 1.8f, 2.3f, -2.55f, 2.4f, 2.9f, -2.35f, white, JewelryItem.gemColor(JewelryItem.gem(brooch)), light);
            ps.popPose();
        }
        boolean slim = pl.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        float w = slim ? 1.5f : 2f;
        for (int k = 0; k < 3; k++) {
            ItemStack s = a.get(k == 0 ? Accessories.RING1 : k == 1 ? Accessories.RING2 : Accessories.BRACELET);
            if (!(s.getItem() instanceof JewelryItem)) continue;
            ps.pushPose();
            (k == 1 ? m.leftArm : m.rightArm).translateAndRotate(ps);
            float cx = (k == 1 ? 1 : -1) * (slim ? 0.5f : 1f);
            int gem = JewelryItem.gemColor(JewelryItem.gem(s));
            if (k == 2) {
                b(vc, ps, cx - w - 0.25f, 6.5f, -2.25f, cx + w + 0.25f, 7.5f, 2.25f, gold, 0xFFFFFF, light);
                b(vc, ps, cx - 0.4f, 6.6f, -2.45f, cx + 0.4f, 7.4f, -2.25f, white, gem, light);
            } else {
                b(vc, ps, cx - w - 0.2f, 9f, -2.2f, cx + w + 0.2f, 9.6f, 2.2f, gold, 0xFFFFFF, light);
                b(vc, ps, cx - 0.4f, 8.9f, -2.45f, cx + 0.4f, 9.7f, -2.2f, white, gem, light);
            }
            ps.popPose();
        }
    }
}
