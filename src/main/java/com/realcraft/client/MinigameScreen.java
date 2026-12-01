package com.realcraft.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.item.Tools;
import com.realcraft.item.TongsItem;
import com.realcraft.network.Payloads;
import com.realcraft.registry.ModItems;
import com.realcraft.station.Heat;
import com.realcraft.station.StationBlockEntity;
import com.realcraft.station.WorkAction;
import com.realcraft.station.WorkPlan;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
 * Skill mini-games for tool work on a station (LMB with the tool). The workpiece, the station and the tool are drawn as
 * real 3D models; every stroke is sent to the server with its accuracy (the server applies the work — a perfect stroke
 * counts double, a miss a quarter — and accurate strokes improve the quality).
 * <ul>
 * <li>AIM — chop / split / crush: the swaying axe must hit the centre of the log.</li>
 * <li>TIMING — hammer / join / assemble / press / bind: strike while the marker is in the green zone.</li>
 * <li>STROKE — saw / plane / cut / roll: follow the moving guide with the tool.</li>
 * <li>POINTS — chisel / carve / knap / paint: hit the weak spots when their shrinking ring closes.</li>
 * <li>CIRCLE — grind / polish / spin: circle the mouse at a steady speed.</li>
 * <li>TRACE — sew / weave: put the needle on each stitch of the seam, in order.</li>
 * <li>PRESSURE — drill: hold to press, keep the pressure in the green band without overheating.</li>
 * </ul>
 */
public class MinigameScreen extends Screen {
    public enum Mode { AIM, TIMING, STROKE, POINTS, CIRCLE, TRACE, PRESSURE }

    public static Mode modeFor(WorkAction a) {
        return switch (a) {
            case CHOP, SPLIT, CRUSH -> Mode.AIM;
            case HAMMER, JOIN, ASSEMBLE, PRESS, BIND -> Mode.TIMING;
            case SAW, PLANE, CUT, ROLL -> Mode.STROKE;
            case CHISEL, CARVE, KNAP, PAINT -> Mode.POINTS;
            case GRIND, POLISH, SPIN, MILL, MIX, KNEAD -> Mode.CIRCLE;
            case SEW, WEAVE -> Mode.TRACE;
            case DRILL -> Mode.PRESSURE;
            default -> null;
        };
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

    // ------------------------------------------------------------------------------------------ state

    private record Particle(float x, float y, float vx, float vy, int color, float size, int born, int life, boolean glow, float grav) {}
    private record Floater(String text, float x, float y, int color, int born) {}
    private record Spot(float x, float y, int born, int life) {}

    private final BlockPos pos;
    private final Mode mode;
    private final WorkAction action;
    private final ItemStack tool;
    private final float steadiness;
    private final int startOutput;
    private final Random rnd = new Random();
    private int tick, mx, my;
    private final List<Particle> parts = new ArrayList<>();
    private final List<Floater> floaters = new ArrayList<>();
    private Component feedback = Component.empty();
    private int feedbackColor, feedbackTick = -100, combo, best, strokesSent, lastStroke = -100, swing = -1, doneTick = -1;
    private float accTotal, shake;
    // TIMING
    private float marker, markerO, markerSpeed = 0.04f, markerDir = 1;
    // STROKE
    private float guide, guideO, accSum;
    private int accN, guideDir = 1;
    // POINTS
    private final List<Spot> spots = new ArrayList<>();
    private final List<float[]> craters = new ArrayList<>();
    // CIRCLE
    private float angle, angleO, omega, spin, spinO;
    private boolean angleInit;
    // TRACE
    private final List<float[]> seam = new ArrayList<>();
    private final List<float[]> sewn = new ArrayList<>();
    private int stitch;
    // PRESSURE
    private boolean pressing;
    private float pressure, pressureO, hot;
    private int pressTicks;

    public MinigameScreen(BlockPos pos, Mode mode, WorkAction action, ItemStack tool, int startOutput) {
        super(Component.translatable("minigame.realcraft.title"));
        this.pos = pos;
        this.mode = mode;
        this.action = action;
        this.tool = tool.copy();
        this.steadiness = Mth.clamp(Tools.efficiency(tool), 0.6f, 2.4f);
        this.startOutput = startOutput;
    }

    @Override
    protected void init() {
        if (mode != Mode.TIMING && mode != Mode.PRESSURE)
            GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
        mx = width / 2;
        my = height / 2;
        if (mode == Mode.TRACE && seam.isEmpty()) newSeam();
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        super.removed();
    }

    @Override public boolean isPauseScreen() { return false; }

    /** Size unit: scales the scene with the window. */
    private float k() { return Mth.clamp(Math.min(width / 640f, height / 360f), 0.7f, 1.8f); }
    private float sceneY() { return height / 2f + 22 * k(); }

    private StationBlockEntity station() {
        return minecraft != null && minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof StationBlockEntity be ? be : null;
    }

    private ItemStack workpiece(StationBlockEntity be) {
        List<ItemStack> l = be.nonEmptyStacks();
        return l.isEmpty() ? be.getOutput() : l.get(0);
    }

    private float progress(StationBlockEntity be) {
        WorkPlan plan = be.currentPlan();
        return plan == null ? 1f : Mth.clamp(be.getProgress() / Math.max(0.01f, plan.work()), 0, 1);
    }

    // ------------------------------------------------------------------------------------------ tick

    @Override
    public void tick() {
        tick++;
        StationBlockEntity be = station();
        if (be == null || minecraft.player == null || minecraft.player.distanceToSqr(pos.getCenter()) > 36) { onClose(); return; }
        if (doneTick < 0 && be.getOutput().getCount() > startOutput) {
            doneTick = tick;
            sound(SoundEvents.PLAYER_LEVELUP, 1.3f, 0.5f);
            for (int i = 0; i < 40; i++) burst(width / 2f, sceneY() - 40 * k(), 0xFFFFE070, true, 6);
        }
        if (doneTick >= 0 && tick - doneTick > 45) { onClose(); return; }
        if (doneTick < 0 && be.currentPlan() == null && demoTick < 0) { onClose(); return; }
        if (swing >= 0 && ++swing > 10) swing = -1;
        shake *= 0.75f;
        parts.removeIf(p -> tick - p.born > p.life);
        floaters.removeIf(f -> tick - f.born > 30);
        if (doneTick >= 0) return;
        if (tick == demoTick) { combo = 4; swing = 0; stroke(demoAcc, width / 2f, sceneY() - 40 * k(), false); }
        switch (mode) {
            case TIMING -> {
                markerO = marker;
                marker += markerDir * markerSpeed;
                if (marker > 1) { marker = 1; markerDir = -1; }
                if (marker < -1) { marker = -1; markerDir = 1; }
            }
            case STROKE -> tickStroke();
            case POINTS -> tickPoints();
            case CIRCLE -> tickCircle();
            case PRESSURE -> tickPressure();
            default -> {}
        }
    }

    private void tickStroke() {
        guideO = guide;
        guide = Mth.sin(tick * 0.08f);
        int dir = guide >= guideO ? 1 : -1;
        float cursor = Mth.clamp((mx - width / 2f) / (110 * k()), -1, 1);
        float a = Mth.clamp(1 - Math.abs(cursor - guide) * 1.7f, 0, 1);
        accSum += a;
        accN++;
        if (a > 0.6f && tick % 2 == 0) {
            float x = width / 2f + cursor * 110 * k();
            parts.add(new Particle(x, sceneY() - 4 * k(), (rnd.nextFloat() - 0.5f) * 1.5f, rnd.nextFloat() * 1.2f, dustColor(), 2, tick, 22, false, 0.12f));
        }
        if (dir != guideDir && accN > 8) { stroke(accSum / accN, width / 2f + guide * 110 * k(), sceneY()); accSum = 0; accN = 0; }
        guideDir = dir;
    }

    private void tickPoints() {
        int life = Math.max(26, 40 - combo);
        for (Spot s : new ArrayList<>(spots)) {
            if (tick - s.born > s.life) {
                spots.remove(s);
                stroke(0f, s.x, s.y);
            }
        }
        int want = combo >= 6 ? 2 : 1;
        if (spots.size() < want && (spots.isEmpty() || tick - spots.get(spots.size() - 1).born > 14)) {
            float r = 46 * k();
            spots.add(new Spot(width / 2f + (rnd.nextFloat() * 2 - 1) * r, sceneY() - 34 * k() + (rnd.nextFloat() * 2 - 1) * r * 0.8f, tick, life));
        }
    }

    private void tickCircle() {
        float cx = width / 2f, cy = sceneY() - 20 * k();
        float dx = mx - cx, dy = my - cy;
        float r = Mth.sqrt(dx * dx + dy * dy);
        float a = (float) Math.atan2(dy, dx);
        angleO = angle;
        if (!angleInit) { angle = a; angleO = a; angleInit = true; }
        float d = Mth.wrapDegrees((a - angle) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        angle = a;
        omega = omega * 0.8f + Math.abs(d) * 0.2f;
        spinO = spin;
        spin += omega * 40;
        boolean ring = r > 22 * k() && r < 120 * k();
        float lo = 0.16f, hi = 0.30f;
        float acc = !ring ? 0 : omega < lo ? Mth.clamp(1 - (lo - omega) / 0.12f, 0, 1) : omega > hi ? Mth.clamp(1 - (omega - hi) / 0.15f, 0, 1) : 1;
        if (omega > 0.03f) {
            accSum += acc;
            accN++;
            if (tick % 3 == 0) parts.add(new Particle(cx + Mth.cos(a) * 30 * k(), cy + Mth.sin(a) * 30 * k(), (rnd.nextFloat() - 0.5f), -rnd.nextFloat() * 0.8f,
                    dustColor(), 2, tick, 20, false, 0.05f));
        }
        if (accN >= 24) { stroke(accSum / accN, cx, cy); accSum = 0; accN = 0; }
    }

    private float band() { return 0.55f + 0.18f * Mth.sin(tick * 0.035f); }

    private void tickPressure() {
        pressureO = pressure;
        pressure += pressing ? 0.03f + 0.01f * Mth.sin(tick * 0.4f) : -0.035f;
        pressure = Mth.clamp(pressure, 0, 1);
        float w = 0.08f + 0.04f * steadiness;
        float c = band();
        float acc = Math.abs(pressure - c) <= w ? 1 : Mth.clamp(1 - (Math.abs(pressure - c) - w) / 0.22f, 0, 1);
        if (pressure > 0.92f) hot = Math.min(1, hot + 0.05f); else hot = Math.max(0, hot - 0.02f);
        if (hot > 0.5f) acc = 0;
        if (pressing) {
            pressTicks++;
            accSum += acc;
            accN++;
            float x = width / 2f, y = sceneY() - 30 * k();
            if (tick % 2 == 0) parts.add(new Particle(x + (rnd.nextFloat() - 0.5f) * 10, y, (rnd.nextFloat() - 0.5f) * 3, -rnd.nextFloat() * 2,
                    hot > 0.3f ? 0xFF404040 : dustColor(), hot > 0.3f ? 4 : 2, tick, hot > 0.3f ? 30 : 16, false, hot > 0.3f ? -0.05f : 0.15f));
            if (accN >= 14) { stroke(accSum / accN, x, y); accSum = 0; accN = 0; }
        }
    }

    // ------------------------------------------------------------------------------------------ strokes & input

    private int demoTick = -1;
    private float demoAcc;

    /** For previews (showcase screenshots): plays one stroke's effects at the given tick without sending it. */
    public MinigameScreen demo(int atTick, float acc) { demoTick = atTick; demoAcc = acc; return this; }

    private void stroke(float acc, float x, float y) { stroke(acc, x, y, true); }

    private void stroke(float acc, float x, float y, boolean send) {
        if (doneTick >= 0 || tick - lastStroke < 5) return;
        lastStroke = tick;
        strokesSent++;
        accTotal += acc;
        if (send) PacketDistributor.sendToServer(new Payloads.MinigameStroke(pos, acc));
        int col;
        String pts;
        if (acc >= 0.9f) { combo++; col = 0x7CFF7C; feedback = Component.translatable("minigame.realcraft.perfect"); pts = "+" + (100 + combo * 10); }
        else if (acc >= 0.7f) { combo++; col = 0xFFE070; feedback = Component.translatable("minigame.realcraft.good"); pts = "+" + (60 + combo * 5); }
        else if (acc >= 0.35f) { combo = 0; col = 0xFFA040; feedback = Component.translatable("minigame.realcraft.ok"); pts = "+20"; }
        else { combo = 0; col = 0xFF5050; feedback = Component.translatable("minigame.realcraft.miss"); pts = "×"; }
        feedbackColor = col;
        feedbackTick = tick;
        best = Math.max(best, combo);
        floaters.add(new Floater(pts, x, y - 10, col, tick));
        shake = acc >= 0.9f ? 5 : acc >= 0.7f ? 3 : 1;
        int n = (int) (6 + acc * 14);
        for (int i = 0; i < n; i++) burst(x, y, hitColor(), mode == Mode.TIMING, 4 + acc * 3);
        sound(hitSound(), 0.8f + acc * 0.5f, 0.5f);
        if (acc >= 0.9f) sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f + Math.min(combo, 10) * 0.05f, 0.35f);
        if (mode == Mode.TIMING) markerSpeed = Mth.clamp(0.04f + combo * 0.004f, 0.04f, 0.085f);
    }

    private void burst(float x, float y, int color, boolean glow, float speed) {
        float a = rnd.nextFloat() * Mth.TWO_PI;
        float v = speed * (0.4f + rnd.nextFloat() * 0.6f);
        parts.add(new Particle(x, y, Mth.cos(a) * v, Mth.sin(a) * v - speed * 0.4f, color, glow ? 2 : 3, tick, 14 + rnd.nextInt(10), glow, 0.3f));
    }

    private int dustColor() {
        return switch (action) {
            case SAW, PLANE, DRILL, CARVE -> 0xFFD8B070;
            case GRIND, POLISH, CHISEL, KNAP, CRUSH -> 0xFFB8B8B8;
            case ROLL, KNEAD, MIX -> 0xFFF4EED8;
            case PAINT -> 0xFF4A80D0;
            default -> 0xFFC8A070;
        };
    }

    private int hitColor() {
        return switch (mode) {
            case TIMING -> rnd.nextBoolean() ? 0xFFFFB030 : 0xFFFFF0A0;
            case AIM -> rnd.nextBoolean() ? 0xFF8A6238 : 0xFFD8B070;
            case TRACE -> 0xFFE8E0F0;
            default -> dustColor();
        };
    }

    private SoundEvent hitSound() {
        return switch (mode) {
            case TIMING -> SoundEvents.ANVIL_PLACE;
            case AIM -> SoundEvents.WOOD_BREAK;
            case POINTS -> action == WorkAction.PAINT ? SoundEvents.SLIME_BLOCK_PLACE : SoundEvents.STONE_HIT;
            case TRACE -> SoundEvents.WOOL_HIT;
            case CIRCLE -> SoundEvents.GRINDSTONE_USE;
            case PRESSURE -> SoundEvents.WOOD_HIT;
            default -> SoundEvents.WOOD_HIT;
        };
    }

    private void sound(SoundEvent s, float pitch, float vol) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, vol));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return super.mouseClicked(x, y, button);
        press(true);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0) pressing = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE) { press(true); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE) pressing = false;
        return super.keyReleased(key, scan, mods);
    }

    @Override public void mouseMoved(double x, double y) { mx = (int) x; my = (int) y; }

    private void press(boolean down) {
        if (doneTick >= 0) return;
        switch (mode) {
            case AIM -> {
                if (swing >= 0) return;
                float[] t = tip();
                float tx = width / 2f, ty = logTopY();
                float dx = t[0] - tx, dy = (t[1] - ty) / 0.62f;       // the top face is foreshortened
                float d = Mth.sqrt(dx * dx + dy * dy);
                swing = 0;
                stroke(Mth.clamp(1 - Math.max(0, d - 4) / (44 * k()), 0, 1), t[0], t[1]);
            }
            case TIMING -> {
                float d = Math.abs(marker), z = zone();
                swing = 0;
                stroke(d <= z ? 0.75f + 0.25f * (1 - d / z) : Mth.clamp(0.7f * (1 - (d - z) / (z * 1.6f)), 0, 0.7f),
                        width / 2f, sceneY() - 26 * k());
            }
            case POINTS -> {
                Spot hit = null;
                float bestD = Float.MAX_VALUE;
                for (Spot s : spots) {
                    float d = Mth.sqrt((mx - s.x) * (mx - s.x) + (my - s.y) * (my - s.y));
                    if (d < bestD) { bestD = d; hit = s; }
                }
                swing = 0;
                if (hit == null || bestD > 22 * k()) { stroke(0.05f, mx, my); return; }
                spots.remove(hit);
                float ideal = hit.life * 0.7f, age = tick - hit.born;
                float timing = Mth.clamp(1 - Math.abs(age - ideal) / (hit.life * 0.45f), 0, 1);
                float aim = Mth.clamp(1 - Math.max(0, bestD - 4) / (18 * k()), 0, 1);
                craters.add(new float[]{hit.x, hit.y, 2 + 3 * timing});
                if (craters.size() > 40) craters.remove(0);
                stroke(Math.min(timing, aim), hit.x, hit.y);
            }
            case TRACE -> {
                float[] p = seam.get(stitch);
                float d = Mth.sqrt((mx - p[0]) * (mx - p[0]) + (my - p[1]) * (my - p[1]));
                float acc = Mth.clamp(1 - Math.max(0, d - 3) / (26 * k()), 0, 1);
                swing = 0;
                if (acc > 0.2f) {
                    float[] prev = stitch == 0 ? null : seam.get(stitch - 1);
                    if (prev != null) sewn.add(new float[]{prev[0], prev[1], p[0], p[1]});
                    stitch++;
                    if (stitch >= seam.size()) { newSeam(); }
                }
                stroke(acc, p[0], p[1]);
            }
            case PRESSURE -> pressing = true;
            default -> {}
        }
    }

    private void newSeam() {
        seam.clear();
        stitch = 0;
        float cx = width / 2f, cy = sceneY() - 30 * k();
        int n = 7;
        float row = (rnd.nextFloat() - 0.5f) * 30 * k();
        for (int i = 0; i < n; i++)
            seam.add(new float[]{cx + (i - (n - 1) / 2f) * 30 * k(), cy + row + (i % 2 == 0 ? -14 : 14) * k() + (rnd.nextFloat() - 0.5f) * 8 * k()});
        if (sewn.size() > 24) sewn.subList(0, sewn.size() - 24).clear();
    }

    private float zone() { return 0.09f + 0.05f * steadiness; }
    private float sway() { return 24f * k() / steadiness; }
    private float logTopY() { return sceneY() - 62 * k(); }

    /** The blade's real position: the mouse plus the hand's sway. */
    private float[] tip() {
        float t = tick, a = sway();
        float sx = a * (Mth.sin(t * 0.071f) * 0.6f + Mth.sin(t * 0.173f + 1.3f) * 0.4f);
        float sy = a * (Mth.cos(t * 0.063f) * 0.6f + Mth.sin(t * 0.191f + 0.4f) * 0.4f) * 0.7f;
        return new float[]{mx + sx, my + sy};
    }

    // ------------------------------------------------------------------------------------------ 3D helpers

    /** Draws an item (or a block item as a full 3D block) at a screen point; size = pixels per block. */
    private void model(GuiGraphics g, ItemStack s, float x, float y, float z, float size, float rx, float ry, float rz) {
        if (s.isEmpty()) return;
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, z);
        ps.scale(size, -size, size);
        ps.mulPose(Axis.XP.rotationDegrees(rx));
        ps.mulPose(Axis.YP.rotationDegrees(ry));
        ps.mulPose(Axis.ZP.rotationDegrees(rz));
        var ir = minecraft.getItemRenderer();
        boolean flat = !ir.getModel(s, minecraft.level, null, 0).usesBlockLight();
        if (flat) Lighting.setupForFlatItems(); else Lighting.setupFor3DItems();
        ir.renderStatic(s, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, ps, g.bufferSource(), minecraft.level, 0);
        g.flush();
        Lighting.setupFor3DItems();
        ps.popPose();
    }

    /** Block items are drawn at 0.5 scale by the "fixed" transform; this makes them a full block of the given size. */
    private void block(GuiGraphics g, ItemStack s, float x, float y, float size, float rx, float ry) {
        model(g, s, x, y, 120, size * 2, rx, ry, 0);
    }

    private ItemStack asBlock(ItemStack s, ItemStack fallback) {
        return s.getItem() instanceof BlockItem ? s.copyWithCount(1) : fallback;
    }

    // ------------------------------------------------------------------------------------------ drawing

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float pt) {
        // no blur: the station stays visible; a soft vignette focuses the scene
        g.fillGradient(0, 0, width, height / 3, 0x90000000, 0x10000000);
        g.fillGradient(0, height * 2 / 3, width, height, 0x10000000, 0xA0000000);
        g.fill(0, height / 3, width, height * 2 / 3, 0x10000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        mx = mouseX;
        my = mouseY;
        super.render(g, mouseX, mouseY, pt);
        StationBlockEntity be = station();
        if (be == null) return;
        int cx = width / 2;
        float k = k();
        g.pose().pushPose();
        if (shake > 0.2f) g.pose().translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake, 0);
        switch (mode) {
            case AIM -> drawAim(g, be, pt);
            case TIMING -> drawTiming(g, be, pt);
            case STROKE -> drawStroke(g, be, pt);
            case POINTS -> drawPoints(g, be, pt);
            case CIRCLE -> drawCircle(g, be, pt);
            case TRACE -> drawTrace(g, be, pt);
            case PRESSURE -> drawPressure(g, be, pt);
        }
        drawParticles(g, pt);
        g.pose().popPose();
        drawHud(g, be, pt);
        g.drawCenteredString(font, Component.translatable("minigame.realcraft.hint." + mode.name().toLowerCase()).withStyle(ChatFormatting.GRAY), cx, height - 16, 0xFFFFFF);
    }

    private void drawHud(GuiGraphics g, StationBlockEntity be, float pt) {
        int cx = width / 2;
        WorkPlan plan = be.currentPlan();
        ItemStack result = plan != null ? plan.result() : be.getOutput();
        // title plate
        g.fill(cx - 110, 6, cx + 110, 62, 0xA0201408);
        g.fill(cx - 110, 6, cx + 110, 7, 0xFFC8A060);
        g.fill(cx - 110, 61, cx + 110, 62, 0xFFC8A060);
        g.drawCenteredString(font, Component.translatable("minigame.realcraft." + mode.name().toLowerCase()), cx, 11, 0xFFE8C890);
        if (!result.isEmpty()) {
            model(g, result, cx - 92, 34, 150, 16, 0, (tick + pt) * 3, 0);
            g.drawString(font, result.getHoverName(), cx - 76, 26, 0xFFFFFF, true);
        }
        // segmented progress bar
        float prog = progress(be);
        int x0 = cx - 76, x1 = cx + 100, y = 42;
        g.fill(x0 - 1, y - 1, x1 + 1, y + 7, 0xFF120A04);
        int filled = (int) ((x1 - x0) * prog);
        g.fillGradient(x0, y, x0 + filled, y + 6, 0xFF9CF07A, 0xFF3C9A28);
        for (int i = x0 + 16; i < x1; i += 16) g.fill(i, y, i + 1, y + 6, 0x40000000);
        g.drawString(font, (int) (prog * 100) + "%", x1 - 22, 51, 0xFFC0C0C0, false);
        // combo flame
        if (combo > 1) {
            int c = combo >= 10 ? 0xFFFF6040 : combo >= 5 ? 0xFFFFB040 : 0xFFFFE070;
            g.drawString(font, Component.translatable("minigame.realcraft.combo", combo), x0, 51, c, true);
        }
        // feedback text pops and fades
        float age = tick - feedbackTick + pt;
        if (age < 22) {
            float s = 1.8f + Math.max(0, 0.8f - age * 0.1f);
            g.pose().pushPose();
            g.pose().translate(cx, 82, 400);
            g.pose().scale(s, s, 1);
            int alpha = (int) (255 * Mth.clamp(1 - (age - 14) / 8f, 0, 1));
            g.drawCenteredString(font, feedback, 0, 0, (Math.max(alpha, 8) << 24) | feedbackColor);
            g.pose().popPose();
        }
        for (Floater f : floaters) {
            float a = tick - f.born + pt;
            int alpha = (int) (255 * Mth.clamp(1 - a / 30f, 0, 1));
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            g.drawCenteredString(font, f.text, (int) f.x, (int) (f.y - a * 1.2f), (Math.max(alpha, 8) << 24) | f.color);
            g.pose().popPose();
        }
        // final grade
        if (doneTick >= 0) {
            float avg = strokesSent == 0 ? 1 : accTotal / strokesSent;
            String grade = avg >= 0.9f ? "S" : avg >= 0.75f ? "A" : avg >= 0.55f ? "B" : "C";
            int col = avg >= 0.9f ? 0xFFFFD040 : avg >= 0.75f ? 0xFF7CFF7C : avg >= 0.55f ? 0xFF80C0FF : 0xFFC0C0C0;
            float a = Math.min(1, (tick - doneTick + pt) / 8f);
            g.pose().pushPose();
            g.pose().translate(cx, height / 2f - 10, 450);
            g.fill(-90, -34, 90, 40, (int) (0xC0 * a) << 24);
            g.pose().scale(1 + a * 3, 1 + a * 3, 1);
            g.drawCenteredString(font, grade, 0, -6, col);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(0, 0, 460);
            g.drawCenteredString(font, Component.translatable("minigame.realcraft.done"), cx, (int) (height / 2f + 16), 0xFFFFFFFF);
            g.drawCenteredString(font, Component.translatable("minigame.realcraft.summary", Math.round(avg * 100), best), cx, (int) (height / 2f + 28), 0xFFC0C0C0);
            g.pose().popPose();
        }
    }

    private void drawParticles(GuiGraphics g, float pt) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 380);
        for (Particle p : parts) {
            float a = tick - p.born + pt;
            float x = p.x + p.vx * a, y = p.y + p.vy * a + p.grav * a * a;
            float life = 1 - a / p.life;
            int alpha = (int) (255 * Mth.clamp(life * 1.5f, 0, 1));
            int c = (alpha << 24) | (p.color & 0xFFFFFF);
            float s = p.size * (p.glow ? 0.6f + life * 0.6f : 1);
            if (p.glow) g.fill((int) (x - s), (int) (y - s), (int) (x + s + 1), (int) (y + s + 1), (alpha / 3 << 24) | 0xFFD060);
            g.fill((int) x, (int) y, (int) (x + s), (int) (y + s), c);
        }
        g.pose().popPose();
    }

    private static void ellipse(GuiGraphics g, float cx, float cy, float rx, float ry, int color, int thick) {
        int n = Math.max(24, (int) (rx * 3));
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int x = (int) Math.round(cx + Math.cos(a) * rx), y = (int) Math.round(cy + Math.sin(a) * ry);
            g.fill(x, y, x + thick, y + thick, color);
        }
    }

    // ---------------------------------------------------------------- AIM: chop the log

    private void drawAim(GuiGraphics g, StationBlockEntity be, float pt) {
        float k = k(), cx = width / 2f, by = sceneY();
        ItemStack log = asBlock(workpiece(be), new ItemStack(Items.OAK_LOG));
        float size = 92 * k;
        // stump under it, then the log standing on it, tilted so its top (the target) faces us
        block(g, new ItemStack(ModItems.STATIONS.get(be.type).get()), cx, by + 70 * k, size * 0.9f, 32, 45 + 0.0f);
        float hit = swing >= 0 && swing < 4 ? (4 - swing) / 4f : 0;
        block(g, log, cx, by - 10 * k + hit * 3 * k, size, 38, 0);
        float topY = logTopY();
        float rx = 46 * k, ry = rx * 0.62f;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        ellipse(g, cx, topY, rx, ry, 0x80FFFFFF, 1);
        ellipse(g, cx, topY, rx * 0.56f, ry * 0.56f, 0xC0FFE070, 1);
        ellipse(g, cx, topY, rx * 0.22f, ry * 0.22f, 0xFF7CFF7C, 2);
        // cracks spread as the work progresses
        int cracks = (int) (progress(be) * 7);
        for (int i = 0; i < cracks; i++) {
            float a = i * 0.9f + 0.4f;
            for (int j = 0; j < 14; j++) {
                float r = j / 14f;
                float x = cx + Mth.cos(a + r * 0.6f * (i % 2 == 0 ? 1 : -1)) * rx * r, y = topY + Mth.sin(a + r * 0.6f) * ry * r;
                g.fill((int) x, (int) y, (int) x + 2, (int) y + 1, 0xC0201008);
            }
        }
        float[] t = tip();
        g.fill((int) t[0] - 2, (int) t[1] - 1, (int) t[0] + 2, (int) t[1] + 1, 0xE0FF3030);
        g.pose().popPose();
        // the axe: raised, then a fast swing down onto the mark
        float lift = swing < 0 ? 0 : swing < 3 ? swing / 3f : Math.max(0, 1 - (swing - 3) / 6f);
        float rot = swing < 0 ? -10 + Mth.sin((tick + pt) * 0.1f) * 4 : swing < 3 ? -10 + 70 * (swing / 3f) : 60 - (swing - 3) * 10;
        model(g, tool, t[0] + 22 * k, t[1] - 30 * k - (1 - lift) * 6 * k, 330, 70 * k, 0, 20, rot);
    }

    // ---------------------------------------------------------------- TIMING: forge on the anvil

    private void drawTiming(GuiGraphics g, StationBlockEntity be, float pt) {
        float k = k(), cx = width / 2f, by = sceneY();
        block(g, new ItemStack(ModItems.STATIONS.get(be.type).get()), cx, by + 30 * k, 96 * k, 28, 30);
        ItemStack piece = workpiece(be);
        int heat = Heat.get(piece);
        float hit = swing >= 0 && swing < 3 ? 1 - swing / 3f : 0;
        model(g, piece, cx, by - 22 * k, 160, 54 * k * (1 + hit * 0.06f), 70, 30, 0);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);   // 2D overlay in front of the 3D anvil
        if (heat >= Heat.HOT) {
            int glow = Heat.glowColor(heat);
            float r = 26 * k * (0.8f + 0.2f * Mth.sin((tick + pt) * 0.3f));
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            for (int i = 3; i >= 1; i--) ellipse(g, cx, by - 22 * k, r * i / 2f, r * i / 4f, (0x18 << 24) | glow, 3);
            g.pose().popPose();
            g.drawCenteredString(font, heat + "°C", (int) cx, (int) (by + 6 * k), 0xFF000000 | Heat.stage(heat).color);
        }
        // bar with a metal frame
        int w = (int) (240 * k), y = (int) (by + 58 * k), x0 = (int) cx - w / 2;
        g.fill(x0 - 4, y - 4, x0 + w + 4, y + 18, 0xFF3A3A40);
        g.fill(x0 - 3, y - 3, x0 + w + 3, y + 17, 0xFF8A8A94);
        g.fill(x0 - 2, y - 2, x0 + w + 2, y + 16, 0xFF20140A);
        g.fillGradient(x0, y, x0 + w, y + 14, 0xFFC04030, 0xFF801C14);
        int yz = (int) (w / 2f * Math.min(1f, zone() * 2.6f));
        g.fillGradient((int) cx - yz, y, (int) cx + yz, y + 14, 0xFFF0C050, 0xFFB08020);
        int gz = (int) (w / 2f * zone());
        g.fillGradient((int) cx - gz, y, (int) cx + gz, y + 14, 0xFF80F070, 0xFF309828);
        g.fill((int) cx, y - 3, (int) cx + 1, y + 17, 0xFFFFFFFF);
        float m = Mth.lerp(pt, markerO, marker);
        int mxp = (int) (cx + m * w / 2f);
        g.fill(mxp - 3, y - 7, mxp + 3, y + 21, 0x60FFF0C0);
        g.fill(mxp - 1, y - 6, mxp + 1, y + 20, 0xFFFFF8E0);
        g.pose().popPose();
        // hammer above the workpiece, swinging down on the strike
        float drop = swing < 0 ? 0 : swing < 3 ? swing / 3f : Math.max(0, 1 - (swing - 3) / 6f);
        float idle = swing < 0 ? Mth.sin((tick + pt) * 0.15f) * 3 : 0;
        model(g, tool, cx + 34 * k, by - 70 * k + drop * 34 * k, 340, 64 * k, 0, 30, 30 + drop * 60 + idle);
    }

    // ---------------------------------------------------------------- STROKE: saw along the board

    private void drawStroke(GuiGraphics g, StationBlockEntity be, float pt) {
        float k = k(), cx = width / 2f, by = sceneY();
        ItemStack board = asBlock(workpiece(be), new ItemStack(Items.OAK_PLANKS));
        // a long board: the block stretched sideways
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, by, 0);
        ps.scale(2.6f, 1, 1);
        ps.translate(-cx, -by, 0);
        block(g, board, cx, by, 84 * k, 30, 0);
        ps.popPose();
        // kerf: a cut that goes deeper with progress
        float depth = progress(be) * 34 * k;
        g.pose().pushPose();
        g.pose().translate(0, 0, 260);
        g.fill((int) cx - 1, (int) (by - 40 * k), (int) cx + 2, (int) (by - 40 * k + depth), 0xD0201008);
        // guide: a green ghost bracket sliding along
        float gd = Mth.lerp(pt, guideO, guide);
        int gx = (int) (cx + gd * 110 * k);
        g.fill(gx - (int) (14 * k), (int) (by - 66 * k), gx + (int) (14 * k), (int) (by - 62 * k), 0xB060FF60);
        g.fill(gx - (int) (14 * k), (int) (by - 66 * k), gx - (int) (12 * k), (int) (by - 46 * k), 0xB060FF60);
        g.fill(gx + (int) (12 * k), (int) (by - 66 * k), gx + (int) (14 * k), (int) (by - 46 * k), 0xB060FF60);
        float acc = accN == 0 ? 1 : accSum / accN;
        int col = acc >= 0.9f ? 0xFF7CFF7C : acc >= 0.7f ? 0xFFFFE070 : acc >= 0.35f ? 0xFFFFA040 : 0xFFFF5050;
        int bw = (int) (220 * k);
        g.fill((int) cx - bw / 2 - 1, (int) (by + 66 * k) - 1, (int) cx + bw / 2 + 1, (int) (by + 66 * k) + 5, 0xFF101010);
        g.fill((int) cx - bw / 2, (int) (by + 66 * k), (int) (cx - bw / 2 + bw * acc), (int) (by + 66 * k) + 4, col);
        g.pose().popPose();
        float tx = Mth.clamp(mx, cx - 110 * k, cx + 110 * k);
        float push = Mth.sin((tick + pt) * 0.6f) * 2;
        model(g, tool, tx, by - 46 * k + push, 330, 68 * k, 0, 10, action == WorkAction.ROLL ? 0 : -40);
    }

    // ---------------------------------------------------------------- POINTS: weak spots on the stone

    private void drawPoints(GuiGraphics g, StationBlockEntity be, float pt) {
        float k = k(), cx = width / 2f, by = sceneY();
        ItemStack stone = asBlock(workpiece(be), new ItemStack(action == WorkAction.CARVE ? Items.OAK_LOG : Items.STONE));
        block(g, stone, cx, by - 34 * k + 50 * k, 120 * k, 8, 0);
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        for (float[] c : craters) {
            int r = (int) (c[2] * k);
            g.fill((int) c[0] - r, (int) c[1] - r, (int) c[0] + r, (int) c[1] + r, action == WorkAction.PAINT ? 0xC04A80D0 : 0x80201810);
        }
        for (Spot s : spots) {
            float age = tick - s.born + pt;
            float ideal = s.life * 0.7f;
            float target = 9 * k;
            float ring = target + Math.max(0, (ideal - age)) / ideal * 34 * k;
            float close = Mth.clamp(1 - Math.abs(age - ideal) / (s.life * 0.45f), 0, 1);
            int col = close > 0.75f ? 0xFF7CFF7C : close > 0.4f ? 0xFFFFE070 : 0xFFFF8040;
            ellipse(g, s.x, s.y, target, target, 0xFFFFFFFF, 2);
            ellipse(g, s.x, s.y, ring, ring, col, 1);
            g.fill((int) s.x - 2, (int) s.y - 2, (int) s.x + 2, (int) s.y + 2, 0xFFFFF0C0);
        }
        g.pose().popPose();
        float hitRot = swing >= 0 && swing < 4 ? -25 + swing * 6 : 0;
        model(g, tool, mx + 16 * k, my - 18 * k, 330, 56 * k, 0, 15, -30 + hitRot);
    }

    // ---------------------------------------------------------------- CIRCLE: grind / polish in circles

    private void drawCircle(GuiGraphics g, StationBlockEntity be, float pt) {
        float k = k(), cx = width / 2f, cy = sceneY() - 20 * k;
        block(g, new ItemStack(ModItems.STATIONS.get(be.type).get()), cx, cy + 56 * k, 110 * k, 32, Mth.lerp(pt, spinO, spin) * 0.15f);
        ItemStack piece = workpiece(be);
        model(g, piece, cx, cy - 4 * k, 200, 40 * k, 60, Mth.lerp(pt, spinO, spin), 0);
        // speed gauge: the ring lights green when the pace is right
        float lo = 0.16f, hi = 0.30f;
        int col = omega < lo * 0.6f ? 0x60FFFFFF : omega < lo ? 0xC0FFE070 : omega <= hi ? 0xE07CFF7C : 0xE0FF5050;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        ellipse(g, cx, cy, 70 * k, 70 * k * 0.55f, col, 2);
        ellipse(g, cx, cy, 72 * k, 72 * k * 0.55f, 0x40000000, 1);
        // needle of the tempo meter
        int gw = (int) (160 * k), gy = (int) (cy + 92 * k);
        g.fill((int) cx - gw / 2, gy, (int) cx + gw / 2, gy + 6, 0xFF301808);
        int lx = (int) (cx - gw / 2 + gw * lo / 0.45f), hx = (int) (cx - gw / 2 + gw * hi / 0.45f);
        g.fill(lx, gy, hx, gy + 6, 0xFF3C9A28);
        int nx = (int) (cx - gw / 2 + gw * Mth.clamp(omega / 0.45f, 0, 1));
        g.fill(nx - 1, gy - 3, nx + 1, gy + 9, 0xFFFFFFFF);
        g.pose().popPose();
        float a = (float) Math.atan2(my - cy, mx - cx);
        float r = 46 * k;
        model(g, tool, cx + Mth.cos(a) * r, cy + Mth.sin(a) * r * 0.55f - 20 * k, 330, 54 * k, 20, Mth.lerp(pt, spinO, spin) * 0.5f, -20);
    }

    // ---------------------------------------------------------------- TRACE: stitch the seam

    private void drawTrace(GuiGraphics g, StationBlockEntity be, float pt) {
        float k = k(), cx = width / 2f, cy = sceneY() - 30 * k;
        ItemStack cloth = asBlock(workpiece(be), new ItemStack(Items.WHITE_WOOL));
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 0);
        ps.scale(2.4f, 1.3f, 1);
        ps.translate(-cx, -cy, 0);
        block(g, cloth, cx, cy + 40 * k, 90 * k, 80, 0);
        ps.popPose();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        int thread = 0xFFB02828;
        for (float[] s : sewn) line(g, s[0], s[1], s[2], s[3], thread, 2);
        for (int i = 0; i < seam.size(); i++) {
            float[] p = seam.get(i);
            if (i > stitch) {
                float[] q = seam.get(i - 1);
                dashed(g, q[0], q[1], p[0], p[1], 0x90FFFFFF);
            }
            if (i == stitch) {
                float pulse = 6 * k + Mth.sin((tick + pt) * 0.4f) * 2 * k;
                ellipse(g, p[0], p[1], pulse, pulse, 0xFF7CFF7C, 2);
            }
            int c = i < stitch ? thread : i == stitch ? 0xFFFFFFFF : 0xA0FFFFFF;
            g.fill((int) p[0] - 2, (int) p[1] - 2, (int) p[0] + 2, (int) p[1] + 2, c);
        }
        if (stitch > 0 && stitch < seam.size()) {
            float[] last = seam.get(stitch - 1);
            line(g, last[0], last[1], mx, my, 0x80B02828, 1);
        }
        g.pose().popPose();
        float dip = swing >= 0 && swing < 4 ? 6 * (1 - swing / 4f) : 0;
        model(g, tool, mx + 10 * k, my - 14 * k + dip * k, 330, 46 * k, 0, 10, -45);
    }

    private static void line(GuiGraphics g, float x0, float y0, float x1, float y1, int c, int t) {
        int n = (int) Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i++) {
            float f = n == 0 ? 0 : i / (float) n;
            int x = (int) (x0 + (x1 - x0) * f), y = (int) (y0 + (y1 - y0) * f);
            g.fill(x, y, x + t, y + t, c);
        }
    }

    private static void dashed(GuiGraphics g, float x0, float y0, float x1, float y1, int c) {
        int n = (int) Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i++) {
            if ((i / 3) % 2 == 1) continue;
            float f = n == 0 ? 0 : i / (float) n;
            g.fill((int) (x0 + (x1 - x0) * f), (int) (y0 + (y1 - y0) * f), (int) (x0 + (x1 - x0) * f) + 1, (int) (y0 + (y1 - y0) * f) + 1, c);
        }
    }

    // ---------------------------------------------------------------- PRESSURE: drill without burning

    private void drawPressure(GuiGraphics g, StationBlockEntity be, float pt) {
        float k = k(), cx = width / 2f, by = sceneY();
        ItemStack wood = asBlock(workpiece(be), new ItemStack(Items.OAK_PLANKS));
        block(g, wood, cx, by + 26 * k, 100 * k, 52, 0);
        // the hole: darker and wider as it goes deeper
        float depth = progress(be);
        float holeY = by - 30 * k;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        float hr = 6 * k + depth * 6 * k;
        for (int i = 0; i < 4; i++) ellipse(g, cx, holeY, hr - i, (hr - i) * 0.6f, 0xC0201008, 2);
        if (hot > 0.2f) ellipse(g, cx, holeY, hr + 3, (hr + 3) * 0.6f, ((int) (hot * 200) << 24) | 0xFF4020, 2);
        // gauge on the right: green band drifts as the grain changes
        int gx = (int) (cx + 120 * k), gy0 = (int) (by - 70 * k), gh = (int) (130 * k);
        g.fill(gx - 1, gy0 - 1, gx + 13, gy0 + gh + 1, 0xFF101010);
        g.fillGradient(gx, gy0, gx + 12, gy0 + gh, 0xFFC03020, 0xFF406090);
        float c = band(), w = 0.08f + 0.04f * steadiness;
        int b0 = (int) (gy0 + gh * (1 - (c + w))), b1 = (int) (gy0 + gh * (1 - (c - w)));
        g.fill(gx, b0, gx + 12, b1, 0xFF4CC048);
        float p = Mth.lerp(pt, pressureO, pressure);
        int py = (int) (gy0 + gh * (1 - p));
        g.fill(gx - 4, py - 1, gx + 16, py + 2, 0xFFFFFFFF);
        g.pose().popPose();
        // the drill bit spins faster with pressure and sinks in
        float spinDeg = (tick + pt) * (8 + p * 40);
        float sink = p * 8 * k;
        model(g, tool, cx, holeY - 44 * k + sink, 330, 72 * k, 0, spinDeg, -135);
    }
}
