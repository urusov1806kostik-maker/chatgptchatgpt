package com.realcraft.client;

import com.realcraft.accessory.PouchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class PouchScreen extends AbstractContainerScreen<PouchMenu> {
    private static final ResourceLocation BG = ResourceLocation.withDefaultNamespace("textures/gui/container/dispenser.png");

    public PouchScreen(PouchMenu m, Inventory inv, Component title) { super(m, inv, title); }

    @Override protected void renderBg(GuiGraphics g, float pt, int mx, int my) { g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight); }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) { super.render(g, mx, my, pt); renderTooltip(g, mx, my); }
}
