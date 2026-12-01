package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realcraft.casting.Metal;
import com.realcraft.casting.SmelterBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Shows the molten pool rising inside the smelter, the items sinking into it, and a status label. */
public class SmelterRenderer implements BlockEntityRenderer<SmelterBlockEntity> {
    private final ItemRenderer items;
    private final Font font;

    public SmelterRenderer(BlockEntityRendererProvider.Context c) { items = c.getItemRenderer(); font = c.getFont(); }

    @Override
    public void render(SmelterBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        float time = be.getLevel() == null ? 0 : be.getLevel().getGameTime() + partial;
        int total = be.totalMolten();
        float fill = total / (float) SmelterBlockEntity.CAPACITY;
        float base = 3 / 16f, top = 15 / 16f;
        // stacked layers of molten materials, first poured = bottom
        float y = base;
        for (Map.Entry<String, Integer> e : be.getTank().entrySet()) {
            Metal m = Metal.get(e.getKey());
            float h = (top - base) * e.getValue() / SmelterBlockEntity.CAPACITY;
            if (h <= 0.001f) continue;
            RenderUtil.box(buf.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet()), pose.last(), 3 / 16f, y, 3 / 16f, 13 / 16f, y + h, 13 / 16f,
                    RenderUtil.molten(), m == null ? 0xFF8800 : m.liquidColor(), 245, 0xF000F0, 1);
            y += h;
        }
        // items melting on the surface
        float surf = base + (top - base) * fill;
        for (int i = 0; i < SmelterBlockEntity.SLOTS; i++) {
            ItemStack s = be.getSlot(i);
            if (s.isEmpty()) continue;
            pose.pushPose();
            float ox = (i % 2 == 0 ? -0.13f : 0.13f), oz = (i < 2 ? -0.13f : 0.13f);
            float sink = Math.min(1f, be.getTimer(i) / 60f) * 0.06f;
            pose.translate(0.5 + ox, Math.min(top, surf) + 0.04f - sink + Mth.sin(time * 0.1f + i) * 0.01f, 0.5 + oz);
            pose.mulPose(Axis.YP.rotationDegrees(i * 70 + time * 0.5f));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.3f, 0.3f, 0.3f);
            boolean hot = be.getTemperature() > 600;
            items.renderStatic(s, ItemDisplayContext.FIXED, hot ? 0xF000F0 : light, overlay, pose,
                    hot ? TintedBuffers.tint(buf, 0xFF8030, Math.min(0.7f, be.getTimer(i) / 60f), true) : buf, be.getLevel(), i);
            pose.popPose();
        }
        if (Minecraft.getInstance().hitResult instanceof BlockHitResult bh && bh.getBlockPos().equals(be.getBlockPos())) label(be, pose, buf);
    }

    private void label(SmelterBlockEntity be, PoseStack pose, MultiBufferSource buf) {
        List<MutableComponent> lines = new ArrayList<>();
        lines.add(Component.translatable("label.realcraft.smelter_temp", be.getTemperature()).withStyle(be.getFuel() > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        if (be.getFuel() <= 0) lines.add(Component.translatable("label.realcraft.no_fuel").withStyle(ChatFormatting.DARK_GRAY));
        be.getTank().forEach((k, v) -> lines.add(Component.translatable("metal.realcraft." + k).append(": " + v + " mB")
                .withStyle(ChatFormatting.YELLOW)));
        pose.pushPose();
        pose.translate(0.5, 1.35 + lines.size() * 0.11, 0.5);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.011f, -0.011f, 0.011f);
        Matrix4f m = pose.last().pose();
        int bg = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.35f) * 255f) << 24;
        float y = 0;
        for (MutableComponent c : lines) {
            font.drawInBatch(c, -font.width(c) / 2f, y, 0xFFFFFFFF, false, m, buf, Font.DisplayMode.SEE_THROUGH, bg, 0xF000F0);
            y += 10;
        }
        pose.popPose();
    }
}
