package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realcraft.RealCraft;
import com.realcraft.packaging.PackageBlockEntity;
import com.realcraft.packaging.PackageInfo;
import com.realcraft.packaging.PackageItem;
import com.realcraft.packaging.PackageType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Cuboid models of every package kind, drawn from code so they can follow the fill level, closing progress
 * (flaps, lids, knots, folds) and decorations (label, wax seal, gift paper with ribbon). The same drawing is used for
 * the block, the item (in hand, inventory, on the ground) and cargo on boats and minecarts.
 */
public final class PackageRenderer {
    private PackageRenderer() {}

    // ------------------------------------------------------------------------------------------ textured cubes

    static final int UP = 1, DOWN = 2, NORTH = 4, SOUTH = 8, WEST = 16, EAST = 32, ALL = 63, SIDES = 60;

    static TextureAtlasSprite sp(String path) {
        ResourceLocation id = path.contains(":") ? ResourceLocation.parse(path) : RealCraft.id("block/package/" + path);
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    /** Box in pixel coordinates with Blockbench-style UVs (each face shows the part of the texture it covers). */
    static void cube(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite s, int rgb, int light, int mask) {
        PoseStack.Pose p = ps.last();
        Matrix4f m = p.pose();
        float a = x0 / 16f, b = y0 / 16f, c = z0 / 16f, d = x1 / 16f, e = y1 / 16f, f = z1 / 16f;
        if ((mask & UP) != 0) q(vc, m, p, a, e, c, a, e, f, d, e, f, d, e, c, s, x0, z0, x1, z1, rgb, light, 0, 1, 0);
        if ((mask & DOWN) != 0) q(vc, m, p, a, b, f, a, b, c, d, b, c, d, b, f, s, x0, 16 - z1, x1, 16 - z0, rgb, light, 0, -1, 0);
        if ((mask & NORTH) != 0) q(vc, m, p, d, e, c, d, b, c, a, b, c, a, e, c, s, 16 - x1, 16 - y1, 16 - x0, 16 - y0, rgb, light, 0, 0, -1);
        if ((mask & SOUTH) != 0) q(vc, m, p, a, e, f, a, b, f, d, b, f, d, e, f, s, x0, 16 - y1, x1, 16 - y0, rgb, light, 0, 0, 1);
        if ((mask & WEST) != 0) q(vc, m, p, a, e, c, a, b, c, a, b, f, a, e, f, s, z0, 16 - y1, z1, 16 - y0, rgb, light, -1, 0, 0);
        if ((mask & EAST) != 0) q(vc, m, p, d, e, f, d, b, f, d, b, c, d, e, c, s, 16 - z1, 16 - y1, 16 - z0, 16 - y0, rgb, light, 1, 0, 0);
    }

    private static void q(VertexConsumer vc, Matrix4f m, PoseStack.Pose p, float ax, float ay, float az, float bx, float by, float bz,
                          float cx, float cy, float cz, float dx, float dy, float dz, TextureAtlasSprite s, float u0, float v0, float u1, float v1,
                          int rgb, int light, float nx, float ny, float nz) {
        u0 = Mth.clamp(u0, 0, 16); u1 = Mth.clamp(u1, 0, 16); v0 = Mth.clamp(v0, 0, 16); v1 = Mth.clamp(v1, 0, 16);
        if (u1 - u0 < 0.5f) { if (u1 < 15.5f) u1 = u0 + 0.5f; else u0 = u1 - 0.5f; }
        if (v1 - v0 < 0.5f) { if (v1 < 15.5f) v1 = v0 + 0.5f; else v0 = v1 - 0.5f; }
        float U0 = s.getU(u0 / 16f), U1 = s.getU(u1 / 16f), V0 = s.getV(v0 / 16f), V1 = s.getV(v1 / 16f);
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
        vc.addVertex(m, ax, ay, az).setColor(r, g, bl, 255).setUv(U0, V0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(m, bx, by, bz).setColor(r, g, bl, 255).setUv(U0, V1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(m, cx, cy, cz).setColor(r, g, bl, 255).setUv(U1, V1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(m, dx, dy, dz).setColor(r, g, bl, 255).setUv(U1, V0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }

    /** Rotates the following drawing around a pivot (pixels). */
    static void pivot(PoseStack ps, float px, float py, float pz, Axis axis, float deg) {
        ps.translate(px / 16f, py / 16f, pz / 16f);
        ps.mulPose(axis.rotationDegrees(deg));
        ps.translate(-px / 16f, -py / 16f, -pz / 16f);
    }

    // ------------------------------------------------------------------------------------------ state passed to drawing

    /** Everything needed to draw one package. lid = 0 (open) … 1 (closed); action/pop ages in ticks since the event. */
    public record View(PackageType type, List<ItemStack> items, float fill, float lid, boolean closed, PackageInfo info,
                       float actionAge, int actionKind, float popAge, float time) {}

    static final int ROPE = 0xC9AE78, STRAP = 0x7A4A28, WAX = 0xB0201C;

    public static void draw(View v, PoseStack ps, MultiBufferSource buf, int light, int overlay, Level level) {
        VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        boolean gift = v.info.gift() >= 0 && v.closed;
        // a little hop when the package is worked on (knot pulled, nail hammered, flap folded)
        float hop = v.actionAge < 8 ? Mth.sin(v.actionAge / 8f * Mth.PI) : 0;
        ps.pushPose();
        if (hop > 0) {
            ps.translate(0.5, 0, 0.5);
            ps.scale(1f + hop * 0.03f, 1f - hop * 0.04f, 1f + hop * 0.03f);
            ps.translate(-0.5, 0, -0.5);
        }
        if (gift) giftWrapped(v, ps, vc, light);
        else switch (v.type) {
            case PAPER_BAG -> paperBag(v, ps, vc, light);
            case CLOTH_SACK -> sack(v, ps, vc, light);
            case LEATHER_BAG -> leatherBag(v, ps, vc, light);
            case CARDBOARD_BOX -> cardboard(v, ps, vc, light);
            case WOODEN_CRATE -> crate(v, ps, vc, light);
            case PACKING_BARREL -> barrel(v, ps, vc, light);
            case WICKER_BASKET -> basket(v, ps, vc, light);
            case PLANK_BUNDLE -> plankBundle(v, ps, vc, light);
            case LOG_BUNDLE -> logBundle(v, ps, vc, light);
            case INGOT_BUNDLE -> ingotBundle(v, ps, vc, light);
            case CLOTH_ROLL -> clothRoll(v, ps, vc, light);
        }
        if (!v.closed && !v.items.isEmpty()) contents(v, ps, buf, light, overlay, level);
        if (v.popAge < 20) popping(v, ps, buf, light, overlay, level);
        if (v.closed) decorations(v, ps, buf, light);
        ps.popPose();
    }

    // ------------------------------------------------------------------------------------------ kinds

    private static void paperBag(View v, PoseStack ps, VertexConsumer vc, int light) {
        TextureAtlasSprite p = sp("paper");
        float bulge = v.fill * 0.6f;
        cube(ps, vc, 4 - bulge, 0, 5 - bulge, 12 + bulge, 8, 11 + bulge, p, 0xFFFFFF, light, ALL & ~UP);
        // upper part of the walls folds down as the bag is closed
        float wall = 3f * (1 - v.lid);
        if (wall > 0.1f) {
            cube(ps, vc, 4, 8, 5, 12, 8 + wall, 5.4f, p, 0xEFEFEF, light, SIDES | UP);
            cube(ps, vc, 4, 8, 10.6f, 12, 8 + wall, 11, p, 0xEFEFEF, light, SIDES | UP);
            cube(ps, vc, 4, 8, 5.4f, 4.4f, 8 + wall, 10.6f, p, 0xE6E6E6, light, SIDES | UP);
            cube(ps, vc, 11.6f, 8, 5.4f, 12, 8 + wall, 10.6f, p, 0xE6E6E6, light, SIDES | UP);
        }
        int folds = Math.round(v.lid * v.type.closeSteps);
        for (int i = 0; i < folds; i++) {
            float y = 8 + i * 0.9f;
            cube(ps, vc, 3.8f, y, 6.8f - i * 0.25f, 12.2f, y + 1f, 9.2f + i * 0.25f, p, i % 2 == 0 ? 0xF4F4F4 : 0xDCDCDC, light, ALL);
        }
        if (!v.closed) cube(ps, vc, 4.4f, 7.5f, 5.4f, 11.6f, 7.6f, 10.6f, sp("minecraft:block/brown_wool"), 0x8A6A40, light, UP);
    }

    private static void sack(View v, PoseStack ps, VertexConsumer vc, int light) {
        TextureAtlasSprite s = sp("sack");
        float f = Math.max(0.05f, v.fill);
        float half = 3.2f + 1.8f * f, h = 2.5f + 6.5f * f;
        // slumped body: wider at the bottom, rounded by two stacked boxes
        cube(ps, vc, 8 - half, 0, 8 - half, 8 + half, h * 0.65f, 8 + half, s, 0xFFFFFF, light, ALL);
        cube(ps, vc, 8 - half + 0.8f, h * 0.65f, 8 - half + 0.8f, 8 + half - 0.8f, h, 8 + half - 0.8f, s, 0xF2F2F2, light, ALL);
        // neck gathered up as it is tied
        float neckW = 2.6f - v.lid * 1.2f;
        float neckH = 1.5f + v.lid * 2.2f;
        cube(ps, vc, 8 - neckW, h, 8 - neckW, 8 + neckW, h + neckH, 8 + neckW, s, 0xE8E8E8, light, ALL);
        if (v.lid > 0.05f) {
            // tuft above the knot
            cube(ps, vc, 8 - neckW - 0.6f, h + neckH, 8 - neckW - 0.6f, 8 + neckW + 0.6f, h + neckH + 1.4f, 8 + neckW + 0.6f, s, 0xDDDDDD, light, ALL);
            int turns = Math.max(1, Math.round(v.lid * v.type.closeSteps));
            float spin = v.actionAge < 8 ? v.actionAge * 20 : 0;
            for (int i = 0; i < turns; i++) {
                ps.pushPose();
                pivot(ps, 8, 0, 8, Axis.YP, spin + i * 25);
                float y = h + 0.6f + i * 0.7f;
                cube(ps, vc, 8 - neckW - 0.35f, y, 8 - neckW - 0.35f, 8 + neckW + 0.35f, y + 0.55f, 8 + neckW + 0.35f, sp("rope"), ROPE, light, SIDES | UP);
                ps.popPose();
            }
            cube(ps, vc, 8 + neckW, h + 1.2f, 7.6f, 8 + neckW + 2.4f, h + 1.7f, 8.2f, sp("rope"), ROPE, light, ALL);
        }
    }

    private static void leatherBag(View v, PoseStack ps, VertexConsumer vc, int light) {
        TextureAtlasSprite l = sp("leather");
        float bulge = v.fill * 0.8f;
        cube(ps, vc, 3, 0, 5 - bulge, 13, 7, 11 + bulge * 0.4f, l, 0xFFFFFF, light, ALL);
        // handle
        cube(ps, vc, 6, 7, 7.6f, 6.8f, 10, 8.4f, l, 0xB0B0B0, light, ALL);
        cube(ps, vc, 9.2f, 7, 7.6f, 10, 10, 8.4f, l, 0xB0B0B0, light, ALL);
        cube(ps, vc, 6, 9.4f, 7.6f, 10, 10.2f, 8.4f, l, 0xB0B0B0, light, ALL);
        // flap hinged on the back top edge: hangs behind when open, covers the front when closed
        ps.pushPose();
        float ang = -150f * (1 - v.lid);
        pivot(ps, 8, 7, 11 + bulge * 0.4f, Axis.XP, ang);
        cube(ps, vc, 2.8f, 7, 5 - bulge - 0.3f, 13.2f, 7.6f, 11 + bulge * 0.4f, l, 0xD8D8D8, light, ALL);
        if (v.lid > 0.6f) {
            cube(ps, vc, 2.8f, 3.5f, 5 - bulge - 0.9f, 13.2f, 7.6f, 5 - bulge - 0.3f, l, 0xD8D8D8, light, ALL);
            cube(ps, vc, 7.2f, 3.6f, 5 - bulge - 1.3f, 8.8f, 5.2f, 5 - bulge - 0.9f, sp("minecraft:block/gold_block"), 0xFFFFFF, light, ALL);
        }
        ps.popPose();
    }

    private static void cardboard(View v, PoseStack ps, VertexConsumer vc, int light) {
        TextureAtlasSprite c = sp("cardboard"), top = sp("cardboard_top");
        cube(ps, vc, 1, 0, 1, 15, 12, 15, c, 0xFFFFFF, light, SIDES | DOWN);
        cube(ps, vc, 1.8f, 0.5f, 1.8f, 14.2f, 0.6f, 14.2f, c, 0x9A8060, light, UP);
        // four flaps: the short ones fold first, then the long ones
        float s1 = Mth.clamp(v.lid * 2f, 0, 1), s2 = Mth.clamp(v.lid * 2f - 1f, 0, 1);
        // open flaps stand up and lean outwards; closing folds them flat over the top
        flap(ps, vc, top, light, 1, 12, 1, 4.5f, 12.4f, 15, Axis.ZP, 1, 12, 8, 115 * (1 - s1));      // west
        flap(ps, vc, top, light, 11.5f, 12, 1, 15, 12.4f, 15, Axis.ZP, 15, 12, 8, -115 * (1 - s1));  // east
        flap(ps, vc, top, light, 1, 12.4f, 1, 15, 12.8f, 8, Axis.XP, 8, 12, 1, -115 * (1 - s2));     // north
        flap(ps, vc, top, light, 1, 12.4f, 8, 15, 12.8f, 15, Axis.XP, 8, 12, 15, 115 * (1 - s2));    // south
        if (v.closed) {
            // paper tape across the seam and down the sides
            TextureAtlasSprite t = sp("tape");
            cube(ps, vc, 6.5f, 12.8f, 0.9f, 9.5f, 12.95f, 15.1f, t, 0xFFFFFF, light, UP);
            cube(ps, vc, 6.5f, 9f, 0.85f, 9.5f, 12.95f, 0.95f, t, 0xFFFFFF, light, NORTH);
            cube(ps, vc, 6.5f, 9f, 15.05f, 9.5f, 12.95f, 15.15f, t, 0xFFFFFF, light, SOUTH);
        }
    }

    private static void flap(PoseStack ps, VertexConsumer vc, TextureAtlasSprite s, int light, float x0, float y0, float z0, float x1, float y1, float z1,
                             Axis axis, float px, float py, float pz, float deg) {
        ps.pushPose();
        pivot(ps, px, py, pz, axis, deg);
        cube(ps, vc, x0, y0, z0, x1, y1, z1, s, 0xFFFFFF, light, ALL);
        ps.popPose();
    }

    private static void crate(View v, PoseStack ps, VertexConsumer vc, int light) {
        TextureAtlasSprite c = sp("crate"), lidT = sp("crate_lid");
        cube(ps, vc, 0.5f, 0, 0.5f, 15.5f, 1, 15.5f, c, 0xC8C8C8, light, ALL);
        cube(ps, vc, 0.5f, 1, 0.5f, 15.5f, 15, 1.5f, c, 0xFFFFFF, light, ALL);
        cube(ps, vc, 0.5f, 1, 14.5f, 15.5f, 15, 15.5f, c, 0xFFFFFF, light, ALL);
        cube(ps, vc, 0.5f, 1, 1.5f, 1.5f, 15, 14.5f, c, 0xF0F0F0, light, ALL);
        cube(ps, vc, 14.5f, 1, 1.5f, 15.5f, 15, 14.5f, c, 0xF0F0F0, light, ALL);
        // corner posts
        TextureAtlasSprite post = sp("minecraft:block/stripped_spruce_log");
        for (float[] k : new float[][]{{0, 0}, {14, 0}, {0, 14}, {14, 14}}) cube(ps, vc, k[0], 0, k[1], k[0] + 2, 15, k[1] + 2, post, 0xFFFFFF, light, ALL);
        if (v.lid > 0.01f) {
            float drop = (1 - Math.min(1f, v.lid * 2f)) * 6f;   // the lid settles on as nailing starts
            float bounce = v.actionAge < 6 ? Mth.sin(v.actionAge / 6f * Mth.PI) * 0.4f : 0;
            cube(ps, vc, 0.2f, 15 + drop + bounce, 0.2f, 15.8f, 16 + drop + bounce, 15.8f, lidT, 0xFFFFFF, light, ALL);
            int nails = Math.round(v.lid * v.type.closeSteps);
            TextureAtlasSprite iron = sp("minecraft:block/iron_block");
            float[][] at = {{2, 2}, {13, 13}, {13, 2}, {2, 13}};
            for (int i = 0; i < nails && i < 4; i++) cube(ps, vc, at[i][0], 16 + drop, at[i][1], at[i][0] + 1, 16.3f + drop, at[i][1] + 1, iron, 0x606060, light, ALL);
        } else {
            // lid leaning against the side while the crate is open
            ps.pushPose();
            pivot(ps, 16, 0, 8, Axis.ZP, -12);
            cube(ps, vc, 16, 0, 0.5f, 17, 15, 15.5f, lidT, 0xE0E0E0, light, ALL);
            ps.popPose();
        }
    }

    private static void barrel(View v, PoseStack ps, VertexConsumer vc, int light) {
        TextureAtlasSprite side = sp("minecraft:block/barrel_side"), top = sp("minecraft:block/barrel_top"), open = sp("minecraft:block/barrel_top_open");
        // rounded body from three boxes
        cube(ps, vc, 3, 0, 2, 13, 14, 14, side, 0xFFFFFF, light, ALL & ~UP);
        cube(ps, vc, 2, 0.5f, 3, 14, 13.5f, 13, side, 0xF0F0F0, light, ALL & ~UP);
        cube(ps, vc, 2.5f, 3, 2.5f, 13.5f, 11, 13.5f, side, 0xFFFFFF, light, SIDES);
        TextureAtlasSprite hoop = sp("minecraft:block/iron_block");
        for (float y : new float[]{2, 11}) cube(ps, vc, 2.4f, y, 2.4f, 13.6f, y + 1, 13.6f, hoop, 0x505050, light, SIDES);
        cube(ps, vc, 3, 12.6f, 3, 13, 12.7f, 13, open, 0xFFFFFF, light, UP);
        if (v.lid > 0.01f) {
            float drop = (1 - Math.min(1f, v.lid * 1.5f)) * 5f;
            cube(ps, vc, 3.2f, 13.5f + drop, 3.2f, 12.8f, 14.5f + drop, 12.8f, top, 0xFFFFFF, light, ALL);
        }
    }

    private static void basket(View v, PoseStack ps, VertexConsumer vc, int light) {
        TextureAtlasSprite w = sp("wicker");
        cube(ps, vc, 2, 0, 2, 14, 1, 14, w, 0xD0D0D0, light, ALL);
        cube(ps, vc, 2, 1, 2, 14, 7, 3, w, 0xFFFFFF, light, ALL);
        cube(ps, vc, 2, 1, 13, 14, 7, 14, w, 0xFFFFFF, light, ALL);
        cube(ps, vc, 2, 1, 3, 3, 7, 13, w, 0xF0F0F0, light, ALL);
        cube(ps, vc, 13, 1, 3, 14, 7, 13, w, 0xF0F0F0, light, ALL);
        // handle arch
        cube(ps, vc, 2.5f, 7, 7.5f, 3.5f, 12, 8.5f, w, 0xC8C8C8, light, ALL);
        cube(ps, vc, 12.5f, 7, 7.5f, 13.5f, 12, 8.5f, w, 0xC8C8C8, light, ALL);
        cube(ps, vc, 2.5f, 12, 7.5f, 13.5f, 13, 8.5f, w, 0xC8C8C8, light, ALL);
        if (v.lid > 0.01f) {
            // a cloth draped over the top, tucked in as it is closed
            float sag = 1.5f * (1 - v.lid);
            TextureAtlasSprite cl = sp("cloth");
            cube(ps, vc, 1.6f, 7 + sag, 1.6f, 14.4f, 7.6f + sag, 14.4f, cl, 0xEDE4D0, light, ALL);
            cube(ps, vc, 1.4f, 5.2f, 1.4f, 14.6f, 7.6f + sag, 1.8f, cl, 0xE0D6C0, light, ALL);
            cube(ps, vc, 1.4f, 5.2f, 14.2f, 14.6f, 7.6f + sag, 14.6f, cl, 0xE0D6C0, light, ALL);
        }
    }

    /** Texture of the first item inside: the block it places, or a fallback. */
    static TextureAtlasSprite itemSprite(List<ItemStack> items, String fallback) {
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            if (s.getItem() instanceof BlockItem bi)
                return Minecraft.getInstance().getBlockRenderer().getBlockModel(bi.getBlock().defaultBlockState()).getParticleIcon(net.neoforged.neoforge.client.model.data.ModelData.EMPTY);
            String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
            if (path.endsWith("_ingot")) {
                String m = path.substring(0, path.length() - 6);
                return switch (m) {
                    case "iron", "gold", "copper", "netherite" -> sp("minecraft:block/" + m + "_block");
                    case "bronze", "brass", "steel", "hardened_steel", "reinforced_copper" -> sp("realcraft:block/" + m + "_block");
                    default -> sp("minecraft:block/iron_block");
                };
            }
            if (path.equals("stick")) return sp("minecraft:block/stripped_oak_log");
        }
        return sp(fallback);
    }

    static int totalCount(List<ItemStack> items) { int n = 0; for (ItemStack s : items) n += s.getCount(); return n; }

    private static void bands(View v, PoseStack ps, VertexConsumer vc, int light, float y0, float y1, float z0, float z1, float[] xs, String tex, int color) {
        if (v.lid <= 0.01f) {
            // loose straps lying under the load
            for (float x : xs) cube(ps, vc, x, 0, z0 - 1.5f, x + 1.2f, 0.4f, z1 + 1.5f, sp(tex), color, light, ALL);
            return;
        }
        float tight = v.lid;
        for (float x : xs) {
            float g = 0.4f + (1 - tight) * 0.8f;
            cube(ps, vc, x, y0 - 0.2f, z0 - g, x + 1.2f, y1 + g, z0 - g + 0.4f, sp(tex), color, light, ALL);
            cube(ps, vc, x, y0 - 0.2f, z1 + g - 0.4f, x + 1.2f, y1 + g, z1 + g, sp(tex), color, light, ALL);
            cube(ps, vc, x, y1 + g - 0.4f, z0 - g, x + 1.2f, y1 + g, z1 + g, sp(tex), color, light, ALL);
        }
        if (v.closed) cube(ps, vc, xs[0] - 0.4f, y1 + 0.3f, (z0 + z1) / 2 - 0.8f, xs[0] + 1.6f, y1 + 1.2f, (z0 + z1) / 2 + 0.8f, sp(tex), color, light, ALL);
    }

    private static void plankBundle(View v, PoseStack ps, VertexConsumer vc, int light) {
        TextureAtlasSprite base = sp("minecraft:block/spruce_planks");
        cube(ps, vc, 0, 0, 1.5f, 16, 1, 3.5f, base, 0xB0B0B0, light, ALL);
        cube(ps, vc, 0, 0, 12.5f, 16, 1, 14.5f, base, 0xB0B0B0, light, ALL);
        int boards = Math.min(16, (int) Math.ceil(totalCount(v.items) / 16f));
        TextureAtlasSprite t = itemSprite(v.items, "minecraft:block/oak_planks");
        for (int i = 0; i < boards; i++) {
            int layer = i / 2, col = i % 2;
            float z = 1.5f + col * 6.5f, y = 1 + layer * 1f;
            cube(ps, vc, 0.2f, y, z, 15.8f, y + 1, z + 6.3f, t, layer % 2 == 0 ? 0xFFFFFF : 0xE8E8E8, light, ALL);
        }
        float top = 1 + Math.max(1, (boards + 1) / 2);
        bands(v, ps, vc, light, 1, top, 1.5f, 14.3f, new float[]{3, 11.8f}, "rope", ROPE);
    }

    private static void logBundle(View v, PoseStack ps, VertexConsumer vc, int light) {
        int logs = Math.min(10, (int) Math.ceil(totalCount(v.items) / 25.6f));
        TextureAtlasSprite t = itemSprite(v.items, "minecraft:block/oak_log");
        TextureAtlasSprite end = t;
        for (ItemStack s : v.items) if (s.getItem() instanceof BlockItem bi) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(bi.getBlock());
            end = sp(id.getNamespace() + ":block/" + id.getPath() + "_top");
            break;
        }
        int[] rows = {4, 3, 2, 1};
        int n = 0;
        float top = 0;
        for (int r = 0; r < rows.length && n < logs; r++) {
            for (int c = 0; c < rows[r] && n < logs; c++, n++) {
                float z = 1.5f + r * 1.7f + c * 3.4f, y = r * 3f;
                cube(ps, vc, 0.5f, y, z, 15.5f, y + 3.2f, z + 3.2f, t, 0xFFFFFF, light, UP | DOWN | NORTH | SOUTH);
                cube(ps, vc, 0.5f, y, z, 15.5f, y + 3.2f, z + 3.2f, end, 0xFFFFFF, light, WEST | EAST);
                top = Math.max(top, y + 3.2f);
            }
        }
        bands(v, ps, vc, light, 0, Math.max(3f, top), 1.2f, 14.8f, new float[]{3, 11.8f}, "rope", ROPE);
    }

    private static void ingotBundle(View v, PoseStack ps, VertexConsumer vc, int light) {
        int bars = Math.min(18, (int) Math.ceil(totalCount(v.items) / 10.7f));
        TextureAtlasSprite t = itemSprite(v.items, "minecraft:block/iron_block");
        cube(ps, vc, 2, 0, 3, 14, 0.8f, 13, sp("minecraft:block/spruce_planks"), 0xA0A0A0, light, ALL);
        int[] perRow = {6, 5, 4, 3};
        int n = 0;
        float top = 1;
        for (int r = 0; r < perRow.length && n < bars; r++) {
            for (int c = 0; c < perRow[r] && n < bars; c++, n++) {
                boolean along = r % 2 == 0;
                float y = 0.8f + r * 1.5f;
                if (along) {
                    float z = 3.4f + c * 1.6f + r * 0.8f;
                    cube(ps, vc, 3, y, z, 13, y + 1.5f, z + 1.4f, t, 0xFFFFFF, light, ALL);
                } else {
                    float x = 3.6f + c * 2.0f + (r - 1) * 1.0f;
                    cube(ps, vc, x, y, 3.5f, x + 1.8f, y + 1.5f, 12.5f, t, 0xE8E8E8, light, ALL);
                }
                top = Math.max(top, y + 1.5f);
            }
        }
        bands(v, ps, vc, light, 0.8f, top, 3, 13, new float[]{4.5f, 10.3f}, "strap", STRAP);
    }

    private static void clothRoll(View v, PoseStack ps, VertexConsumer vc, int light) {
        int color = 0xE8E0D0;
        for (ItemStack s : v.items) {
            if (s.isEmpty()) continue;
            String p = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
            for (DyeColor d : DyeColor.values()) if (p.startsWith(d.getName() + "_")) { color = d.getTextureDiffuseColor() & 0xFFFFFF; break; }
            if (p.contains("leather")) color = 0x9A5A30;
            if (p.equals("paper")) color = 0xF4F0E0;
            break;
        }
        float r = 1.3f + 3.2f * Mth.sqrt(Math.max(0.02f, v.fill));
        TextureAtlasSprite cl = sp("cloth");
        float cy = r + 0.2f, cz = 8;
        // octagonal cylinder from two boxes, with a wooden core showing at the ends
        cube(ps, vc, 1.5f, cy - r, cz - r * 0.42f, 14.5f, cy + r, cz + r * 0.42f, cl, color, light, ALL);
        cube(ps, vc, 1.5f, cy - r * 0.42f, cz - r, 14.5f, cy + r * 0.42f, cz + r, cl, color, light, ALL);
        cube(ps, vc, 1.3f, cy - r * 0.7f, cz - r * 0.7f, 14.7f, cy + r * 0.7f, cz + r * 0.7f, cl, Mth.color(0.9f, 0.9f, 0.9f) & color, light, WEST | EAST);
        cube(ps, vc, 0.5f, cy - 0.7f, cz - 0.7f, 15.5f, cy + 0.7f, cz + 0.7f, sp("minecraft:block/stripped_oak_log"), 0xFFFFFF, light, ALL);
        if (v.lid > 0.01f) {
            for (float x : new float[]{4, 11}) {
                float g = 0.15f + (1 - v.lid) * 0.8f;
                cube(ps, vc, x, cy - r - g, cz - r - g, x + 0.7f, cy + r + g, cz + r + g, sp("rope"), ROPE, light, SIDES | UP | DOWN);
            }
        }
    }

    private static void giftWrapped(View v, PoseStack ps, VertexConsumer vc, int light) {
        var b = v.type.shape.bounds();
        float x0 = (float) b.minX * 16, y0 = (float) b.minY * 16, z0 = (float) b.minZ * 16, x1 = (float) b.maxX * 16, y1 = (float) b.maxY * 16, z1 = (float) b.maxZ * 16;
        int col = DyeColor.byId(v.info.gift()).getTextureDiffuseColor() & 0xFFFFFF;
        int ribbon = v.info.gift() == DyeColor.YELLOW.getId() || v.info.gift() == DyeColor.WHITE.getId() ? 0xD03030 : 0xF0D060;
        TextureAtlasSprite g = sp("gift"), rb = sp("minecraft:block/white_wool");
        cube(ps, vc, x0, y0, z0, x1, y1, z1, g, col, light, ALL);
        float cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        cube(ps, vc, cx - 0.8f, y0 - 0.05f, z0 - 0.06f, cx + 0.8f, y1 + 0.06f, z1 + 0.06f, rb, ribbon, light, ALL);
        cube(ps, vc, x0 - 0.06f, y0 - 0.05f, cz - 0.8f, x1 + 0.06f, y1 + 0.06f, cz + 0.8f, rb, ribbon, light, ALL);
        // bow
        ps.pushPose();
        pivot(ps, cx, y1, cz, Axis.YP, 45);
        cube(ps, vc, cx - 2.6f, y1, cz - 0.6f, cx - 0.4f, y1 + 1.6f, cz + 0.6f, rb, ribbon, light, ALL);
        cube(ps, vc, cx + 0.4f, y1, cz - 0.6f, cx + 2.6f, y1 + 1.6f, cz + 0.6f, rb, ribbon, light, ALL);
        cube(ps, vc, cx - 0.6f, y1, cz - 0.6f, cx + 0.6f, y1 + 1.1f, cz + 0.6f, rb, ribbon, light, ALL);
        ps.popPose();
    }

    // ------------------------------------------------------------------------------------------ contents, unpacking, decorations

    /** Top of the visible contents inside an open package (pixels), or -1 if this kind hides them. */
    private static float contentFloor(PackageType t) {
        return switch (t) {
            case CARDBOARD_BOX -> 1; case WOODEN_CRATE -> 1.5f; case WICKER_BASKET -> 1.2f; case PACKING_BARREL -> 6; case PAPER_BAG -> 4;
            case CLOTH_SACK, LEATHER_BAG -> -1;
            default -> -1;
        };
    }

    private static void contents(View v, PoseStack ps, MultiBufferSource buf, int light, int overlay, Level level) {
        float floor = contentFloor(v.type);
        if (floor < 0) return;
        // the pile rises as the package fills up
        if (v.type == PackageType.WOODEN_CRATE) floor += v.fill * 10f;
        else if (v.type == PackageType.CARDBOARD_BOX) floor += v.fill * 7f;
        else if (v.type == PackageType.WICKER_BASKET) floor += v.fill * 4f;
        var ir = Minecraft.getInstance().getItemRenderer();
        int shown = 0;
        float span = v.type == PackageType.PAPER_BAG ? 0.18f : v.type == PackageType.PACKING_BARREL ? 0.2f : 0.28f;
        for (int i = 0; i < v.items.size() && shown < 9; i++) {
            ItemStack s = v.items.get(i);
            if (s.isEmpty()) continue;
            ps.pushPose();
            float gx = ((shown % 3) - 1) * span, gz = ((shown / 3) - 1) * span;
            float layers = Math.min(4, s.getCount() / 16f + 1);
            ps.translate(0.5 + gx, floor / 16f + 0.02 * layers + (v.type == PackageType.PAPER_BAG ? v.fill * 0.25f : 0), 0.5 + gz);
            ps.mulPose(Axis.XP.rotationDegrees(90));
            ps.mulPose(Axis.ZP.rotationDegrees(shown * 37));
            float sc = v.type == PackageType.PAPER_BAG ? 0.26f : 0.32f;
            ps.scale(sc, sc, sc);
            ir.renderStatic(s, ItemDisplayContext.FIXED, light, overlay, ps, buf, level, shown);
            ps.popPose();
            shown++;
        }
    }

    /** Freshly opened: the contents rise out for a moment. */
    private static void popping(View v, PoseStack ps, MultiBufferSource buf, int light, int overlay, Level level) {
        var ir = Minecraft.getInstance().getItemRenderer();
        float t = v.popAge / 20f;
        int shown = 0;
        for (ItemStack s : v.items) {
            if (s.isEmpty() || shown >= 4) continue;
            ps.pushPose();
            float a = shown * 1.57f + t * 2f;
            float up = Mth.sin(t * Mth.PI) * 0.6f;
            ps.translate(0.5 + Mth.cos(a) * 0.2f * t, 0.6 + up, 0.5 + Mth.sin(a) * 0.2f * t);
            ps.mulPose(Axis.YP.rotationDegrees(v.time * 12 + shown * 90));
            ps.scale(0.4f, 0.4f, 0.4f);
            ir.renderStatic(s, ItemDisplayContext.FIXED, light, overlay, ps, buf, level, 100 + shown);
            ps.popPose();
            shown++;
        }
    }

    /** Label with text on the front, wax seal on the seam. */
    private static void decorations(View v, PoseStack ps, MultiBufferSource buf, int light) {
        var b = v.type.shape.bounds();
        float x0 = (float) b.minX * 16, x1 = (float) b.maxX * 16, z0 = (float) b.minZ * 16, y1 = (float) b.maxY * 16;
        VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        PackageInfo i = v.info;
        String text = i.label();
        if (text.isEmpty() && i.gift() < 0 && !v.items.isEmpty() && labelled(v.type)) text = PackageBlockEntity.summary(v.items).get(0).getHoverName().getString();
        boolean hasLabel = !i.label().isEmpty() || !i.recipient().isEmpty();
        float lw = Math.min(10f, x1 - x0 - 2), lh = hasLabel && !i.recipient().isEmpty() ? 4.2f : 3f;
        float cx = (x0 + x1) / 2, ly = Math.min(y1 - 2f, Math.max(lh + 1, y1 * 0.55f));
        if (hasLabel || (!text.isEmpty() && i.gift() < 0 && labelled(v.type))) {
            cube(ps, vc, cx - lw / 2, ly - lh, z0 - 0.12f, cx + lw / 2, ly, z0 - 0.02f, sp("label"), hasLabel ? 0xFFFFFF : 0xEDE3C8, light, NORTH);
            Font font = Minecraft.getInstance().font;
            ps.pushPose();
            ps.translate(cx / 16f, ly / 16f, z0 / 16f - 0.0085f);
            ps.mulPose(Axis.YP.rotationDegrees(180));
            ps.mulPose(Axis.ZP.rotationDegrees(180));
            float sc = 1f / 16f / 9.5f;
            ps.scale(sc, sc, sc);
            drawFitted(font, ps, buf, text, lw * 9.5f, 3, 0x2A1E10, light);
            if (!i.recipient().isEmpty()) drawFitted(font, ps, buf, "→ " + i.recipient(), lw * 9.5f, 13.5f, 0x7A2010, light);
            ps.popPose();
        }
        if (!i.seal().isEmpty()) {
            vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
            TextureAtlasSprite w = sp("wax");
            float sy = v.type == PackageType.CARDBOARD_BOX ? 12.4f : y1 - 1.6f;
            if (!i.sealBroken()) cube(ps, vc, cx - 1.1f, sy - 1.1f, z0 - 0.4f, cx + 1.1f, sy + 1.1f, z0 - 0.02f, w, 0xFFFFFF, light, ALL);
            else {
                cube(ps, vc, cx - 1.4f, sy - 1.1f, z0 - 0.4f, cx - 0.2f, sy + 0.4f, z0 - 0.02f, w, 0xC0C0C0, light, ALL);
                cube(ps, vc, cx + 0.3f, sy - 0.6f, z0 - 0.4f, cx + 1.4f, sy + 1.0f, z0 - 0.02f, w, 0xC0C0C0, light, ALL);
            }
        }
    }

    private static boolean labelled(PackageType t) {
        return t == PackageType.CARDBOARD_BOX || t == PackageType.WOODEN_CRATE || t == PackageType.PACKING_BARREL || t == PackageType.PAPER_BAG
                || t == PackageType.CLOTH_SACK;
    }

    private static void drawFitted(Font font, PoseStack ps, MultiBufferSource buf, String text, float maxW, float y, int color, int light) {
        String s = text;
        while (font.width(s) > maxW && s.length() > 2) s = s.substring(0, s.length() - 1);
        if (!s.equals(text) && s.length() > 1) s = s.substring(0, s.length() - 1) + "…";
        font.drawInBatch(s, -font.width(s) / 2f, y, color, false, ps.last().pose(), buf, Font.DisplayMode.NORMAL, 0, light);
    }

    // ------------------------------------------------------------------------------------------ block entity renderer

    public static class Block implements BlockEntityRenderer<PackageBlockEntity> {
        public Block(BlockEntityRendererProvider.Context c) {}

        @Override
        public void render(PackageBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            long now = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
            View v = new View(be.type, be.contents(), Mth.lerp(pt, be.fillShownO, be.fillShown), Mth.lerp(pt, be.lidO, be.lid), be.isClosed(), be.info(),
                    now - be.actionTime + pt, be.actionKind, now - be.popTime + pt, now + pt);
            ps.pushPose();
            ExpansionRenderers.facing(ps, f);
            draw(v, ps, buf, light, overlay, be.getLevel());
            ps.popPose();
        }
    }

    // ------------------------------------------------------------------------------------------ item renderer

    public static class Item extends BlockEntityWithoutLevelRenderer {
        public Item(BlockEntityRenderDispatcher d, EntityModelSet m) { super(d, m); }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            if (!(stack.getItem() instanceof PackageItem pi)) return;
            // heavy loads in third person are drawn in front of the chest by CarryLayer, held with both arms
            if ((ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
                    && com.realcraft.packaging.PackageRules.isHeavyLoad(stack) && com.realcraft.RCConfig.HEAVY_CARRY.get()) return;
            PackageInfo info = PackageItem.info(stack);
            List<ItemStack> items = PackageItem.contents(stack);
            float fill = 0;
            for (ItemStack s : items) fill += s.getCount() / (float) s.getMaxStackSize();
            fill = Math.min(1f, fill / pi.type.slots);
            View v = new View(pi.type, items, fill, info.closed() ? 1f : 0f, info.closed(), info, 100, 0, 100, 0);
            draw(v, ps, buf, light, overlay, Minecraft.getInstance().level);
        }
    }

    /** Draws a package item somewhere in the world (cargo on vehicles). */
    public static void drawItem(ItemStack stack, PoseStack ps, MultiBufferSource buf, int light) {
        if (!(stack.getItem() instanceof PackageItem pi)) return;
        PackageInfo info = PackageItem.info(stack);
        List<ItemStack> items = PackageItem.contents(stack);
        float fill = 0;
        for (ItemStack s : items) fill += s.getCount() / (float) s.getMaxStackSize();
        View v = new View(pi.type, items, Math.min(1f, fill / pi.type.slots), info.closed() ? 1f : 0f, info.closed(), info, 100, 0, 100, 0);
        draw(v, ps, buf, light, OverlayTexture.NO_OVERLAY, Minecraft.getInstance().level);
    }

    @SuppressWarnings("unused") private static Component unused() { return null; }
}
