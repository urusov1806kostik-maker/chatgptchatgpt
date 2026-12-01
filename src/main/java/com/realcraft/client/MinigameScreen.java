package com.realcraft.client;

import com.mojang.math.Axis;
import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.item.TongsItem;
import com.realcraft.network.Payloads;
import com.realcraft.station.StationBlockEntity;
import com.realcraft.item.Tools;
import com.realcraft.station.WorkAction;
import com.realcraft.station.WorkPlan;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Skill mini-games for tool work on a station (LMB with the tool):
 * <ul>
 * <li>AIM — chopping, splitting, chiselling, carving, drilling: the tool follows the mouse but sways; put the blade on
 *     the centre of the log and click.</li>
 * <li>TIMING — hammering, joining, assembling: a marker runs along a bar; strike while it is in the green zone.</li>
 * <li>STROKE — sawing, planing, cutting, sewing, rolling, grinding: move the mouse to keep the tool on the moving guide.</li>
 * </ul>
 * Each stroke is sent to the server with its accuracy; the server applies the work (accurate strokes count twice,
 * misses a quarter) and counts accurate hits towards the item's quality.
 */
public class MinigameScreen extends Screen {
    public enum Mode { AIM, TIMING, STROKE }

    public static Mode modeFor(WorkAction a) {
        return switch (a) {
            case CHOP, SPLIT, CHISEL, CARVE, DRILL, KNAP, CRUSH -> Mode.AIM;
            case HAMMER, JOIN, ASSEMBLE, PRESS, BIND -> Mode.TIMING;
            case SAW, PLANE, CUT, SEW, ROLL, POLISH, GRIND, MILL, SPIN, WEAVE, PAINT, SHAPE, MIX, KNEAD -> Mode.STROKE;
            default -> null;
        };
    }

    private record Chip(float x, float y, float vx, float vy, int color, int born) {}

    private final BlockPos pos;
    private final Mode mode;
    private final WorkAction action;
    private final float steadiness;          // better tools sway less and give a wider green zone
    private final int startOutput;
    private final ItemStack tool;
    private final Random rnd = new Random();
    private int tick, mx, my;
    // feedback
    private Component feedback = Component.empty();
    private int feedbackColor, feedbackTick = -100, combo, best;
    private int swing = -1, lastStroke = -100;
    private final List<Chip> chips = new ArrayList<>();
    // timing
    private float marker, markerO, markerSpeed = 0.045f, markerDir = 1;
    // stroke
    private float guide, guideO, accSum;
    private int accN, guideDir = 1;
    private int doneTick = -1;

    public MinigameScreen(BlockPos pos, Mode mode, WorkAction action, ItemStack tool, int startOutput) {
        super(Component.translatable("minigame.realcraft.title"));
        this.pos = pos;
        this.mode = mode;
        this.action = action;
        this.steadiness = Mth.clamp(Tools.efficiency(tool), 0.6f, 2.4f);
        this.startOutput = startOutput;
        this.tool = tool.copy();
    }

    /** LMB with a matching tool on a station opens the mini-game instead of a plain strike. */
    @EventBusSubscriber(modid = RealCraft.MODID, value = Dist.CLIENT)
    public static final class Trigger {
        private Trigger() {}

        @SubscribeEvent
        public static void attack(InputEvent.InteractionKeyMappingTriggered e) {
            Minecraft mc = Minecraft.getInstance();
            if (!e.isAttack() || mc.screen != null || mc.player == null || !RCConfig.MINIGAMES.get()) return;
            if (!(mc.hitResult instanceof BlockHitResult bh) || mc.hitResult.getType() != HitResult.Type.BLOCK) return;
            if (!(mc.level.getBlockEntity(bh.getBlockPos()) instanceof StationBlockEntity be)) return;
            ItemStack held = mc.player.getMainHandItem();
            if (mc.player.isShiftKeyDown() || held.isEmpty() || held.getItem() instanceof TongsItem || be.isEmpty()) return;
            WorkPlan plan = be.currentPlan();
            if (plan == null || plan.tool() == null || !plan.toolMatches(held)) return;
            Mode m = modeFor(plan.action());
            if (m == null) return;
            e.setCanceled(true);
            e.setSwingHand(false);
            mc.setScreen(new MinigameScreen(bh.getBlockPos(), m, plan.action(), held, be.getOutput().getCount()));
        }
    }

    @Override
    protected void init() {
        if (mode != Mode.TIMING) GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
        mx = width / 2;
        my = height / 2;
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        super.removed();
    }

    @Override public boolean isPauseScreen() { return false; }

    // ------------------------------------------------------------------------------------------ logic

    private StationBlockEntity station() {
        return minecraft != null && minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof StationBlockEntity be ? be : null;
    }

    @Override
    public void tick() {
        tick++;
        StationBlockEntity be = station();
        if (be == null || minecraft.player == null || minecraft.player.distanceToSqr(pos.getCenter()) > 36) { onClose(); return; }
        if (doneTick < 0 && be.getOutput().getCount() > startOutput) {
            doneTick = tick;
            say(Component.translatable("minigame.realcraft.done"), 0x7CFF7C);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.4f, 0.5f));
        }
        if (doneTick >= 0 && tick - doneTick > 25) { onClose(); return; }
        if (doneTick < 0 && be.currentPlan() == null) { onClose(); return; }
        if (swing >= 0 && ++swing > 8) swing = -1;
        chips.removeIf(c -> tick - c.born > 18);
        if (mode == Mode.TIMING) {
            markerO = marker;
            marker += markerDir * markerSpeed;
            if (marker > 1) { marker = 1; markerDir = -1; }
            if (marker < -1) { marker = -1; markerDir = 1; }
        } else if (mode == Mode.STROKE && doneTick < 0) {
            guideO = guide;
            guide = Mth.sin(tick * 0.085f);
            int dir = guide >= guideO ? 1 : -1;
            float cursor = Mth.clamp((mx - width / 2f) / 110f, -1, 1);
            accSum += Mth.clamp(1 - Math.abs(cursor - guide) * 1.7f, 0, 1);
            accN++;
            if (dir != guideDir && accN > 8) {
                stroke(accSum / accN);
                accSum = 0;
                accN = 0;
            }
            guideDir = dir;
        }
    }

    private void stroke(float acc) {
        if (doneTick >= 0 || tick - lastStroke < 6) return;
        lastStroke = tick;
        PacketDistributor.sendToServer(new Payloads.MinigameStroke(pos, acc));
        if (acc >= 0.9f) { combo++; say(Component.translatable("minigame.realcraft.perfect"), 0x7CFF7C); }
        else if (acc >= 0.7f) { combo++; say(Component.translatable("minigame.realcraft.good"), 0xFFE070); }
        else if (acc >= 0.35f) { combo = 0; say(Component.translatable("minigame.realcraft.ok"), 0xFFA040); }
        else { combo = 0; say(Component.translatable("minigame.realcraft.miss"), 0xFF5050); }
        best = Math.max(best, combo);
        float pitch = 0.8f + acc * 0.8f;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(acc >= 0.9f ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.WOOD_HIT, pitch, 0.4f));
        if (mode == Mode.TIMING) markerSpeed = Mth.clamp(0.045f + combo * 0.004f, 0.045f, 0.085f);
    }

    private void say(Component c, int color) { feedback = c; feedbackColor = color; feedbackTick = tick; }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return super.mouseClicked(x, y, button);
        strike();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE) { strike(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    private void strike() {
        if (doneTick >= 0) return;
        if (mode == Mode.AIM) {
            if (swing >= 0) return;
            float[] tip = tip();
            float d = Mth.sqrt((tip[0] - width / 2f) * (tip[0] - width / 2f) + (tip[1] - logY()) * (tip[1] - logY()));
            float acc = Mth.clamp(1 - Math.max(0, d - 4) / 44f, 0, 1);
            swing = 0;
            for (int i = 0; i < 10; i++)
                chips.add(new Chip(tip[0], tip[1], (rnd.nextFloat() - 0.5f) * 7, -rnd.nextFloat() * 6 - 1, rnd.nextBoolean() ? 0xFF8A6238 : 0xFFC8A070, tick));
            stroke(acc);
        } else if (mode == Mode.TIMING) {
            float acc = Mth.clamp(1 - Math.max(0, Math.abs(marker) - zone() * 0.35f) / (1 - zone() * 0.35f) * 1.2f, 0, 1);
            if (Math.abs(marker) <= zone()) acc = Math.max(acc, 0.75f + 0.25f * (1 - Math.abs(marker) / zone()));
            swing = 0;
            stroke(acc);
        }
    }

    /** Half width of the green zone on the timing bar. */
    private float zone() { return 0.09f + 0.05f * steadiness; }

    private float sway() { return 26f / steadiness; }

    private float logY() { return height / 2f + 6; }

    /** Where the blade actually is: the mouse plus the hand's sway. */
    private float[] tip() {
        float t = tick;
        float a = sway();
        float sx = a * (Mth.sin(t * 0.071f) * 0.6f + Mth.sin(t * 0.173f + 1.3f) * 0.4f);
        float sy = a * (Mth.cos(t * 0.063f) * 0.6f + Mth.sin(t * 0.191f + 0.4f) * 0.4f);
        return new float[]{mx + sx, my + sy};
    }

    @Override
    public void mouseMoved(double x, double y) { mx = (int) x; my = (int) y; }

    // ------------------------------------------------------------------------------------------ drawing

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float pt) {
        g.fill(0, 0, width, height, 0x50000000);   // keep the station visible behind: no blur
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        mx = mouseX;
        my = mouseY;
        super.render(g, mouseX, mouseY, pt);
        StationBlockEntity be = station();
        if (be == null) return;
        int cx = width / 2;
        WorkPlan plan = be.currentPlan();
        // header: what is being made, progress, combo
        ItemStack result = plan != null ? plan.result() : be.getOutput();
        g.drawCenteredString(font, Component.translatable("minigame.realcraft." + mode.name().toLowerCase()), cx, 14, 0xFFE8C890);
        if (!result.isEmpty()) {
            g.renderItem(result, cx - 60, 28);
            g.drawString(font, result.getHoverName(), cx - 40, 32, 0xFFFFFF, true);
        }
        float prog = plan == null ? 1f : Mth.clamp(be.getProgress() / Math.max(0.01f, plan.work()), 0, 1);
        g.fill(cx - 80, 48, cx + 80, 54, 0xFF2A1E12);
        g.fill(cx - 79, 49, cx - 79 + (int) (158 * prog), 53, 0xFF6FCF4A);
        if (combo > 1) g.drawCenteredString(font, Component.translatable("minigame.realcraft.combo", combo), cx, 58, 0xFFFFD060);

        switch (mode) {
            case AIM -> drawAim(g, be, pt);
            case TIMING -> drawTiming(g, be, pt);
            case STROKE -> drawStroke(g, pt);
        }
        // feedback text pops and fades
        float age = tick - feedbackTick + pt;
        if (age < 20) {
            float s = 1.6f + Math.max(0, 0.6f - age * 0.08f);
            g.pose().pushPose();
            g.pose().translate(cx, height / 2f - 78, 300);
            g.pose().scale(s, s, 1);
            int alpha = (int) (255 * Mth.clamp(1 - (age - 12) / 8f, 0, 1));
            g.drawCenteredString(font, feedback, 0, 0, (alpha << 24) | feedbackColor);
            g.pose().popPose();
        }
        g.drawCenteredString(font, Component.translatable("minigame.realcraft.hint." + mode.name().toLowerCase()).withStyle(ChatFormatting.GRAY), cx, height - 22, 0xFFFFFF);
    }

    private TextureAtlasSprite logSprite(StationBlockEntity be) {
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        for (ItemStack s : be.nonEmptyStacks()) {
            if (s.getItem() instanceof BlockItem bi) {
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(bi.getBlock());
                String p = id.getPath();
                if (p.endsWith("_log") || p.endsWith("_stem") || p.endsWith("_wood")) {
                    String base = p.endsWith("_wood") ? p.substring(0, p.length() - 5) + "_log" : p;
                    return atlas.apply(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "block/" + base.replace("stripped_", "stripped_") + "_top"));
                }
                return Minecraft.getInstance().getBlockRenderer().getBlockModel(bi.getBlock().defaultBlockState())
                        .getParticleIcon(net.neoforged.neoforge.client.model.data.ModelData.EMPTY);
            }
        }
        return atlas.apply(ResourceLocation.withDefaultNamespace("block/oak_log_top"));
    }

    private void drawAim(GuiGraphics g, StationBlockEntity be, float pt) {
        int cx = width / 2, cy = (int) logY(), r = 56;
        float shake = swing >= 0 && swing < 4 ? (4 - swing) * 0.8f : 0;
        int ox = (int) ((rnd.nextFloat() - 0.5f) * shake), oy = (int) ((rnd.nextFloat() - 0.5f) * shake);
        // the end of the log (or the stone / workpiece) seen from above
        g.fill(cx - r - 3 + ox, cy - r - 3 + oy, cx + r + 3 + ox, cy + r + 3 + oy, 0xFF3A2814);
        g.blit(cx - r + ox, cy - r + oy, 0, r * 2, r * 2, logSprite(be));
        // target rings
        ring(g, cx + ox, cy + oy, 44, 0x90FFFFFF);
        ring(g, cx + ox, cy + oy, 26, 0xC0FFE070);
        ring(g, cx + ox, cy + oy, 10, 0xFF7CFF7C);
        g.fill(cx - 1 + ox, cy - 1 + oy, cx + 1 + ox, cy + 1 + oy, 0xFFFF4040);
        // chips flying off
        for (Chip c : chips) {
            float a = tick - c.born + pt;
            int x = (int) (c.x + c.vx * a), y = (int) (c.y + c.vy * a + 0.35f * a * a);
            g.fill(x, y, x + 3, y + 2, c.color);
        }
        // the tool, swaying with the hand; its edge is the red dot
        float[] tip = tip();
        float pull = swing < 0 ? 0 : swing < 3 ? -25 * swing / 3f : swing < 5 ? 40 : 40 - (swing - 5) * 12;
        g.fill((int) tip[0] - 2, (int) tip[1] - 2, (int) tip[0] + 2, (int) tip[1] + 2, 0xC0FF3030);
        g.pose().pushPose();
        g.pose().translate(tip[0], tip[1], 250);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-20 + pull));
        g.pose().scale(4f, 4f, 1f);
        g.renderItem(tool, -13, -14);
        g.pose().popPose();
    }

    private void drawTiming(GuiGraphics g, StationBlockEntity be, float pt) {
        int cx = width / 2, cy = height / 2 + 30, w = 220;
        // workpiece on the anvil, glowing if hot
        ItemStack piece = be.nonEmptyStacks().isEmpty() ? ItemStack.EMPTY : be.nonEmptyStacks().get(0);
        float hit = swing >= 0 && swing < 3 ? 1 - swing / 3f : 0;
        g.pose().pushPose();
        g.pose().translate(cx, cy - 46, 0);
        g.pose().scale(4f, 4f * (1 - hit * 0.15f), 1f);
        g.renderItem(piece, -8, -8);
        g.pose().popPose();
        // bar: red ends, yellow, green centre
        g.fill(cx - w / 2 - 2, cy - 2, cx + w / 2 + 2, cy + 16, 0xFF20140A);
        g.fill(cx - w / 2, cy, cx + w / 2, cy + 14, 0xFFB03A2A);
        int yz = (int) (w / 2f * Math.min(1f, zone() * 2.6f));
        g.fill(cx - yz, cy, cx + yz, cy + 14, 0xFFE0B040);
        int gz = (int) (w / 2f * zone());
        g.fill(cx - gz, cy, cx + gz, cy + 14, 0xFF4CC048);
        g.fill(cx - 1, cy - 3, cx + 1, cy + 17, 0xFFFFFFFF);
        float m = Mth.lerp(pt, markerO, marker);
        int x = (int) (cx + m * w / 2f);
        g.fill(x - 2, cy - 6, x + 2, cy + 20, 0xFF101010);
        g.fill(x - 1, cy - 5, x + 1, cy + 19, 0xFFFFF4D0);
        // the hammer above the marker drops on a strike
        float drop = swing < 0 ? 0 : swing < 3 ? swing / 3f : Math.max(0, 1 - (swing - 3) / 5f);
        g.pose().pushPose();
        g.pose().translate(x, cy - 30 + drop * 14, 250);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-30 + drop * 55));
        g.pose().scale(2.6f, 2.6f, 1f);
        g.renderItem(tool, -8, -12);
        g.pose().popPose();
    }

    private void drawStroke(GuiGraphics g, float pt) {
        int cx = width / 2, cy = height / 2 + 10, half = 110;
        // the board / cloth being worked, with the guide sliding along it
        g.fill(cx - half - 24, cy - 26, cx + half + 24, cy + 26, 0xFF5A3C20);
        g.fill(cx - half - 22, cy - 24, cx + half + 22, cy + 24, 0xFFB08850);
        for (int i = -half; i <= half; i += 22) g.fill(cx + i, cy - 24, cx + i + 1, cy + 24, 0x30000000);
        float gd = Mth.lerp(pt, guideO, guide);
        int gx = (int) (cx + gd * half);
        g.fill(gx - 12, cy - 30, gx + 12, cy + 30, 0x5040FF40);
        g.fill(gx - 1, cy - 30, gx + 1, cy + 30, 0xC060FF60);
        int tx = Mth.clamp(mx, cx - half, cx + half);
        float acc = accN == 0 ? 1 : accSum / accN;
        int col = acc >= 0.9f ? 0xFF7CFF7C : acc >= 0.7f ? 0xFFFFE070 : acc >= 0.35f ? 0xFFFFA040 : 0xFFFF5050;
        g.fill(cx - half, cy + 36, cx - half + (int) (2 * half * acc), cy + 40, col);
        g.pose().pushPose();
        g.pose().translate(tx, cy, 250);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-45 + Mth.sin(tick * 0.8f) * 3));
        g.pose().scale(3.2f, 3.2f, 1f);
        g.renderItem(tool, -8, -8);
        g.pose().popPose();
    }

    private static void ring(GuiGraphics g, int cx, int cy, int r, int color) {
        int n = Math.max(24, r * 3);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }
}
