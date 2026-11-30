package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realcraft.automation.TripHammerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** Shows the mounted tool and animates its downward strike. */
public class TripHammerRenderer implements BlockEntityRenderer<TripHammerBlockEntity> {
    private final ItemRenderer items;

    public TripHammerRenderer(BlockEntityRendererProvider.Context ctx) { this.items = ctx.getItemRenderer(); }

    @Override
    public void render(TripHammerBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        ItemStack tool = be.getTool();
        if (tool.isEmpty() || be.getLevel() == null) return;
        float age = be.getLevel().getGameTime() + partial - be.strikeTime;
        float k = age < 4 ? age / 4f : age < 12 ? 1f - (age - 4) / 8f : 0f;
        float swing = (float) Math.sin(k * Math.PI / 2);
        pose.pushPose();
        pose.translate(0.5, 0.55 - swing * 0.55, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(-135 + swing * 25));
        pose.scale(0.75f, 0.75f, 0.75f);
        items.renderStatic(tool, ItemDisplayContext.FIXED, light, overlay, pose, buf, be.getLevel(), 0);
        pose.popPose();
    }
}
