package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.realcraft.RealCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;

/** Small helpers for drawing liquid boxes (molten metal, streams). */
public final class RenderUtil {
    private RenderUtil() {}

    public static TextureAtlasSprite molten() {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(RealCraft.id("block/molten_metal"));
    }

    /** Axis-aligned textured box; rgb tint, alpha 0..255. Only the faces in the mask are drawn (UP=1, DOWN=2, sides=4). */
    public static void box(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1,
                           TextureAtlasSprite sp, int rgb, int alpha, int light, int mask) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        Matrix4f m = pose.pose();
        float u0 = sp.getU0(), u1 = sp.getU1(), v0 = sp.getV0(), v1 = sp.getV1();
        float vs = sp.getV0() + (sp.getV1() - sp.getV0()) * Math.min(1f, (y1 - y0));
        if ((mask & 1) != 0) {
            q(vc, m, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, r, g, b, alpha, light, 0, 1, 0);
        }
        if ((mask & 2) != 0) {
            q(vc, m, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, r, g, b, alpha, light, 0, -1, 0);
        }
        if ((mask & 4) != 0) {
            q(vc, m, pose, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0, u0, v0, u1, vs, r, g, b, alpha, light, 0, 0, -1);
            q(vc, m, pose, x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1, u0, v0, u1, vs, r, g, b, alpha, light, 0, 0, 1);
            q(vc, m, pose, x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1, u0, v0, u1, vs, r, g, b, alpha, light, -1, 0, 0);
            q(vc, m, pose, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0, u0, v0, u1, vs, r, g, b, alpha, light, 1, 0, 0);
        }
    }

    private static void q(VertexConsumer vc, Matrix4f m, PoseStack.Pose pose,
                          float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
                          float u0, float v0, float u1, float v1, int r, int g, int b, int a, int light, float nx, float ny, float nz) {
        vc.addVertex(m, ax, ay, az).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, bx, by, bz).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, cx, cy, cz).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, dx, dy, dz).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    public static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
