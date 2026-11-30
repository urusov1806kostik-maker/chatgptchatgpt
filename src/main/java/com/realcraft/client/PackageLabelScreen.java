package com.realcraft.client;

import com.realcraft.packaging.PackageBlockEntity;
import com.realcraft.packaging.PackageInfo;
import com.realcraft.packaging.PackagePayloads;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Write a shipping label: what is inside and who it is for. The sender is the player who sticks the label on. */
public class PackageLabelScreen extends Screen {
    private final BlockPos pos;
    private EditBox label, recipient;

    public PackageLabelScreen(BlockPos pos) { super(Component.translatable("gui.realcraft.package_label")); this.pos = pos; }

    @Override
    protected void init() {
        int cx = width / 2, cy = height / 2;
        label = new EditBox(font, cx - 80, cy - 22, 160, 18, Component.translatable("gui.realcraft.package_label.text"));
        label.setMaxLength(PackageInfo.MAX_LABEL);
        recipient = new EditBox(font, cx - 80, cy + 12, 160, 18, Component.translatable("gui.realcraft.package_label.to"));
        recipient.setMaxLength(PackageInfo.MAX_NAME);
        if (minecraft != null && minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof PackageBlockEntity be) {
            label.setValue(be.label());
            recipient.setValue(be.recipient());
            if (be.label().isEmpty() && !be.isEmpty()) label.setValue(PackageBlockEntity.summary(be.contents()).get(0).getHoverName().getString());
        }
        addRenderableWidget(label);
        addRenderableWidget(recipient);
        setInitialFocus(label);
        addRenderableWidget(Button.builder(Component.translatable("gui.realcraft.package_label.stick"), b -> {
            PacketDistributor.sendToServer(new PackagePayloads.Label(pos, label.getValue(), recipient.getValue()));
            onClose();
        }).bounds(cx - 50, cy + 40, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 96, cy - 56, cx + 96, cy + 68, 0xE0EFE4C8);
        g.fill(cx - 96, cy - 56, cx + 96, cy - 54, 0xFF9A7A4A);
        g.drawCenteredString(font, getTitle(), cx, cy - 48, 0xFFFFFF);
        g.drawString(font, Component.translatable("gui.realcraft.package_label.text"), cx - 80, cy - 34, 0x3A2A10, false);
        g.drawString(font, Component.translatable("gui.realcraft.package_label.to"), cx - 80, cy, 0x3A2A10, false);
        if (minecraft != null && minecraft.player != null)
            g.drawString(font, Component.translatable("gui.realcraft.package_label.from", minecraft.player.getGameProfile().getName()), cx - 80, cy + 32 + 26, 0x6A5030, false);
        label.render(g, mx, my, pt);
        recipient.render(g, mx, my, pt);
        for (var w : children()) if (w instanceof Button b) b.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
