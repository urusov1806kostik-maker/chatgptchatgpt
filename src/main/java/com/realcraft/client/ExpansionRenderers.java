package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realcraft.construction.ConstructionBlockEntity;
import com.realcraft.construction.ConstructionKind;
import com.realcraft.data.LiquidStack;
import com.realcraft.kinetic.ConveyorBlockEntity;
import com.realcraft.kinetic.KineticBlocks;
import com.realcraft.kinetic.MachineBlockEntity;
import com.realcraft.kinetic.MachineType;
import com.realcraft.liquid.CrucibleBlockEntity;
import com.realcraft.liquid.JugBlockEntity;
import com.realcraft.sharpen.SharpeningWheel;
import com.realcraft.storage.StorageBlockEntity;
import com.realcraft.storage.StorageType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Renderers of the expansion's blocks: machines, conveyors, crucible, jug, sharpening wheel, storage, construction sites. */
public final class ExpansionRenderers {
    private ExpansionRenderers() {}

    static TextureAtlasSprite sp(String path) { return KineticRenderer.sprite("minecraft", path); }

    static void facing(PoseStack ps, Direction f) {
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180 - f.toYRot()));
        ps.translate(-0.5, 0, -0.5);
    }

    // ===================================================================== machines
    public static class Machine implements BlockEntityRenderer<MachineBlockEntity> {
        private final ItemRenderer items;
        public Machine(BlockEntityRendererProvider.Context c) { items = c.getItemRenderer(); }

        @Override
        public void render(MachineBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            if (be.getLevel() == null) return;
            float t = be.getLevel().getGameTime() + pt;
            float spin = t * be.getSpeed() * 1.5f;
            float strike = t - be.strikeTime;
            float down = strike < 4 ? strike / 4f : strike < 12 ? 1f - (strike - 4) / 8f : 0f;
            VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
            var iron = sp("block/iron_block");
            var dark = sp("block/anvil");
            ps.pushPose();
            facing(ps, be.getBlockState().getValue(KineticBlocks.FACING));
            switch (be.type) {
                case MECHANICAL_SAW -> {
                    ps.pushPose();
                    ps.translate(0.5, 0.9, 0.5);
                    ps.mulPose(Axis.XP.rotationDegrees(spin * 4));
                    RenderUtil.box(vc, ps.last(), -0.02f, -0.3f, -0.3f, 0.02f, 0.3f, 0.3f, KineticRenderer.sprite(com.realcraft.RealCraft.MODID, "block/saw_blade"), 0xFFFFFF, 255, light, 7);
                    ps.popPose();
                }
                case CRUSHER -> {
                    for (int s = -1; s <= 1; s += 2) {
                        ps.pushPose();
                        ps.translate(0.5 + s * 0.17, 0.82, 0.5);
                        ps.mulPose(Axis.ZP.rotationDegrees(spin * 3 * s));
                        KineticRenderer.box(vc, ps, -0.15f, -0.15f, -0.38f, 0.15f, 0.15f, 0.38f, sp("block/cobblestone"), light);
                        ps.popPose();
                    }
                }
                case PRESS -> {
                    float y = 0.95f - (float) Math.abs(Math.sin(t * 0.05f * Math.abs(be.getSpeed()) / 16f)) * 0.18f;
                    KineticRenderer.box(vc, ps, 0.15f, y, 0.15f, 0.85f, y + 0.08f, 0.85f, iron, light);
                    KineticRenderer.box(vc, ps, 0.44f, y + 0.08f, 0.44f, 0.56f, 1.0f, 0.56f, dark, light);
                }
                case AUTO_HAMMER, DRILL_PRESS, MIXER -> {
                    ps.translate(0.5, 0.25 - down * 0.45, 0.5);
                    if (be.type == MachineType.DRILL_PRESS || be.type == MachineType.MIXER) ps.mulPose(Axis.YP.rotationDegrees(spin * 4));
                    if (be.type == MachineType.AUTO_HAMMER) {
                        KineticRenderer.box(vc, ps, -0.05f, 0f, -0.05f, 0.05f, 0.5f, 0.05f, sp("block/stripped_oak_log"), light);
                        KineticRenderer.box(vc, ps, -0.2f, -0.12f, -0.1f, 0.2f, 0.05f, 0.1f, dark, light);
                    } else if (be.type == MachineType.DRILL_PRESS) {
                        KineticRenderer.box(vc, ps, -0.04f, -0.3f, -0.04f, 0.04f, 0.5f, 0.04f, iron, light);
                    } else {
                        KineticRenderer.box(vc, ps, -0.03f, -0.25f, -0.03f, 0.03f, 0.5f, 0.03f, iron, light);
                        for (int i = 0; i < 4; i++) {
                            ps.pushPose();
                            ps.mulPose(Axis.YP.rotationDegrees(i * 90));
                            KineticRenderer.box(vc, ps, -0.02f, -0.28f, 0f, 0.02f, -0.12f, 0.16f, iron, light);
                            ps.popPose();
                        }
                    }
                }
            }
            ps.popPose();
            ItemStack show = !be.getInput().isEmpty() ? be.getInput() : be.getOutput();
            if (!show.isEmpty() && !be.type.head) {
                ps.pushPose();
                ps.translate(0.5, 0.92, 0.5);
                ps.mulPose(Axis.XP.rotationDegrees(90));
                ps.scale(0.35f, 0.35f, 0.35f);
                items.renderStatic(show, ItemDisplayContext.FIXED, LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above()), ov, ps, buf, be.getLevel(), 0);
                ps.popPose();
            }
        }
    }

    // ===================================================================== conveyor
    public static class Conveyor implements BlockEntityRenderer<ConveyorBlockEntity> {
        private final ItemRenderer items;
        public Conveyor(BlockEntityRendererProvider.Context c) { items = c.getItemRenderer(); }

        @Override
        public void render(ConveyorBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            if (be.getLevel() == null) return;
            Direction f = be.getBlockState().getValue(KineticBlocks.FACING);
            float t = be.getLevel().getGameTime() + pt;
            float move = (t * Math.abs(be.getSpeed()) / 16f * 0.05f) % 0.25f;
            VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
            ps.pushPose();
            facing(ps, f);
            var mark = sp("block/gray_wool");
            for (int i = 0; i < 4; i++) {
                float z = 1f - (i * 0.25f + move);
                KineticRenderer.box(vc, ps, 0.12f, 0.31f, z - 0.04f, 0.88f, 0.325f, z, mark, light);
            }
            ps.popPose();
            if (!be.getItem().isEmpty()) {
                ps.pushPose();
                float p = be.getPos();
                ps.translate(0.5 + f.getStepX() * (p - 0.5), 0.42, 0.5 + f.getStepZ() * (p - 0.5));
                ps.scale(0.4f, 0.4f, 0.4f);
                items.renderStatic(be.getItem(), ItemDisplayContext.GROUND, light, ov, ps, buf, be.getLevel(), 0);
                ps.popPose();
            }
        }
    }

    // ===================================================================== crucible & jug
    public static class Crucible implements BlockEntityRenderer<CrucibleBlockEntity> {
        private final ItemRenderer items;
        public Crucible(BlockEntityRendererProvider.Context c) { items = c.getItemRenderer(); }

        @Override
        public void render(CrucibleBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            LiquidStack m = be.getMetal();
            float fill = m.amount() / (float) CrucibleBlockEntity.CAPACITY;
            float y = 2 / 16f + fill * 8 / 16f;
            if (!m.isEmpty())
                RenderUtil.box(buf.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet()), ps.last(), 4 / 16f, 2 / 16f, 4 / 16f, 12 / 16f, y, 12 / 16f, RenderUtil.molten(), m.color(), 245, 0xF000F0, 1);
            float t = be.getLevel() == null ? 0 : be.getLevel().getGameTime() + pt;
            for (int i = 0; i < 2; i++) {
                ItemStack s = be.getSlot(i);
                if (s.isEmpty()) continue;
                ps.pushPose();
                ps.translate(0.5 + (i == 0 ? -0.1 : 0.1), y + 0.03 - Math.min(1f, be.getTimer(i) / 60f) * 0.05f, 0.5);
                ps.mulPose(Axis.YP.rotationDegrees(t + i * 90));
                ps.mulPose(Axis.XP.rotationDegrees(90));
                ps.scale(0.25f, 0.25f, 0.25f);
                boolean hot = be.getTemperature() > 600;
                items.renderStatic(s, ItemDisplayContext.FIXED, hot ? 0xF000F0 : light, ov, ps, hot ? TintedBuffers.tint(buf, 0xFF8030, 0.5f, true) : buf, be.getLevel(), i);
                ps.popPose();
            }
        }
    }

    public static class Jug implements BlockEntityRenderer<JugBlockEntity> {
        public Jug(BlockEntityRendererProvider.Context c) {}

        @Override
        public void render(JugBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            LiquidStack l = be.getLiquid();
            float target = l.amount() / (float) JugBlockEntity.CAPACITY;
            be.shownLevel += (target - be.shownLevel) * 0.08f;
            if (be.shownLevel < 0.01f || l.isEmpty()) return;
            float y = 1 / 16f + be.shownLevel * 9 / 16f;
            RenderUtil.box(buf.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet()), ps.last(), 5.2f / 16, 1 / 16f, 5.2f / 16, 10.8f / 16, y, 10.8f / 16,
                    sp("block/water_still"), l.color(), 220, l.glows() ? 0xF000F0 : light, 1);
        }
    }

    // ===================================================================== sharpening wheel
    public static class Wheel implements BlockEntityRenderer<SharpeningWheel.BE> {
        public Wheel(BlockEntityRendererProvider.Context c) {}

        @Override
        public void render(SharpeningWheel.BE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            float spin = Mth.lerp(pt, be.spinO, be.spin);
            VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
            ps.pushPose();
            facing(ps, be.getBlockState().getValue(HorizontalDirectionalBlock.FACING));
            ps.translate(0.5, 0.62, 0.5);
            ps.mulPose(Axis.XP.rotationDegrees(spin));
            var stone = sp("block/smooth_stone");
            for (int i = 0; i < 4; i++) {
                ps.pushPose();
                ps.mulPose(Axis.XP.rotationDegrees(i * 22.5f));
                KineticRenderer.box(vc, ps, -0.09f, -0.34f, -0.14f, 0.09f, 0.34f, 0.14f, stone, light);
                ps.popPose();
            }
            KineticRenderer.box(vc, ps, -0.45f, -0.04f, -0.04f, 0.45f, 0.04f, 0.04f, sp("block/iron_block"), light);
            ps.popPose();
        }
    }

    // ===================================================================== storage
    public static class Storage implements BlockEntityRenderer<StorageBlockEntity> {
        private final ItemRenderer items;
        public Storage(BlockEntityRendererProvider.Context c) { items = c.getItemRenderer(); }

        @Override
        public void render(StorageBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            int n = be.size();
            int lt = be.getLevel() == null ? light : LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(f));
            for (int i = 0; i < n; i++) {
                ItemStack s = be.get(i);
                if (s.isEmpty()) continue;
                ps.pushPose();
                facing(ps, f);
                ps.translate(0.5, 0, 0.5);
                StorageType ty = be.type;
                float across = (i % Math.max(1, cols(ty, n)) + 0.5f) / cols(ty, n) - 0.5f;
                int row = i / Math.max(1, cols(ty, n));
                switch (ty) {
                    case TOOL_RACK -> { ps.translate(-across, 0.55, -0.4); ps.mulPose(Axis.ZP.rotationDegrees(-45)); ps.scale(0.5f, 0.5f, 0.5f); }
                    case SHELF -> { ps.translate(-across, 0.36, -0.23); ps.scale(0.32f, 0.32f, 0.32f); }
                    case CLOTHES_HOOK -> { ps.translate(-across, 0.45, -0.38); ps.scale(0.55f, 0.55f, 0.55f); }
                    case SWORD_STAND -> { ps.translate(-across * 0.8, 0.55, 0); ps.mulPose(Axis.ZP.rotationDegrees(-45)); ps.mulPose(Axis.ZP.rotationDegrees(180)); ps.scale(0.75f, 0.75f, 0.75f); }
                    case TOOL_STAND -> { ps.translate(-across, 0.5, 0.05); ps.mulPose(Axis.ZP.rotationDegrees(-45 + 10 * (i % 2))); ps.scale(0.55f, 0.55f, 0.55f); }
                    case PARTS_CRATE -> {
                        ps.translate(-((i % 3) - 1) * 0.28, 0.6 + Math.min(4, s.getCount() / 8) * 0.01, ((i / 3) - 1) * 0.28);
                        ps.mulPose(Axis.XP.rotationDegrees(90));
                        ps.scale(0.28f, 0.28f, 0.28f);
                    }
                    case PRODUCE_BASKET -> {
                        ps.translate(-((i % 2) - 0.5) * 0.28, 0.42, ((i / 2) - 0.5) * 0.28);
                        ps.mulPose(Axis.YP.rotationDegrees(i * 40));
                        ps.scale(0.38f, 0.38f, 0.38f);
                    }
                    case WOOD_RACK -> { ps.translate(-across, 0.25 + row * 0.38, 0); ps.mulPose(Axis.YP.rotationDegrees(90)); ps.scale(0.42f, 0.42f, 0.42f); }
                    case INGOT_RACK -> { ps.translate(-across, 0.2 + row * 0.38, 0); ps.mulPose(Axis.XP.rotationDegrees(90)); ps.scale(0.38f, 0.38f, 0.38f); }
                }
                int copies = ty == StorageType.INGOT_RACK || ty == StorageType.WOOD_RACK || ty == StorageType.PRODUCE_BASKET ? Math.min(4, 1 + s.getCount() / 16) : 1;
                for (int c = 0; c < copies; c++) {
                    items.renderStatic(s, ty == StorageType.WOOD_RACK ? ItemDisplayContext.FIXED : ItemDisplayContext.FIXED, lt, ov, ps, buf, be.getLevel(), i + c);
                    ps.translate(0, 0, -0.06);
                }
                ps.popPose();
            }
        }

        static int cols(StorageType t, int n) {
            return switch (t) {
                case INGOT_RACK, WOOD_RACK -> n / 2;
                case PARTS_CRATE -> 3;
                case PRODUCE_BASKET -> 2;
                default -> n;
            };
        }
    }

    // ===================================================================== construction site
    public static class Construction implements BlockEntityRenderer<ConstructionBlockEntity> {
        public Construction(BlockEntityRendererProvider.Context c) {}

        @Override
        public void render(ConstructionBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            BlockState target = be.target();
            if (target.isAir()) return;
            var br = Minecraft.getInstance().getBlockRenderer();
            TextureAtlasSprite tex = br.getBlockModel(target).getParticleIcon(ModelData.EMPTY);
            VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
            float p = be.progress();
            int step = Math.round(p * be.kind().steps);
            float t = be.getLevel() == null ? 0 : be.getLevel().getGameTime() + pt;
            float bump = t - be.strikeTime < 5 ? (5 - (t - be.strikeTime)) * 0.006f : 0;
            ps.pushPose();
            ps.translate(0, bump, 0);
            Direction f = target.hasProperty(HorizontalDirectionalBlock.FACING) ? target.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
            switch (be.kind()) {
                case LADDER -> {
                    facing(ps, f.getOpposite());
                    float h = Math.min(1f, step / 1f);
                    KineticRenderer.box(vc, ps, 0.12f, 0, 0.82f, 0.25f, h, 0.95f, tex, light);
                    KineticRenderer.box(vc, ps, 0.75f, 0, 0.82f, 0.88f, h, 0.95f, tex, light);
                    int rungs = Math.max(0, (step - 1) * 4 / Math.max(1, be.kind().steps - 1));
                    for (int i = 0; i < rungs; i++) KineticRenderer.box(vc, ps, 0.25f, 0.1f + i * 0.25f, 0.85f, 0.75f, 0.17f + i * 0.25f, 0.92f, tex, light);
                }
                case FENCE -> {
                    KineticRenderer.box(vc, ps, 0.375f, 0, 0.375f, 0.625f, Math.min(1f, step) * 1.0f, 0.625f, tex, light);
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        var prop = net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(d);
                        if (!(target.hasProperty(prop) && target.getValue((net.minecraft.world.level.block.state.properties.BooleanProperty) prop))) continue;
                        for (int r = 0; r < Math.min(2, step - 1); r++) {
                            float y0 = r == 0 ? 0.375f : 0.75f;
                            float x0 = d.getStepX() < 0 ? 0 : d.getStepX() > 0 ? 0.625f : 0.4375f, x1 = d.getStepX() < 0 ? 0.375f : d.getStepX() > 0 ? 1 : 0.5625f;
                            float z0 = d.getStepZ() < 0 ? 0 : d.getStepZ() > 0 ? 0.625f : 0.4375f, z1 = d.getStepZ() < 0 ? 0.375f : d.getStepZ() > 0 ? 1 : 0.5625f;
                            KineticRenderer.box(vc, ps, x0, y0, z0, x1, y0 + 0.1875f, z1, tex, light);
                        }
                    }
                }
                case DOOR -> {
                    facing(ps, f);
                    KineticRenderer.box(vc, ps, 0, 0, 0, 0.1f, 2f, 0.19f, tex, light);
                    KineticRenderer.box(vc, ps, 0.9f, 0, 0, 1f, 2f, 0.19f, tex, light);
                    KineticRenderer.box(vc, ps, 0, 1.9f, 0, 1f, 2f, 0.19f, tex, light);
                    if (step >= 2) KineticRenderer.box(vc, ps, 0.1f, 0, 0.02f, 0.9f, step >= 3 ? 1.9f : 0.95f, 0.17f, tex, light);
                }
                case PANE -> {
                    KineticRenderer.box(vc, ps, 0.44f, 0, 0, 0.56f, 1, 0.06f, tex, light);
                    KineticRenderer.box(vc, ps, 0.44f, 0, 0.94f, 0.56f, 1, 1, tex, light);
                    KineticRenderer.box(vc, ps, 0.44f, 0.94f, 0, 0.56f, 1, 1, tex, light);
                    KineticRenderer.box(vc, ps, 0.44f, 0, 0, 0.56f, 0.06f, 1, tex, light);
                    if (step >= 2) KineticRenderer.box(vc, ps, 0.47f, 0.06f, 0.06f, 0.53f, step >= 3 ? 0.94f : 0.5f, 0.94f, tex, light);
                }
                case BOOKSHELF -> {
                    var planks = sp("block/oak_planks");
                    KineticRenderer.box(vc, ps, 0, 0, 0, 1, 1, 0.1f, planks, light);
                    KineticRenderer.box(vc, ps, 0, 0, 0, 0.1f, 1, 1, planks, light);
                    KineticRenderer.box(vc, ps, 0.9f, 0, 0, 1, 1, 1, planks, light);
                    if (step >= 2) { KineticRenderer.box(vc, ps, 0, 0, 0, 1, 0.1f, 1, planks, light); KineticRenderer.box(vc, ps, 0, 0.45f, 0, 1, 0.55f, 1, planks, light); KineticRenderer.box(vc, ps, 0, 0.9f, 0, 1, 1, 1, planks, light); }
                    int books = step >= 4 ? 12 : step >= 3 ? 6 : 0;
                    String[] wool = {"red_wool", "blue_wool", "green_wool", "brown_wool", "yellow_wool", "black_wool"};
                    for (int b = 0; b < books; b++) {
                        float x = 0.12f + (b % 6) * 0.13f, y = b < 6 ? 0.1f : 0.55f;
                        KineticRenderer.box(vc, ps, x, y, 0.15f, x + 0.11f, y + 0.32f, 0.85f, sp("block/" + wool[b % 6]), light);
                    }
                }
                case BED -> {
                    Direction bf = target.getValue(BedBlock.FACING);
                    facing(ps, bf.getOpposite());
                    var planks = sp("block/oak_planks");
                    KineticRenderer.box(vc, ps, 0, 0, -1, 1, 0.19f, 1, planks, light);
                    if (step >= 2) KineticRenderer.box(vc, ps, 0.05f, 0.19f, -0.95f, 0.95f, 0.45f, 0.95f, sp("block/white_wool"), light);
                    if (step >= 3) KineticRenderer.box(vc, ps, 0.0f, 0.3f, -0.4f, 1f, 0.5625f, 1f, tex, light);
                }
                case WALL -> {
                    float h = p;
                    KineticRenderer.box(vc, ps, 0.25f, 0, 0.25f, 0.75f, h, 0.75f, tex, light);
                }
                default -> {
                    ps.scale(1, Math.max(0.05f, p), 1);
                    br.renderSingleBlock(target, ps, buf, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
                }
            }
            ps.popPose();
        }
    }

    @SuppressWarnings("unused") private static final ConstructionKind K = ConstructionKind.GENERIC;
}
