package com.realcraft.client;

import com.realcraft.data.Engraving;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Tooltip picture of an engraving (16×16 pixels shown at 2×) under its text. */
public record EngravingTooltip(Engraving e) implements TooltipComponent {
    public record Client(Engraving e) implements ClientTooltipComponent {
        public Client(EngravingTooltip t) { this(t.e()); }
        @Override public int getHeight() { return e.text().isEmpty() ? 36 : 46; }
        @Override public int getWidth(Font f) { return Math.max(34, f.width("“" + e.text() + "”")); }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics g) {
            int oy = y;
            if (!e.text().isEmpty()) { g.drawString(font, "“" + e.text() + "”", x, y, 0xE0C080, false); oy += 10; }
            g.fill(x, oy, x + 34, oy + 34, 0xFF6A5030);
            for (int py = 0; py < 16; py++) for (int px = 0; px < 16; px++) {
                int c = e.pixel(px, py) ? 0xFF2A1A0C : 0xFFC8A870;
                g.fill(x + 1 + px * 2, oy + 1 + py * 2, x + 3 + px * 2, oy + 3 + py * 2, c);
            }
        }
    }
}
