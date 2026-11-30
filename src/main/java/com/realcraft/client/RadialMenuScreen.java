package com.realcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.realcraft.accessory.Accessories;
import com.realcraft.network.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Hold the belt key: the six belt tools appear in a ring; point at one and release the key to take it in hand. */
public class RadialMenuScreen extends Screen {
    private int hovered = -1;

    public RadialMenuScreen() { super(Component.translatable("gui.realcraft.radial")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        Accessories a = Accessories.get(p);
        int cx = width / 2, cy = height / 2;
        double ang = Math.atan2(my - cy, mx - cx);
        double dist = Math.hypot(mx - cx, my - cy);
        hovered = dist < 18 ? -1 : (int) Math.floorMod(Math.round((ang + Math.PI / 2) / (Math.PI * 2 / Accessories.TOOLS)), Accessories.TOOLS);
        for (int i = 0; i < Accessories.TOOLS; i++) {
            double a0 = -Math.PI / 2 + i * Math.PI * 2 / Accessories.TOOLS;
            int x = (int) (cx + Math.cos(a0) * 60), y = (int) (cy + Math.sin(a0) * 60);
            boolean h = i == hovered;
            g.fill(x - 14, y - 14, x + 14, y + 14, h ? 0xC0E0B060 : 0x90201810);
            g.fill(x - 13, y - 13, x + 13, y + 13, h ? 0xC0604020 : 0x90302418);
            ItemStack s = a.get(Accessories.TOOL0 + i);
            g.pose().pushPose();
            g.pose().translate(x - 12, y - 12, 0);
            g.pose().scale(1.5f, 1.5f, 1);
            g.renderItem(s, 0, 0);
            g.pose().popPose();
            if (h && !s.isEmpty()) g.drawCenteredString(font, s.getHoverName(), cx, cy + 82, 0xFFFFFF);
        }
        g.fill(cx - 3, cy - 3, cx + 3, cy + 3, 0xFFE0B060);
        if (!a.hasBelt()) g.drawCenteredString(font, Component.translatable("message.realcraft.no_belt"), cx, cy - 90, 0xFF8080);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (ClientKeys.RADIAL.matches(key, scan)) { choose(); return true; }
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) { choose(); return true; }

    @Override
    public void tick() {
        long w = Minecraft.getInstance().getWindow().getWindow();
        if (ClientKeys.RADIAL.getKey().getType() == InputConstants.Type.KEYSYM && !InputConstants.isKeyDown(w, ClientKeys.RADIAL.getKey().getValue())) choose();
    }

    private void choose() {
        if (hovered >= 0) PacketDistributor.sendToServer(new Payloads.SelectBeltTool(hovered));
        hovered = -1;
        onClose();
    }
}
