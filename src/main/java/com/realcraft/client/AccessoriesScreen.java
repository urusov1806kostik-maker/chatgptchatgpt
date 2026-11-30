package com.realcraft.client;

import com.realcraft.accessory.AccessoriesMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Belt / pouch / jewellery slots above the player inventory (vanilla container look). */
public class AccessoriesScreen extends AbstractContainerScreen<AccessoriesMenu> {
    private static final ResourceLocation BG = ResourceLocation.withDefaultNamespace("textures/gui/container/dispenser.png");
    private static final String[] LABELS = {"belt", "tool", "tool", "tool", "tool", "tool", "tool", "pouch", "ring", "ring", "bracelet", "neck", "brooch", "crown"};

    public AccessoriesScreen(AccessoriesMenu m, Inventory inv, Component title) {
        super(m, inv, title);
        imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(BG, x, y + 70, 0, 70, imageWidth, 96);
        g.fill(x, y, x + imageWidth, y + 72, 0xFFC6C6C6);
        g.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + 72, 0xFFFFFFFF);
        g.fill(x + imageWidth - 1, y, x + imageWidth, y + 72, 0xFF555555);
        for (int[] p : AccessoriesMenu.POS) {
            g.fill(x + p[0] - 1, y + p[1] - 1, x + p[0] + 17, y + p[1] + 17, 0xFF8B8B8B);
            g.fill(x + p[0] - 1, y + p[1] - 1, x + p[0] + 17, y + p[1], 0xFF373737);
            g.fill(x + p[0] - 1, y + p[1] - 1, x + p[0], y + p[1] + 17, 0xFF373737);
            g.fill(x + p[0], y + p[1] + 16, x + p[0] + 17, y + p[1] + 17, 0xFFFFFFFF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 6, 0x404040, false);
        g.drawString(font, Component.translatable("gui.realcraft.jewelry"), 62, 40, 0x404040, false);
        g.drawString(font, playerInventoryTitle, 8, 73, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        for (int i = 0; i < AccessoriesMenu.POS.length; i++) {
            int[] p = AccessoriesMenu.POS[i];
            if (mx >= leftPos + p[0] && mx < leftPos + p[0] + 16 && my >= topPos + p[1] && my < topPos + p[1] + 16 && !menu.getSlot(i).hasItem())
                g.renderTooltip(font, Component.translatable("slot.realcraft." + LABELS[i]), mx, my);
        }
        renderTooltip(g, mx, my);
    }
}
