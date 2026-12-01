package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realcraft.RealCraft;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Packages riding on boats and minecarts: the client keeps what each vehicle carries and draws it on board. */
@EventBusSubscriber(modid = RealCraft.MODID, value = Dist.CLIENT)
public final class CargoClient {
    private static final Int2ObjectOpenHashMap<ItemStack> CARGO = new Int2ObjectOpenHashMap<>();

    private CargoClient() {}

    public static void set(int id, ItemStack s) {
        if (s.isEmpty()) CARGO.remove(id); else CARGO.put(id, s);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { CARGO.clear(); }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || CARGO.isEmpty() || !com.realcraft.RCConfig.EXTRA_RENDERING.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        var it = CARGO.int2ObjectEntrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            Entity v = mc.level.getEntity(en.getIntKey());
            if (v == null) { if (mc.level.getGameTime() % 200 == 0) it.remove(); continue; }
            Vec3 p = v.getPosition(pt);
            float yaw = Mth.rotLerp(pt, v.yRotO, v.getYRot());
            ps.pushPose();
            ps.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            int light = LevelRenderer.getLightColor(mc.level, v.blockPosition().above());
            if (v instanceof Boat) {
                // the rear seat, as the second passenger would sit
                Vec3 off = new Vec3(-0.6, 0, 0).yRot(-yaw * Mth.DEG_TO_RAD - Mth.HALF_PI);
                ps.translate(off.x, 0.3 + Mth.sin((v.tickCount + pt) * 0.15f) * 0.01f, off.z);
                ps.mulPose(Axis.YP.rotationDegrees(-yaw));
                ps.scale(0.7f, 0.7f, 0.7f);
            } else {
                ps.translate(0, 0.3, 0);
                ps.mulPose(Axis.YP.rotationDegrees(-yaw));
                ps.scale(0.75f, 0.75f, 0.75f);
            }
            ps.translate(-0.5, 0, -0.5);
            PackageRenderer.drawItem(en.getValue(), ps, buf, light);
            ps.popPose();
        }
        // no endBatch here: flushing the shared buffer mid-frame breaks shaders and other mods; the level renderer flushes it
    }
}
