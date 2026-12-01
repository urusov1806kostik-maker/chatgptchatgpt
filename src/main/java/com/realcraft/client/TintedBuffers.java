package com.realcraft.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;

/** Buffer wrapper that blends every vertex colour toward a glow colour (hot metal) and can force full-bright light. */
public final class TintedBuffers {
    private TintedBuffers() {}

    public static MultiBufferSource tint(MultiBufferSource src, int rgb, float strength, boolean fullBright) {
        if (!com.realcraft.RCConfig.HEAT_GLOW.get()) return src;
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        return rt -> new Tinted(src.getBuffer(rt), r, g, b, strength, fullBright);
    }

    record Tinted(VertexConsumer d, float r, float g, float b, float s, boolean bright) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { d.addVertex(x, y, z); return this; }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            // keep some texture detail: multiply, then lerp toward the glow colour
            float lum = (red * 0.3f + green * 0.59f + blue * 0.11f) / 255f;
            float k = 0.55f + 0.45f * lum;
            int nr = (int) (red * (1 - s) + 255 * r * k * s);
            int ng = (int) (green * (1 - s) + 255 * g * k * s);
            int nb = (int) (blue * (1 - s) + 255 * b * k * s);
            d.setColor(Math.min(255, nr), Math.min(255, ng), Math.min(255, nb), alpha);
            return this;
        }

        @Override public VertexConsumer setUv(float u, float v) { d.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { d.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { if (bright) d.setUv2(240, 240); else d.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { d.setNormal(x, y, z); return this; }
    }
}
