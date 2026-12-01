package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realcraft.RealCraft;
import com.realcraft.kinetic.KineticBlockEntity;
import com.realcraft.kinetic.KineticBlocks;
import com.realcraft.kinetic.SourceBlockEntity;
import com.realcraft.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Draws every turning part (shafts, gears with teeth, pulleys and belts, crank, water wheel, windmill sails). */
public class KineticRenderer<T extends KineticBlockEntity> implements BlockEntityRenderer<T> {
    public KineticRenderer(BlockEntityRendererProvider.Context c) {}

    static TextureAtlasSprite sprite(String ns, String path) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.fromNamespaceAndPath(ns, path));
    }

    static void box(VertexConsumer vc, PoseStack ps, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite sp, int light) {
        RenderUtil.box(vc, ps.last(), x0, y0, z0, x1, y1, z1, sp, 0xFFFFFF, 255, light, 7);
    }

    /** Rotate the pose so local +Y is the given axis, around the block centre. */
    static void alignAxis(PoseStack ps, Direction.Axis a) {
        ps.translate(0.5, 0.5, 0.5);
        if (a == Direction.Axis.X) ps.mulPose(Axis.ZP.rotationDegrees(90));
        else if (a == Direction.Axis.Z) ps.mulPose(Axis.XP.rotationDegrees(90));
    }

    @Override
    public void render(T be, float partial, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null) return;
        BlockState st = be.getBlockState();
        float t = be.getLevel().getGameTime() + partial;
        float ang = be.angle(t);
        VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        var log = sprite("minecraft", "block/stripped_oak_log");
        var planks = sprite("minecraft", "block/oak_planks");
        var iron = sprite("minecraft", "block/iron_block");
        var dark = sprite("minecraft", "block/dark_oak_planks");
        ps.pushPose();
        if (st.is(ModBlocks.SHAFT.get())) {
            alignAxis(ps, st.getValue(KineticBlocks.AXIS));
            ps.mulPose(Axis.YP.rotationDegrees(ang));
            box(vc, ps, -0.125f, -0.5f, -0.125f, 0.125f, 0.5f, 0.125f, log, light);
        } else if (st.getBlock() instanceof KineticBlocks.Gear) {
            var mat = st.is(ModBlocks.WOODEN_GEAR.get()) ? planks : st.is(ModBlocks.IRON_GEAR.get()) ? iron : sprite(RealCraft.MODID, "block/brass_block");
            alignAxis(ps, st.getValue(KineticBlocks.AXIS));
            ps.mulPose(Axis.YP.rotationDegrees(ang));
            box(vc, ps, -0.125f, -0.5f, -0.125f, 0.125f, 0.5f, 0.125f, log, light);
            box(vc, ps, -0.38f, -0.09f, -0.38f, 0.38f, 0.09f, 0.38f, mat, light);
            for (int i = 0; i < 8; i++) {
                ps.pushPose();
                ps.mulPose(Axis.YP.rotationDegrees(i * 45));
                box(vc, ps, -0.07f, -0.08f, 0.36f, 0.07f, 0.08f, 0.5f, mat, light);
                ps.popPose();
            }
        } else if (st.is(ModBlocks.PULLEY.get())) {
            alignAxis(ps, st.getValue(KineticBlocks.AXIS));
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(ang));
            box(vc, ps, -0.125f, -0.5f, -0.125f, 0.125f, 0.5f, 0.125f, log, light);
            box(vc, ps, -0.36f, -0.12f, -0.36f, 0.36f, 0.12f, 0.36f, dark, light);
            box(vc, ps, -0.4f, -0.16f, -0.4f, 0.4f, -0.12f, 0.4f, iron, light);
            box(vc, ps, -0.4f, 0.12f, -0.4f, 0.4f, 0.16f, 0.4f, iron, light);
            ps.popPose();
            ps.popPose();
            renderBelt(be, ps, buf, light, t);
            return;
        } else if (be instanceof SourceBlockEntity src) {
            switch (src.kind) {
                case CRANK -> {
                    Direction f = st.getValue(KineticBlocks.FACING);
                    ps.translate(0.5, 0.5, 0.5);
                    ps.mulPose(Axis.YP.rotationDegrees(180 - f.toYRot()));
                    ps.mulPose(Axis.ZP.rotationDegrees(ang));
                    box(vc, ps, -0.1f, -0.1f, 0.0f, 0.1f, 0.1f, 0.5f, log, light);
                    box(vc, ps, -0.06f, -0.06f, -0.05f, 0.36f, 0.06f, 0.07f, iron, light);
                    box(vc, ps, 0.28f, -0.06f, -0.35f, 0.4f, 0.06f, -0.05f, planks, light);
                }
                case WATER -> {
                    alignAxis(ps, st.getValue(KineticBlocks.AXIS));
                    ps.mulPose(Axis.YP.rotationDegrees(ang));
                    box(vc, ps, -0.15f, -0.5f, -0.15f, 0.15f, 0.5f, 0.15f, log, light);
                    for (int i = 0; i < 8; i++) {
                        ps.pushPose();
                        ps.mulPose(Axis.YP.rotationDegrees(i * 45));
                        box(vc, ps, -0.05f, -0.3f, 0.1f, 0.05f, 0.3f, 1.25f, planks, light);
                        box(vc, ps, -0.25f, -0.35f, 1.0f, 0.25f, 0.35f, 1.3f, dark, light);
                        ps.popPose();
                    }
                }
                case WIND -> {
                    Direction f = st.getValue(KineticBlocks.FACING);
                    var cloth = sprite("minecraft", "block/white_wool");
                    box(vc, ps, 0.1f, 0f, 0.1f, 0.9f, 0.9f, 0.9f, planks, light);
                    ps.translate(0.5, 0.5, 0.5);
                    ps.mulPose(Axis.YP.rotationDegrees(180 - f.toYRot()));
                    ps.translate(0, 0, -0.6);
                    ps.mulPose(Axis.ZP.rotationDegrees(ang));
                    box(vc, ps, -0.12f, -0.12f, -0.1f, 0.12f, 0.12f, 0.2f, log, light);
                    for (int i = 0; i < 4; i++) {
                        ps.pushPose();
                        ps.mulPose(Axis.ZP.rotationDegrees(i * 90));
                        box(vc, ps, -0.05f, 0.1f, -0.05f, 0.05f, 2.4f, 0.05f, log, light);
                        box(vc, ps, 0.05f, 0.5f, -0.02f, 0.55f, 2.3f, 0.02f, cloth, light);
                        ps.popPose();
                    }
                }
            }
        }
        ps.popPose();
    }

    private void renderBelt(T be, PoseStack ps, MultiBufferSource buf, int light, float t) {
        BlockPos other = be.beltLink();
        if (other == null || be.getBlockPos().compareTo(other) > 0) return;
        var leather = sprite("minecraft", "block/brown_wool");
        BlockPos d = other.subtract(be.getBlockPos());
        Direction.Axis a = be.getBlockState().getValue(KineticBlocks.AXIS);
        VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        // two straight runs offset perpendicular to both the axis and the belt direction
        float dx = d.getX(), dy = d.getY(), dz = d.getZ();
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (int side = -1; side <= 1; side += 2) {
            ps.pushPose();
            ps.translate(0.5, 0.5, 0.5);
            float ox = 0, oy = 0, oz = 0;
            if (a == Direction.Axis.X) { if (dy != 0) oz = side * 0.4f; else oy = side * 0.4f; }
            else if (a == Direction.Axis.Y) { if (dx != 0) oz = side * 0.4f; else ox = side * 0.4f; }
            else { if (dx != 0) oy = side * 0.4f; else ox = side * 0.4f; }
            ps.translate(ox, oy, oz);
            float w = 0.06f, h = 0.22f;
            float x0 = Math.min(0, dx) - (dx == 0 ? (a == Direction.Axis.X ? h : w) : 0), x1 = Math.max(0, dx) + (dx == 0 ? (a == Direction.Axis.X ? h : w) : 0);
            float y0 = Math.min(0, dy) - (dy == 0 ? (a == Direction.Axis.Y ? h : w) : 0), y1 = Math.max(0, dy) + (dy == 0 ? (a == Direction.Axis.Y ? h : w) : 0);
            float z0 = Math.min(0, dz) - (dz == 0 ? (a == Direction.Axis.Z ? h : w) : 0), z1 = Math.max(0, dz) + (dz == 0 ? (a == Direction.Axis.Z ? h : w) : 0);
            box(vc, ps, x0, y0, z0, x1, y1, z1, leather, light);
            // moving stitch marks show the belt running
            float move = (t * be.getSpeed() * 0.01f * side) % 1f;
            if (move < 0) move += 1f;
            var mark = sprite("minecraft", "block/black_wool");
            for (int k = 0; k < (int) len; k++) {
                float p = (k + move) / Math.max(1, len);
                ps.pushPose();
                ps.translate(dx * p, dy * p, dz * p);
                box(vc, ps, -0.07f, -0.07f, -0.07f, 0.07f, 0.07f, 0.07f, mark, light);
                ps.popPose();
            }
            ps.popPose();
        }
    }

    @Override public boolean shouldRenderOffScreen(T be) { return true; }

    @Override public AABB getRenderBoundingBox(T be) { return new AABB(be.getBlockPos()).inflate(3); }
}
