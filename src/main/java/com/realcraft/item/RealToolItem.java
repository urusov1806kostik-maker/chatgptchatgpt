package com.realcraft.item;

import com.realcraft.station.StationBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A craftsman tool. Impact tools (hammer, chisel) work on every strike (LMB / RMB),
 * continuous tools (saw, plane, drill, knife...) work while RMB is held on a station.
 */
public class RealToolItem extends Item {
    public final ToolKind kind;
    public final float efficiency;
    public static final int STROKE_INTERVAL = 5;

    public RealToolItem(Properties props, ToolKind kind, float efficiency) {
        super(props);
        this.kind = kind;
        this.efficiency = efficiency;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return kind.continuous ? 72000 : 0; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return kind.continuous ? UseAnim.BRUSH : UseAnim.NONE; }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(entity instanceof Player player)) return;
        int elapsed = getUseDuration(stack, entity) - remaining;
        if (elapsed % STROKE_INTERVAL != 0) return;
        BlockHitResult hit = targetedBlock(player);
        StationBlockEntity be = hit == null ? null : level.getBlockEntity(hit.getBlockPos()) instanceof StationBlockEntity s ? s : null;
        if (be == null && kind == ToolKind.PAINT_BRUSH && hit != null) {
            // painting blocks, doors, furniture and vases in the world
            if (!level.isClientSide && !com.realcraft.paint.Painting.stroke((net.minecraft.server.level.ServerLevel) level, hit.getBlockPos(), player)) player.releaseUsingItem();
            return;
        }
        if (be == null) { player.releaseUsingItem(); return; }
        if (!level.isClientSide) {
            if (!be.applyWork(player, stack, 1f, true)) player.releaseUsingItem();
        }
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
        Player p = ctx.getPlayer();
        if (kind == ToolKind.PAINT_BRUSH && p != null && p.getOffhandItem().getItem() instanceof PaintPotItem
                && !(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof StationBlockEntity)
                && (ctx.getLevel().isClientSide || com.realcraft.paint.Painting.paintable(ctx.getLevel().getBlockState(ctx.getClickedPos()),
                (net.minecraft.server.level.ServerLevel) ctx.getLevel(), ctx.getClickedPos()))) {
            p.startUsingItem(ctx.getHand());
            return net.minecraft.world.InteractionResult.CONSUME;
        }
        return super.useOn(ctx);
    }

    public static BlockHitResult targetedBlock(Player player) {
        double reach = player.blockInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1f).scale(reach));
        BlockHitResult r = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return r.getType() == HitResult.Type.BLOCK ? r : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.realcraft.tool." + kind.name().toLowerCase()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.realcraft.efficiency", String.format("%.1f", efficiency)).withStyle(ChatFormatting.DARK_GREEN));
        tip.add(Component.translatable(kind.continuous ? "tooltip.realcraft.hold_rmb" : "tooltip.realcraft.strike").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isEnchantable(ItemStack stack) { return true; }

    @Override
    public int getEnchantmentValue() { return 10; }
}
