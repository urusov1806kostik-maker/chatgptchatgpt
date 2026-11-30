package com.realcraft.client;

import com.realcraft.network.Payloads;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

/** Give a blueprint a title and sign it with your name. */
public class BlueprintSignScreen extends Screen {
    private final InteractionHand hand;
    private EditBox title;

    public BlueprintSignScreen(InteractionHand hand) { super(Component.translatable("gui.realcraft.sign_blueprint")); this.hand = hand; }

    @Override
    protected void init() {
        title = new EditBox(font, width / 2 - 80, height / 2 - 10, 160, 18, Component.translatable("gui.realcraft.title"));
        title.setMaxLength(32);
        addRenderableWidget(title);
        setInitialFocus(title);
        addRenderableWidget(Button.builder(Component.translatable("gui.realcraft.sign"), b -> {
            PacketDistributor.sendToServer(new Payloads.SignBlueprint(title.getValue(), hand == InteractionHand.OFF_HAND));
            onClose();
        }).bounds(width / 2 - 40, height / 2 + 16, 80, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.fill(width / 2 - 92, height / 2 - 40, width / 2 + 92, height / 2 + 44, 0xC0102040);
        g.drawCenteredString(font, getTitle(), width / 2, height / 2 - 32, 0xA0D0FF);
        title.render(g, mx, my, pt);
        for (var w : children()) if (w instanceof Button b) b.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
