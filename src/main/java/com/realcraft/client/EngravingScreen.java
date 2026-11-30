package com.realcraft.client;

import com.realcraft.data.Engraving;
import com.realcraft.network.Payloads;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Small pixel editor (16×16, one bit per pixel) plus a name line. Presets give symbols, simple patterns and coats of arms.
 * LMB draws, RMB erases. The design is sent to the jeweller's table and engraved with the engraver.
 */
public class EngravingScreen extends Screen {
    private static final int CELL = 9;
    private final BlockPos pos;
    private final boolean[] px = new boolean[256];
    private EditBox text;
    private int gx, gy;

    public EngravingScreen(BlockPos pos) { super(Component.translatable("gui.realcraft.engraving")); this.pos = pos; }

    static final String[][] PRESETS = {
            {"crown", "................", "................", "................", "..#....##....#..", "..##..####..##..", "..############..", "..############..",
                    "..#..#....#..#..", "..############..", "..############..", "................", "................", "................", "................", "................", "................"},
            {"star", "................", ".......##.......", ".......##.......", "......####......", "..############..", "...##########...", ".....######.....",
                    "....###..###....", "...###....###...", "...##......##...", "................", "................", "................", "................", "................", "................"},
            {"anvil", "................", "................", "................", "..############..", ".#############..", "..###########...", ".....#####......",
                    "......###.......", ".....#####......", "....#######.....", "....#######.....", "................", "................", "................", "................", "................"},
            {"shield", "................", "..############..", "..#####..#####..", "..#####..#####..", "..##........##..", "..#####..#####..", "..#####..#####..",
                    "...####..####...", "...####..####...", "....###..###....", ".....##..##.....", "......####......", ".......##.......", "................", "................", "................"},
            {"heart", "................", "................", "...###....###...", "..#####..#####..", "..############..", "..############..", "...##########...",
                    "....########....", ".....######.....", "......####......", ".......##.......", "................", "................", "................", "................", "................"}
    };

    @Override
    protected void init() {
        gx = width / 2 - 8 * CELL - 50;
        gy = height / 2 - 8 * CELL;
        text = new EditBox(font, gx + 16 * CELL + 12, gy, 120, 16, Component.translatable("gui.realcraft.text"));
        text.setMaxLength(Engraving.MAX_TEXT);
        addRenderableWidget(text);
        int y = gy + 22;
        for (String[] p : PRESETS) {
            addRenderableWidget(Button.builder(Component.translatable("engraving.realcraft." + p[0]), b -> load(p)).bounds(gx + 16 * CELL + 12, y, 58, 18).build());
            y += 20;
        }
        int y2 = gy + 22;
        addRenderableWidget(Button.builder(Component.translatable("engraving.realcraft.border"), b -> pattern(0)).bounds(gx + 16 * CELL + 74, y2, 58, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("engraving.realcraft.stripes"), b -> pattern(1)).bounds(gx + 16 * CELL + 74, y2 + 20, 58, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("engraving.realcraft.checker"), b -> pattern(2)).bounds(gx + 16 * CELL + 74, y2 + 40, 58, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("engraving.realcraft.clear"), b -> pattern(3)).bounds(gx + 16 * CELL + 74, y2 + 60, 58, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.realcraft.engrave"), b -> {
            PacketDistributor.sendToServer(new Payloads.Engrave(pos, Engraving.of(text.getValue(), px)));
            onClose();
        }).bounds(gx + 16 * CELL + 12, gy + 16 * CELL - 18, 120, 18).build());
    }

    void load(String[] p) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[y * 16 + x] = p[y + 1].charAt(x) == '#';
    }

    void pattern(int k) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int i = y * 16 + x;
            px[i] = switch (k) {
                case 0 -> px[i] || x == 0 || y == 0 || x == 15 || y == 15;
                case 1 -> y % 3 == 0;
                case 2 -> (x / 2 + y / 2) % 2 == 0;
                default -> false;
            };
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (paint(mx, my, button)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (paint(mx, my, button)) return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    private boolean paint(double mx, double my, int button) {
        int x = (int) ((mx - gx) / CELL), y = (int) ((my - gy) / CELL);
        if (mx < gx || my < gy || x >= 16 || y >= 16) return false;
        px[y * 16 + x] = button == 0;
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.fill(gx - 6, gy - 20, gx + 16 * CELL + 140, gy + 16 * CELL + 6, 0xE0302418);
        g.drawString(font, getTitle(), gx, gy - 14, 0xFFE0B060, false);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean on = px[y * 16 + x];
            g.fill(gx + x * CELL, gy + y * CELL, gx + x * CELL + CELL - 1, gy + y * CELL + CELL - 1, on ? 0xFF3A2A18 : 0xFFD8C090);
        }
        for (var w : children()) if (w instanceof net.minecraft.client.gui.components.Renderable r) r.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
