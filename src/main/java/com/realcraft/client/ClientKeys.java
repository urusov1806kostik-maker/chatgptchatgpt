package com.realcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.realcraft.RealCraft;
import com.realcraft.network.Payloads;
import com.realcraft.station.StationBlockEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = RealCraft.MODID, value = Dist.CLIENT)
public final class ClientKeys {
    public static final String CAT = "key.categories.realcraft";
    public static final KeyMapping ACCESSORIES = new KeyMapping("key.realcraft.accessories", KeyConflictContext.IN_GAME, net.neoforged.neoforge.client.settings.KeyModifier.ALT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CAT);
    public static final KeyMapping RADIAL = new KeyMapping("key.realcraft.radial", KeyConflictContext.IN_GAME, net.neoforged.neoforge.client.settings.KeyModifier.ALT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CAT);
    public static final KeyMapping HOLD = new KeyMapping("key.realcraft.hold", KeyConflictContext.IN_GAME, net.neoforged.neoforge.client.settings.KeyModifier.ALT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CAT);

    private ClientKeys() {}

    /** True while the local player holds a workpiece for someone else (drives the two-hand animation). */
    public static boolean holding;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) { holding = false; return; }
        while (ACCESSORIES.consumeClick()) PacketDistributor.sendToServer(new Payloads.OpenAccessories());
        while (RADIAL.consumeClick()) mc.setScreen(new RadialMenuScreen());
        holding = false;
        if (HOLD.isDown() && mc.hitResult instanceof BlockHitResult bh && mc.hitResult.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(bh.getBlockPos()) instanceof StationBlockEntity be && !be.nonEmptyStacks().isEmpty()) {
            holding = true;
            if (mc.player.tickCount % 5 == 0) PacketDistributor.sendToServer(new Payloads.HoldStation(bh.getBlockPos()));
        }
    }
}
