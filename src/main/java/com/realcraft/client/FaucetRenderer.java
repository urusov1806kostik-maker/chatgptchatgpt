package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realcraft.casting.FaucetBlockEntity;
import com.realcraft.casting.Metal;
import com.realcraft.station.StationBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** The glowing stream of molten metal falling from the faucet into the mold below. */
public class FaucetRenderer implements BlockEntityRenderer<FaucetBlockEntity> {
    public FaucetRenderer(BlockEntityRendererProvider.Context c) {}

    @Override
    public void render(FaucetBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        if (!be.isStreaming() || be.getLevel() == null) return;
        Metal m = Metal.get(be.getStreamMetal());
        int color = m == null ? 0xFF8800 : m.liquidColor();
        Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        // spout tip sits 4px out from the smelter wall, toward FACING
        float cx = 0.5f - f.getStepX() * 0.5f + f.getStepX() * (5.5f / 16f);
        float cz = 0.5f - f.getStepZ() * 0.5f + f.getStepZ() * (5.5f / 16f);
        float bottom = -1f + 0.78f;
        if (be.getLevel().getBlockEntity(be.getBlockPos().below()) instanceof StationBlockEntity t) bottom = -1f + t.type.surface + 0.02f;
        float time = be.getLevel().getGameTime() + partial;
        float w = 1.6f / 16f + Mth.sin(time * 0.7f) * 0.15f / 16f;
        RenderUtil.box(buf.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet()), pose.last(), cx - w, bottom, cz - w, cx + w, 6.5f / 16f, cz + w,
                RenderUtil.molten(), color, 240, 0xF000F0, 4);
    }

    @Override
    public boolean shouldRenderOffScreen(FaucetBlockEntity be) { return true; }
}
