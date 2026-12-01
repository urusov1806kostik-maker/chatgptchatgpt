package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realcraft.RealCraft;
import com.realcraft.station.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Renders the workpieces lying on a station as real 3D objects and animates them while they are worked:
 * logs split apart, hot billets glow and flatten under the hammer, parts slide together when joined,
 * clay rises on the spinning wheel, potions change colour while brewing.
 */
public class StationRenderer implements BlockEntityRenderer<StationBlockEntity> {
    public static final ModelResourceLocation WHEEL_HEAD = ModelResourceLocation.standalone(RealCraft.id("block/pottery_wheel_head"));
    public static final ModelResourceLocation MILL_RUNNER = ModelResourceLocation.standalone(RealCraft.id("block/millstone_runner"));
    public static final ModelResourceLocation SAW_BLADE = ModelResourceLocation.standalone(RealCraft.id("block/sawmill_blade"));

    private static final Map<Item, Boolean> FULL_BLOCK = new HashMap<>();
    private final ItemRenderer items;
    private final BlockRenderDispatcher blocks;
    private final Font font;

    public StationRenderer(BlockEntityRendererProvider.Context ctx) {
        this.items = ctx.getItemRenderer();
        this.blocks = ctx.getBlockRenderDispatcher();
        this.font = ctx.getFont();
    }

    @Override
    public int getViewDistance() { return 48; }

    @Override
    public void render(StationBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int packedLight, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        BlockState state = be.getBlockState();
        Direction facing = state.getValue(StationBlock.FACING);
        StationType type = be.type;
        int light = LevelRenderer.getLightColor(level, be.getBlockPos().above());
        float time = level.getGameTime() + partial;
        float strikeAge = time - be.strikeTime;
        float impact = strikeAge < 6 ? 1f - strikeAge / 6f : 0f;
        impact = impact * impact;
        float popAge = time - be.completeTime;
        float pop = popAge < 8 ? 1f - popAge / 8f : 0f;

        WorkPlan plan = be.currentPlan();
        float prog = be.progressFraction();
        WorkAction.Anim anim = plan != null && prog > 0 ? plan.action().anim : WorkAction.Anim.NONE;

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180f - facing.toYRot()));

        // ---- animated station parts
        float spin = Mth.lerp(partial, be.spinO, be.spin);
        if (type == StationType.POTTERY_WHEEL) renderPart(WHEEL_HEAD, pose, buf, light, overlay, spin, 0f);
        if (type == StationType.MILLSTONE) renderPart(MILL_RUNNER, pose, buf, light, overlay, spin * 0.5f, 0f);
        if (type == StationType.SAWMILL) {
            float bladeSpin = (plan != null && prog > 0) ? time * 25f : 0f;
            renderSawBlade(pose, buf, light, overlay, bladeSpin, impact);
        }
        if (type == StationType.QUENCH_TUB && be.getWater() > 0) renderWater(pose, buf, light, be.getWater(), time, Heat.isHot(be.getSlot(0)));

        // ---- workpieces
        int n = type.slots;
        for (int i = 0; i < n; i++) {
            ItemStack s = be.getSlot(i);
            if (s.isEmpty()) continue;
            float[] off = be.slotPos(i);
            pose.pushPose();
            float y = type.surface;
            float ox = off[0], oz = off[1];
            if (anim == WorkAction.Anim.CONVERGE) {
                float k = type.isGrid() ? 0.3f : 0.65f;
                ox *= 1f - prog * k;
                oz *= 1f - prog * k;
            }
            pose.translate(ox, y + impact * 0.03f, oz);
            if (type == StationType.ALCHEMY_TABLE && i < 3) {
                renderBottle(be, s, i, pose, buf, light, overlay, level);
            } else if (type == StationType.POTTERY_WHEEL && s.is(Items.CLAY_BALL)) {
                renderClay(s, pose, buf, light, overlay, spin, prog);
            } else {
                if (type == StationType.DRYING_RACK) renderDrying(be, s, i, pose, buf, light, overlay, level);
                else if (type == StationType.PAINTER_TABLE && prog > 0 && plan != null && plan.source().equals("paint") && !(s.getItem() instanceof com.realcraft.item.PaintPotItem)) {
                    int col = plan.result().is(s.getItem()) || true ? paintColor(be) : 0xFFFFFF;
                    renderWorkpiece(be, s, i, pose, TintedBuffers.tint(buf, col, prog * 0.85f, false), light, overlay, anim, prog, impact, time, level);
                } else renderWorkpiece(be, s, i, pose, buf, light, overlay, anim, prog, impact, time, level);
            }
            pose.popPose();
        }

        // ---- molten metal poured into the mold
        if (type == StationType.CASTING_TABLE && be.getCastAmount() > 0 && !anyMold3d(be, level)) {
            com.realcraft.casting.Metal m = com.realcraft.casting.Metal.get(be.getCastMetal());
            float fill = be.getCastNeed() <= 0 ? 0 : Math.min(1f, be.getCastAmount() / (float) be.getCastNeed());
            float cool = be.castCoolFraction();
            int col = m == null ? 0xFF8800 : RenderUtil.lerp(m.liquidColor(), m.solidColor(), cool);
            float y0 = type.surface + 0.012f;
            float yTop = y0 + 0.01f + fill * 0.05f;
            RenderUtil.box(buf.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet()), pose.last(), -0.2f, y0, -0.12f, 0.2f, yTop, 0.12f,
                    RenderUtil.molten(), col, 235, cool < 0.8f ? 0xF000F0 : light, 1 | 4);
        }

        // ---- ghost of the held item under the cursor ("in your hands")
        renderGhost(be, pose, buf, light, overlay, time);
        if (!be.getBlueprint().isEmpty()) renderBlueprint(be, pose, buf, light, overlay, time, level);
        if (type.isVise()) renderVise(be, pose, buf, light, partial, time);
        if (be.getTier() > 0) renderFittings(be, pose, buf, light);

        // ---- finished product
        ItemStack out = be.getOutput();
        if (!out.isEmpty()) {
            pose.pushPose();
            float bob = Mth.sin(time * 0.08f) * 0.015f;
            pose.translate(0, type.surface + 0.12f + bob + pop * 0.15f, type == StationType.GROUND_SPOT ? 0 : 0.0f);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2f % 360));
            float sc = 0.42f + pop * 0.15f;
            pose.scale(sc, sc, sc);
            renderStackGlow(out, ItemDisplayContext.FIXED, pose, buf, light, overlay, level, be.getBlockPos());
            pose.popPose();
        }
        pose.popPose();

        // ---- label & ghost preview when the player looks at the station
        if (isLookedAt(be)) renderInfo(be, plan, prog, pose, buf, time, light);
    }

    private static int paintColor(StationBlockEntity be) {
        for (ItemStack s : be.nonEmptyStacks())
            if (s.getItem() instanceof com.realcraft.item.PaintPotItem) return com.realcraft.item.PaintPotItem.color(s).getTextureDiffuseColor() & 0xFFFFFF;
        return 0xFFFFFF;
    }

    /** Items hang from the drying bar and slowly darken / shrink as they dry; in the rain drops fall from them. */
    private void renderDrying(StationBlockEntity be, ItemStack s, int i, PoseStack pose, MultiBufferSource buf, int light, int overlay, Level level) {
        float p = be.dryProgress(i);
        pose.pushPose();
        pose.translate(0, -0.18f, 0);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        float k = 0.42f * (1f - 0.15f * p);
        pose.scale(k, k, k);
        MultiBufferSource b = p > 0.02f ? TintedBuffers.tint(buf, 0x8A6A40, p * 0.35f, false) : buf;
        items.renderStatic(s, ItemDisplayContext.FIXED, light, overlay, pose, b, level, i);
        pose.popPose();
    }

    /** Ghost outlines of the parts a blueprint asks for, numbered in assembly order. */
    private void renderBlueprint(StationBlockEntity be, PoseStack pose, MultiBufferSource buf, int light, int overlay, float time, Level level) {
        var bp = be.getBlueprint().get(com.realcraft.registry.ModComponents.BLUEPRINT.get());
        if (bp == null) return;
        // the sheet itself lies at the back corner
        pose.pushPose();
        pose.translate(-0.3f, be.type.surface + 0.005f, 0.3f);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(0.3f, 0.3f, 0.3f);
        items.renderStatic(be.getBlueprint(), ItemDisplayContext.FIXED, light, overlay, pose, buf, level, 0);
        pose.popPose();
        ResourceLocation id = ResourceLocation.tryParse(bp.recipe().replace("disassembly:", "").replace("repair:", ""));
        if (id == null) return;
        var holder = level.getRecipeManager().byKey(id).orElse(null);
        if (holder == null) return;
        List<ItemStack> want = new java.util.ArrayList<>();
        List<float[]> where = new java.util.ArrayList<>();
        if (holder.value() instanceof com.realcraft.recipe.WorkingRecipe wr) {
            for (int i = 0; i < wr.ingredients().size(); i++) {
                ItemStack[] it = wr.ingredients().get(i).ingredient().getItems();
                if (it.length == 0) continue;
                want.add(it[(int) (time / 30) % it.length].copyWithCount(wr.ingredients().get(i).count()));
                where.add(be.type.slotOffset(i % be.type.slots));
            }
        } else if (holder.value() instanceof net.minecraft.world.item.crafting.ShapedRecipe sr) {
            for (int y = 0; y < sr.getHeight(); y++) for (int x = 0; x < sr.getWidth(); x++) {
                ItemStack[] it = sr.getIngredients().get(y * sr.getWidth() + x).getItems();
                if (it.length == 0) continue;
                want.add(it[(int) (time / 30) % it.length].copyWithCount(1));
                where.add(be.type.slotOffset(y * 3 + x));
            }
        } else {
            var ings = holder.value().getIngredients();
            for (int i = 0; i < ings.size(); i++) {
                ItemStack[] it = ings.get(i).getItems();
                if (it.length == 0) continue;
                want.add(it[(int) (time / 30) % it.length].copyWithCount(1));
                where.add(be.type.slotOffset(i % be.type.slots));
            }
        }
        for (int i = 0; i < want.size(); i++) {
            ItemStack w = want.get(i);
            boolean present = false;
            for (ItemStack s : be.nonEmptyStacks()) if (ItemStack.isSameItem(s, w) && s.getCount() >= w.getCount()) present = true;
            if (present) continue;
            float[] o = where.get(i);
            pose.pushPose();
            pose.translate(o[0], be.type.surface + 0.03f + Mth.sin(time * 0.15f + i) * 0.01f, o[1]);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            float sc = be.type.isGrid() ? 0.22f : 0.36f;
            pose.scale(sc, sc, sc);
            items.renderStatic(w, ItemDisplayContext.FIXED, 0xF000F0, overlay, pose, ghostBuffer(buf), level, i);
            pose.popPose();
            // assembly order number
            pose.pushPose();
            pose.translate(o[0], be.type.surface + 0.16f, o[1]);
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            pose.scale(0.012f, -0.012f, 0.012f);
            String n = (i + 1) + (w.getCount() > 1 ? " ×" + w.getCount() : "");
            font.drawInBatch(n, -font.width(n) / 2f, 0, 0xFF9AD8FF, false, pose.last().pose(), buf, Font.DisplayMode.SEE_THROUGH, 0x80102840, 0xF000F0);
            pose.popPose();
        }
    }

    /** Vise jaws close as the handle is turned; the handle bar rotates. */
    private void renderVise(StationBlockEntity be, PoseStack pose, MultiBufferSource buf, int light, float partial, float time) {
        var vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        boolean smith = be.type == StationType.SMITH_VISE;
        var jaw = KineticRenderer.sprite("minecraft", smith ? "block/anvil" : "block/oak_planks");
        var steel = KineticRenderer.sprite("minecraft", "block/iron_block");
        float open = 0.08f + (1f - be.getClamp() / 4f) * 0.12f;
        float y0 = be.type.surface - 0.06f, y1 = be.type.surface + 0.16f;
        RenderUtil.box(vc, pose.last(), -0.32f, y0, -open - 0.1f, 0.32f, y1, -open, jaw, 0xFFFFFF, 255, light, 7);
        RenderUtil.box(vc, pose.last(), -0.32f, y0, open, 0.32f, y1, open + 0.1f, jaw, 0xFFFFFF, 255, light, 7);
        pose.pushPose();
        pose.translate(0, be.type.surface + 0.02f, open + 0.25f);
        pose.mulPose(Axis.ZP.rotationDegrees(be.getClamp() * 90f));
        RenderUtil.box(vc, pose.last(), -0.03f, -0.03f, -0.15f, 0.03f, 0.03f, 0.15f, steel, 0xFFFFFF, 255, light, 7);
        RenderUtil.box(vc, pose.last(), -0.25f, -0.025f, 0.12f, 0.25f, 0.025f, 0.17f, steel, 0xFFFFFF, 255, light, 7);
        pose.popPose();
    }

    /** Bronze or steel corner fittings show a station's upgrade tier. */
    private void renderFittings(StationBlockEntity be, PoseStack pose, MultiBufferSource buf, int light) {
        var vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        var s = KineticRenderer.sprite(RealCraft.MODID, be.getTier() >= 2 ? "block/steel_block" : "block/bronze_block");
        float y = be.type.surface;
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2)
            RenderUtil.box(vc, pose.last(), sx * 0.5f - (sx > 0 ? 0.12f : -0.0f) - (sx < 0 ? 0 : 0), y - 0.12f, sz * 0.5f - (sz > 0 ? 0.12f : 0f),
                    sx * 0.5f + (sx < 0 ? 0.12f : 0f), y + 0.005f, sz * 0.5f + (sz < 0 ? 0.12f : 0f), s, 0xFFFFFF, 255, light, 7);
    }

    private void renderGhost(StationBlockEntity be, PoseStack pose, MultiBufferSource buf, int light, int overlay, float time) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.hitResult instanceof BlockHitResult bh) || mc.hitResult.getType() != HitResult.Type.BLOCK
                || !bh.getBlockPos().equals(be.getBlockPos())) return;
        ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof com.realcraft.item.TongsItem) held = com.realcraft.item.TongsItem.getHeld(held);
        if (held.isEmpty() || held.getItem() instanceof com.realcraft.item.RealToolItem) return;
        WorkPlan cur = be.currentPlan();
        if (cur != null && cur.toolMatches(mc.player.getMainHandItem())) return;
        if (be.place(held, 1, be.cellFromHit(bh), true) <= 0) return;
        float x, z;
        if (be.type.isGrid()) {
            float[] c = be.type.slotOffset(be.cellFromHit(bh));
            x = c[0];
            z = c[1];
        } else {
            float[] l = be.localHit(bh.getLocation());
            float[] b = be.type.bounds();
            x = Mth.clamp(l[0], -b[0], b[0]);
            z = Mth.clamp(l[1], -b[1], b[1]);
        }
        pose.pushPose();
        pose.translate(x, be.type.surface + 0.06f + Mth.sin(time * 0.25f) * 0.015f, z);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        float sc = be.type.isGrid() ? 0.24f : 0.4f;
        pose.scale(sc, sc, sc);
        items.renderStatic(held.copyWithCount(1), ItemDisplayContext.FIXED, 0xF000F0, overlay, pose, ghostBuffer(buf), be.getLevel(), 0);
        pose.popPose();
    }

    /** Renders anything as a translucent pale ghost. */
    private static MultiBufferSource ghostBuffer(MultiBufferSource src) {
        return rt -> {
            VertexConsumer d = src.getBuffer(net.minecraft.client.renderer.Sheets.translucentItemSheet());
            return new VertexConsumer() {
                @Override public VertexConsumer addVertex(float x, float y, float z) { d.addVertex(x, y, z); return this; }
                @Override public VertexConsumer setColor(int r, int g, int b, int a) { d.setColor(Math.min(255, r + 40), Math.min(255, g + 40), Math.min(255, b + 60), 120); return this; }
                @Override public VertexConsumer setUv(float u, float v) { d.setUv(u, v); return this; }
                @Override public VertexConsumer setUv1(int u, int v) { d.setUv1(u, v); return this; }
                @Override public VertexConsumer setUv2(int u, int v) { d.setUv2(u, v); return this; }
                @Override public VertexConsumer setNormal(float x, float y, float z) { d.setNormal(x, y, z); return this; }
            };
        };
    }

    private static boolean isLookedAt(StationBlockEntity be) {
        Minecraft mc = Minecraft.getInstance();
        HitResult hr = mc.hitResult;
        return hr instanceof BlockHitResult bh && hr.getType() == HitResult.Type.BLOCK && bh.getBlockPos().equals(be.getBlockPos());
    }

    // =============================================================================================

    private void renderWorkpiece(StationBlockEntity be, ItemStack s, int slot, PoseStack pose, MultiBufferSource buf, int light, int overlay,
                                 WorkAction.Anim anim, float p, float impact, float time, Level level) {
        boolean block = isFullBlock(s, level);
        int copies = Math.min(4, 1 + (s.getCount() - 1) / 8);
        StationType type = be.type;
        float baseScale = type.isGrid() ? 0.24f : type == StationType.MORTAR ? 0.22f : (block ? 0.36f : 0.42f);
        if (type == StationType.GROUND_SPOT) baseScale = block ? 0.3f : 0.38f;
        for (int c = 0; c < copies; c++) {
            pose.pushPose();
            float h = block ? baseScale : 0.03f;
            pose.translate(0, c * h * (block ? 1f : 1f), 0);
            pose.mulPose(Axis.YP.rotationDegrees((slot * 37 + c * 23) % 40 - 20));
            switch (anim) {
                case SPLIT -> {
                    renderHalves(s, block, baseScale, p, impact, pose, buf, light, overlay, level, be, true);
                    pose.popPose();
                    continue;
                }
                case SAW -> {
                    pose.translate(Mth.sin(time * 1.3f) * 0.012f * (impact > 0 ? 1 : 0), 0, 0);
                    renderHalves(s, block, baseScale, p * 0.6f, 0, pose, buf, light, overlay, level, be, false);
                    pose.popPose();
                    continue;
                }
                case FORGE -> {
                    float sq = 1f - 0.42f * p - impact * 0.08f;
                    pose.scale(1f + 0.38f * p + impact * 0.05f, Math.max(0.35f, sq), 1f + 0.1f * p);
                }
                case SQUASH -> pose.scale(1f + 0.3f * p, Math.max(0.4f, 1f - 0.5f * p - impact * 0.1f), 1f + 0.3f * p);
                case GRIND -> {
                    pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(0f, be.spinO, be.spin) * 2f));
                    float k = 1f - 0.3f * p;
                    pose.scale(k, k, k);
                }
                case CARVE -> {
                    float k = 1f - 0.12f * p;
                    pose.scale(k, k, k);
                    pose.translate((impact) * 0.01f * Mth.sin(time * 3f), 0, 0);
                }
                case CONVERGE -> {
                    float k = 1f - 0.15f * p;
                    pose.scale(k, k, k);
                }
                default -> {}
            }
            if (block) {
                renderBlockItem(s, baseScale, pose, buf, light, overlay, level, be.getBlockPos(), anim == WorkAction.Anim.CARVE ? p : 0f);
            } else if (is3d(s, level)) {
                // 3D item models (molds, plates, dough...) stand on the surface instead of lying flat
                float sc = baseScale * 1.4f;
                pose.translate(0, sc * 0.45f, 0);
                pose.scale(sc, sc, sc);
                renderStackGlow(s, ItemDisplayContext.FIXED, pose, buf, light, overlay, level, be.getBlockPos());
                if (type == StationType.CASTING_TABLE && be.getCastAmount() > 0 && c == 0) renderMoltenInMold(be, pose, buf, light);
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.scale(baseScale, baseScale, baseScale);
                renderStackGlow(s, ItemDisplayContext.FIXED, pose, buf, light, overlay, level, be.getBlockPos());
            }
            pose.popPose();
        }
    }

    private boolean anyMold3d(StationBlockEntity be, Level level) {
        for (ItemStack s : be.nonEmptyStacks()) if (is3d(s, level)) return true;
        return false;
    }

    /** Molten metal filling the cavity on top of a 3D mold (model space of the mold). */
    private void renderMoltenInMold(StationBlockEntity be, PoseStack pose, MultiBufferSource buf, int light) {
        com.realcraft.casting.Metal m = com.realcraft.casting.Metal.get(be.getCastMetal());
        float fill = be.getCastNeed() <= 0 ? 0 : Math.min(1f, be.getCastAmount() / (float) be.getCastNeed());
        float cool = be.castCoolFraction();
        int col = m == null ? 0xFF8800 : RenderUtil.lerp(m.liquidColor(), m.solidColor(), cool);
        float half = 0.26f * (0.5f + 0.5f * fill);
        RenderUtil.box(buf.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet()), pose.last(), -half, -0.226f, -half * 0.8f, half, -0.214f + fill * 0.01f, half * 0.8f,
                RenderUtil.molten(), col, 240, cool < 0.8f ? 0xF000F0 : light, 1);
    }

    private static final Map<Item, Boolean> GUI3D = new HashMap<>();

    private boolean is3d(ItemStack s, Level level) {
        return GUI3D.computeIfAbsent(s.getItem(), it -> !(it instanceof BlockItem) && items.getModel(s, level, null, 0).isGui3d());
    }

    /** Renders a workpiece as two halves drifting apart: the log splitting under the axe. */
    private void renderHalves(ItemStack s, boolean block, float scale, float p, float impact, PoseStack pose, MultiBufferSource buf,
                              int light, int overlay, Level level, StationBlockEntity be, boolean tilt) {
        if (p <= 0.001f) {
            if (block) renderBlockItem(s, scale, pose, buf, light, overlay, level, be.getBlockPos(), 0);
            else { pose.mulPose(Axis.XP.rotationDegrees(90)); pose.scale(scale, scale, scale); renderStackGlow(s, ItemDisplayContext.FIXED, pose, buf, light, overlay, level, be.getBlockPos()); }
            return;
        }
        float gap = p * 0.11f + impact * 0.02f;
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * (scale * 0.25f + gap), 0, 0);
            if (tilt) pose.mulPose(Axis.ZP.rotationDegrees(-side * p * 22f));
            if (block) {
                pose.scale(0.5f, 1f, 1f);
                renderBlockItem(s, scale, pose, buf, light, overlay, level, be.getBlockPos(), p);
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.scale(scale * 0.5f, scale, scale);
                renderStackGlow(s, ItemDisplayContext.FIXED, pose, buf, light, overlay, level, be.getBlockPos());
            }
            pose.popPose();
        }
    }

    private boolean isFullBlock(ItemStack s, Level level) {
        return FULL_BLOCK.computeIfAbsent(s.getItem(), it -> {
            if (!(it instanceof BlockItem bi)) return false;
            BlockState st = bi.getBlock().defaultBlockState();
            if (st.getRenderShape() != RenderShape.MODEL) return false;
            try {
                return Block.isShapeFullBlock(st.getShape(level, BlockPos.ZERO));
            } catch (Exception e) {
                return false;
            }
        });
    }

    /** Draws a block item as a small real block, with breaking cracks that grow with work progress. */
    private void renderBlockItem(ItemStack s, float scale, PoseStack pose, MultiBufferSource buf, int light, int overlay, Level level, BlockPos pos, float crack) {
        BlockState st = ((BlockItem) s.getItem()).getBlock().defaultBlockState();
        pose.pushPose();
        pose.scale(scale, scale, scale);
        pose.translate(-0.5, 0, -0.5);
        int heat = Heat.get(s);
        int glow = Heat.glowColor(heat);
        MultiBufferSource b = glow >= 0 ? TintedBuffers.tint(buf, glow, Heat.glowStrength(heat), Heat.emissive(heat)) : buf;
        blocks.renderSingleBlock(st, pose, b, Heat.emissive(heat) ? 0xF000F0 : light, overlay, ModelData.EMPTY, null);
        if (crack > 0.05f) {
            int stage = Mth.clamp((int) (crack * 10f), 0, 9);
            VertexConsumer vc = new SheetedDecalTextureGenerator(buf.getBuffer(ModelBakery.DESTROY_TYPES.get(stage)), pose.last(), 1.0f);
            blocks.getModelRenderer().renderModel(pose.last(), vc, st, blocks.getBlockModel(st), 1f, 1f, 1f, light, overlay, ModelData.EMPTY, null);
        }
        pose.popPose();
    }

    private void renderStackGlow(ItemStack s, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buf, int light, int overlay, Level level, BlockPos pos) {
        int heat = Heat.get(s);
        int glow = Heat.glowColor(heat);
        if (Heat.emissive(heat)) {
            items.renderStatic(s, ctx, 0xF000F0, overlay, pose, TintedBuffers.tint(buf, glow, Heat.glowStrength(heat) * 0.5f, true), level, (int) pos.asLong());
        } else {
            items.renderStatic(s, ctx, light, overlay, pose, buf, level, (int) pos.asLong());
        }
    }

    private void renderPart(ModelResourceLocation id, PoseStack pose, MultiBufferSource buf, int light, int overlay, float rotY, float dy) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        if (model == Minecraft.getInstance().getModelManager().getMissingModel()) return;
        pose.pushPose();
        pose.translate(0, dy, 0);
        pose.mulPose(Axis.YP.rotationDegrees(rotY));
        pose.translate(-0.5, 0, -0.5);
        blocks.getModelRenderer().renderModel(pose.last(), buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet()), null, model, 1f, 1f, 1f, light, overlay, ModelData.EMPTY, RenderType.cutout());
        pose.popPose();
    }

    private void renderSawBlade(PoseStack pose, MultiBufferSource buf, int light, int overlay, float spin, float impact) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(SAW_BLADE);
        if (model == Minecraft.getInstance().getModelManager().getMissingModel()) return;
        pose.pushPose();
        pose.translate(0, 0.8f, 0.0f);
        pose.mulPose(Axis.XP.rotationDegrees(spin));
        pose.scale(0.6f, 0.6f, 0.6f);
        pose.translate(-0.5, -0.5, -0.5);
        blocks.getModelRenderer().renderModel(pose.last(), buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet()), null, model, 1f, 1f, 1f, light, overlay, ModelData.EMPTY, RenderType.cutout());
        pose.popPose();
    }

    private void renderWater(PoseStack pose, MultiBufferSource buf, int light, int level, float time, boolean boiling) {
        TextureAtlasSprite sp = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("block/water_still"));
        VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet());
        float y = 0.3125f + level * 0.11f + (boiling ? Mth.sin(time * 0.9f) * 0.004f : 0f);
        float a = 0.8125f / 2f - 0.5f + 0.5f; // inner half-size
        float min = -0.375f, max = 0.375f;
        Matrix4f m = pose.last().pose();
        int r = 0x3F, g = 0x76, b = 0xE4;
        if (boiling) { r = 0x8A; g = 0xA8; b = 0xE8; }
        float u0 = sp.getU0(), u1 = sp.getU1(), v0 = sp.getV0(), v1 = sp.getV1();
        vc.addVertex(m, min, y, min).setColor(r, g, b, 200).setUv(u0, v0).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 1, 0);
        vc.addVertex(m, min, y, max).setColor(r, g, b, 200).setUv(u0, v1).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 1, 0);
        vc.addVertex(m, max, y, max).setColor(r, g, b, 200).setUv(u1, v1).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 1, 0);
        vc.addVertex(m, max, y, min).setColor(r, g, b, 200).setUv(u1, v0).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 1, 0);
    }

    private void renderBottle(StationBlockEntity be, ItemStack s, int slot, PoseStack pose, MultiBufferSource buf, int light, int overlay, Level level) {
        ItemStack show = s;
        ItemStack ing = be.getSlot(3);
        if (be.getBrew() > 0 && !ing.isEmpty() && s.has(DataComponents.POTION_CONTENTS) && level.potionBrewing().hasMix(s, ing)) {
            ItemStack to = level.potionBrewing().mix(ing, s);
            PotionContents a = s.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            PotionContents b = to.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            float f = Math.min(1f, be.getBrew() / (float) StationBlockEntity.BREW_TIME);
            int col = lerpColor(a.getColor(), b.getColor(), f * f);
            show = s.copy();
            show.set(DataComponents.POTION_CONTENTS, new PotionContents(a.potion(), Optional.of(col), a.customEffects()));
        }
        pose.translate(0, 0.2f, 0);
        pose.scale(0.42f, 0.42f, 0.42f);
        items.renderStatic(show, ItemDisplayContext.FIXED, light, overlay, pose, buf, level, (int) be.getBlockPos().asLong() + slot);
    }

    private void renderClay(ItemStack s, PoseStack pose, MultiBufferSource buf, int light, int overlay, float spin, float p) {
        BlockState clay = net.minecraft.world.level.block.Blocks.CLAY.defaultBlockState();
        float amount = Math.min(1f, 0.6f + s.getCount() * 0.1f);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        float w = 0.32f * amount * (1f - 0.25f * p);
        float h = 0.22f * amount * (1f + 0.9f * p);
        pose.scale(w, h, w);
        pose.translate(-0.5, 0, -0.5);
        blocks.renderSingleBlock(clay, pose, buf, light, overlay, ModelData.EMPTY, null);
    }

    private static int lerpColor(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 255, (b >> 16) & 255);
        int g = (int) Mth.lerp(t, (a >> 8) & 255, (b >> 8) & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return (r << 16) | (g << 8) | bl;
    }

    // =============================================================================================

    private void renderInfo(StationBlockEntity be, WorkPlan plan, float prog, PoseStack pose, MultiBufferSource buf, float time, int light) {
        List<MutableComponent> lines = new java.util.ArrayList<>();
        StationType type = be.type;
        if (plan != null && be.getOutput().isEmpty()) {
            MutableComponent l = Component.literal("→ ").withStyle(ChatFormatting.GRAY).append(plan.result().getHoverName().copy().withStyle(ChatFormatting.WHITE));
            if (plan.result().getCount() > 1) l.append(Component.literal(" ×" + plan.result().getCount()).withStyle(ChatFormatting.YELLOW));
            lines.add(l);
            int size = be.getPlans().size();
            if (size > 1) lines.add(Component.translatable("label.realcraft.choice", be.selectedIndex() + 1, size).withStyle(ChatFormatting.AQUA));
            MutableComponent tool = Component.translatable("label.realcraft.tool").withStyle(ChatFormatting.GRAY);
            if (plan.tool() == null) tool.append(Component.translatable("message.realcraft.bare_hands").withStyle(ChatFormatting.GOLD));
            else {
                ItemStack[] it = plan.tool().getItems();
                if (it.length > 0) tool.append(it[(int) (time / 30) % it.length].getHoverName().copy().withStyle(ChatFormatting.GOLD));
            }
            lines.add(tool);
            if (prog > 0) lines.add(bar(prog));
            if (plan.minHeat() > 0) lines.add(Component.translatable("label.realcraft.needs_heat", plan.minHeat()).withStyle(ChatFormatting.RED));
        }
        if (!be.getOutput().isEmpty()) {
            lines.add(Component.translatable("label.realcraft.ready", be.getOutput().getHoverName()).withStyle(ChatFormatting.GREEN));
        }
        switch (type) {
            case FORGE -> {
                lines.add(Component.translatable("label.realcraft.forge_temp", be.getTemperature()).withStyle(be.getTemperature() > 900 ? ChatFormatting.GOLD : ChatFormatting.RED));
                if (be.getFuel() <= 0) lines.add(Component.translatable("label.realcraft.no_fuel").withStyle(ChatFormatting.DARK_GRAY));
                for (ItemStack s : be.nonEmptyStacks()) {
                    lines.add(Component.literal(s.getHoverName().getString() + ": " + Heat.get(s) + "°C").withStyle(ChatFormatting.YELLOW));
                }
            }
            case KITCHEN_STOVE -> {
                lines.add(Component.translatable("label.realcraft.stove_temp", be.getTemperature()).withStyle(ChatFormatting.GOLD));
                if (be.getFuel() <= 0) lines.add(Component.translatable("label.realcraft.no_fuel").withStyle(ChatFormatting.DARK_GRAY));
                if (be.getBrew() > 0) lines.add(Component.translatable("label.realcraft.pot_cooking").withStyle(ChatFormatting.YELLOW));
            }
            case ALCHEMY_TABLE -> {
                lines.add(Component.translatable("label.realcraft.blaze", be.getFuel()).withStyle(ChatFormatting.GOLD));
                ItemStack ing = be.getSlot(3);
                if (!ing.isEmpty() && !ing.has(com.realcraft.registry.ModComponents.GROUND.get()))
                    lines.add(Component.translatable("label.realcraft.grind_first").withStyle(ChatFormatting.RED));
                if (be.getBrew() > 0) lines.add(bar(be.getBrew() / (float) StationBlockEntity.BREW_TIME));
            }
            case QUENCH_TUB -> {
                lines.add(Component.translatable("label.realcraft.water", be.getWater()).withStyle(ChatFormatting.BLUE));
                ItemStack s = be.getSlot(0);
                if (!s.isEmpty() && Heat.get(s) > Heat.AMBIENT + 20) lines.add(Component.literal(Heat.get(s) + "°C").withStyle(ChatFormatting.YELLOW));
            }
            case CASTING_TABLE -> { if (be.getBrew() > 0) lines.add(bar(be.getBrew() / 60f)); }
            case SMITHING_ANVIL -> {
                for (ItemStack s : be.nonEmptyStacks()) if (Heat.get(s) > Heat.AMBIENT + 20)
                    lines.add(Component.literal(Heat.get(s) + "°C").withStyle(Heat.get(s) >= 600 ? ChatFormatting.GOLD : ChatFormatting.DARK_RED));
            }
            default -> {}
        }
        if (be.hasHelper()) lines.add(Component.translatable("label.realcraft.helper", be.getHelperName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (type.isVise() && !be.nonEmptyStacks().isEmpty() && !be.isClamped())
            lines.add(Component.translatable("label.realcraft.clamp", be.getClamp()).withStyle(ChatFormatting.YELLOW));
        if (type == StationType.DRYING_RACK) {
            float f = be.dryingFactor();
            lines.add(Component.translatable(f <= 0 ? "label.realcraft.dry_rain" : "label.realcraft.dry_speed", String.format("%.1f", f))
                    .withStyle(f <= 0 ? ChatFormatting.BLUE : ChatFormatting.GOLD));
        }
        if (com.realcraft.RCConfig.STATION_WEAR.get() && be.getCondition() < StationBlockEntity.MAX_CONDITION / 4)
            lines.add(Component.translatable("label.realcraft.worn", be.getCondition() * 100 / StationBlockEntity.MAX_CONDITION).withStyle(ChatFormatting.RED));
        if (be.getTier() > 0) lines.add(Component.translatable("label.realcraft.tier", be.getTier()).withStyle(ChatFormatting.AQUA));
        if (lines.isEmpty()) return;

        // ghost of the selected result
        if (plan != null && be.getOutput().isEmpty() && type.kind != StationType.Kind.FORGE) {
            pose.pushPose();
            pose.translate(0.5, type.surface + 0.38 + Mth.sin(time * 0.1f) * 0.03, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(time * 3 % 360));
            pose.scale(0.3f, 0.3f, 0.3f);
            items.renderStatic(plan.result(), ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buf, be.getLevel(), 0);
            pose.popPose();
        }

        pose.pushPose();
        pose.translate(0.5, type.surface + 0.5 + lines.size() * 0.11, 0.5);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.011f, -0.011f, 0.011f);
        Matrix4f m = pose.last().pose();
        int bg = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.35f) * 255f) << 24;
        float y = 0;
        for (MutableComponent c : lines) {
            float x = -font.width(c) / 2f;
            font.drawInBatch(c, x, y, 0xFFFFFFFF, false, m, buf, Font.DisplayMode.SEE_THROUGH, bg, 0xF000F0);
            y += 10;
        }
        pose.popPose();
    }

    private static MutableComponent bar(float f) {
        int n = 12, full = Math.round(f * n);
        StringBuilder a = new StringBuilder(), b = new StringBuilder();
        for (int i = 0; i < n; i++) (i < full ? a : b).append('|');
        return Component.literal(a.toString()).withStyle(ChatFormatting.GREEN)
                .append(Component.literal(b.toString()).withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(" " + Math.round(f * 100) + "%").withStyle(ChatFormatting.WHITE));
    }
}
