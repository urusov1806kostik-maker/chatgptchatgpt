package com.realcraft.station;

import com.realcraft.data.HeatState;
import com.realcraft.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Temperature of items in °C. The value is stored lazily ({@link HeatState}): the temperature at an anchor time plus
 * the cooling coefficient of the surroundings, so the current temperature is computed on read from the game clock.
 * Heating (forge, smelter) re-anchors the state; moving an item to another environment (outdoors, water, near fire,
 * cold biome) only changes the coefficient.
 */
public final class Heat {
    public static final int AMBIENT = 20;
    /** From here on an item can't be handled without tongs. */
    public static final int HOT = 300;
    /** Incandescent: the item glows and lights up. */
    public static final int GLOWING = 550;
    public static final int WHITE_HOT = 1000;
    public static final int MAX = 1500;

    // cooling coefficients (per second, Newton's law)
    public static final float RATE_INDOOR = HeatState.DEFAULT_RATE;
    public static final float RATE_OUTDOOR = 0.045f;
    public static final float RATE_WATER = 0.6f;

    private static volatile long serverTime, clientTime;
    private static volatile Thread serverThread;

    private Heat() {}

    // ------------------------------------------------------------------------------------------ clock

    public static void serverClock(long time) { serverTime = time; serverThread = Thread.currentThread(); }
    public static void clientClock(long time) { clientTime = time; }

    /** Game time used to evaluate item temperatures on the current thread. */
    public static long now() {
        if (Thread.currentThread() == serverThread || clientTime == 0) return serverTime;
        return clientTime;
    }

    // ------------------------------------------------------------------------------------------ temperature

    public static int get(ItemStack s) {
        if (s.isEmpty()) return AMBIENT;
        HeatState h = s.get(ModComponents.HEAT.get());
        return h == null ? AMBIENT : Math.round(h.at(now(), AMBIENT));
    }

    public static boolean isHot(ItemStack s) { return get(s) >= HOT; }

    private static float rateOf(ItemStack s) {
        HeatState h = s.get(ModComponents.HEAT.get());
        return h == null ? RATE_INDOOR : h.rate();
    }

    /** Sets the temperature now (keeping the current cooling coefficient). */
    public static void set(ItemStack s, int value) {
        if (s.isEmpty()) return;
        value = Mth.clamp(value, AMBIENT, MAX);
        if (value <= AMBIENT) s.remove(ModComponents.HEAT.get());
        else s.set(ModComponents.HEAT.get(), new HeatState(value, now(), rateOf(s)));
    }

    /** Moves the stack temperature toward target by at most rate °C. Returns true if changed. */
    public static boolean approach(ItemStack s, int target, int rate) {
        int h = get(s);
        if (h == target || (h <= AMBIENT && target <= AMBIENT)) return normalize(s);
        int n = h < target ? Math.min(target, h + rate) : Math.max(target, h - rate);
        set(s, n);
        return true;
    }

    /**
     * Tells a stack what surroundings it is in now. The temperature reached so far is kept and only the cooling
     * coefficient changes, so this is cheap and need not be called often. Returns true if the stack changed.
     */
    public static boolean setRate(ItemStack s, float rate) {
        HeatState h = s.isEmpty() ? null : s.get(ModComponents.HEAT.get());
        if (h == null) return false;
        if (normalize(s)) return true;
        if (Math.abs(h.rate() - rate) < 1e-4f && h.time() >= 0) return false;
        long t = now();
        s.set(ModComponents.HEAT.get(), new HeatState(h.at(t, AMBIENT), t, rate));
        return true;
    }

    /** Drops the heat component once an item is back at room temperature (so it stacks again). */
    public static boolean normalize(ItemStack s) {
        if (s.isEmpty() || !s.has(ModComponents.HEAT.get())) return false;
        if (get(s) <= AMBIENT + 1) { s.remove(ModComponents.HEAT.get()); return true; }
        return false;
    }

    // ------------------------------------------------------------------------------------------ surroundings

    /** Cooling coefficient at a position: outdoors, rain, cold or hot biome, water and nearby fire all matter. */
    public static float envRate(Level level, BlockPos pos, boolean inWater) {
        float mult = com.realcraft.RCConfig.COOLING_SPEED.get().floatValue();
        if (inWater || level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) return RATE_WATER * mult;
        if (!com.realcraft.RCConfig.ENV_COOLING.get()) return RATE_INDOOR * mult;
        boolean open = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY() + 1;
        float k = open ? RATE_OUTDOOR : RATE_INDOOR;
        if (open && level.isRainingAt(pos.above())) k *= 1.35f;
        float bt = level.getBiome(pos).value().getBaseTemperature();
        if (bt < 0.3f) k *= 1.6f;
        else if (bt >= 1.5f) k *= 0.75f;
        if (nearFire(level, pos)) k *= 0.4f;
        return k * mult;
    }

    /** True when fire, lava, a lit furnace, campfire or forge is within two blocks. */
    public static boolean nearFire(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            BlockState b = level.getBlockState(p);
            if (b.isAir()) continue;
            if (b.is(BlockTags.FIRE) || b.is(Blocks.LAVA) || b.is(Blocks.MAGMA_BLOCK) || b.is(Blocks.LAVA_CAULDRON)) return true;
            if (b.hasProperty(BlockStateProperties.LIT) && b.getValue(BlockStateProperties.LIT)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------ stages & colours

    public enum Stage {
        COLD(0, 0x9AB4C8), WARM(80, 0xE8A888), HOT(Heat.HOT, 0xB03020), GLOWING(Heat.GLOWING, 0xFF8A20), WHITE_HOT(Heat.WHITE_HOT, 0xFFF0B0);
        public final int from, color;
        Stage(int from, int color) { this.from = from; this.color = color; }
        public String key() { return "heat.realcraft." + name().toLowerCase(); }
    }

    public static Stage stage(int heat) {
        Stage r = Stage.COLD;
        for (Stage s : Stage.values()) if (heat >= s.from) r = s;
        return r;
    }

    private static final int[] COLD_T = {AMBIENT, 80, 300, GLOWING - 1};
    private static final int[] COLD_C = {0xFFFFFF, 0xFFF2EC, 0xFFB8A4, 0xD8604C};
    private static final int[] HOT_T = {GLOWING, 700, 850, WHITE_HOT, 1250};
    private static final int[] HOT_C = {0xB83418, 0xFF6A14, 0xFF9C38, 0xFFDC90, 0xFFFFFF};

    /**
     * Multiplier colour for an item's texture at a given temperature. Below {@link #GLOWING} the normal texture is
     * tinted (warm = slightly reddish, hot = dark red); from there on the bright glowing texture is used and tinted
     * from deep red through bright orange to yellow-white, with smooth transitions.
     */
    public static int tint(int heat) {
        return heat < GLOWING ? curve(COLD_T, COLD_C, heat) : curve(HOT_T, HOT_C, heat);
    }

    private static int curve(int[] t, int[] c, int heat) {
        if (heat <= t[0]) return c[0];
        for (int i = 1; i < t.length; i++) {
            if (heat <= t[i]) {
                float f = (heat - t[i - 1]) / (float) (t[i] - t[i - 1]);
                return lerp(c[i - 1], c[i], f);
            }
        }
        return c[c.length - 1];
    }

    private static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Colour of hot metal drawn in the world (stations, tongs). Returns -1 if it doesn't visibly glow. */
    public static int glowColor(int heat) {
        if (heat < HOT) return -1;
        return heat < GLOWING ? lerp(0x8A2A1A, 0xC03A20, (heat - HOT) / (float) (GLOWING - HOT)) : curve(HOT_T, HOT_C, heat);
    }

    /** How strongly the glow colour replaces the texture (0..1). */
    public static float glowStrength(int heat) {
        if (heat < HOT) return 0f;
        return Mth.clamp((heat - HOT) / 900f, 0.2f, 0.85f);
    }

    /** Incandescent metal is drawn full-bright. */
    public static boolean emissive(int heat) { return heat >= GLOWING; }

    // ------------------------------------------------------------------------------------------ overheating

    /** Temperature above which a metal starts to burn (grain growth, scale): forging it then lowers quality. */
    public static int burnTemp(ItemStack s) {
        String p = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (p.contains("gold")) return 1080;
        if (p.contains("brass")) return 950;
        if (p.contains("bronze")) return 1000;
        if (p.contains("copper")) return 1080;
        if (p.contains("hardened_steel") || p.contains("steel")) return 1280;
        if (p.contains("netherite")) return 1450;
        if (p.contains("glass")) return MAX;
        return 1300;
    }

    public static boolean isOverheated(ItemStack s) { return !s.isEmpty() && s.has(ModComponents.OVERHEATED.get()); }

    /** Marks the metal as burnt once it gets past its limit. Returns true when this just happened. */
    public static boolean checkOverheat(ItemStack s) {
        if (s.isEmpty() || !com.realcraft.RCConfig.OVERHEATING.get() || !s.is(com.realcraft.registry.ModTags.HEATABLE) || isOverheated(s) || get(s) <= burnTemp(s)) return false;
        s.set(ModComponents.OVERHEATED.get(), net.minecraft.util.Unit.INSTANCE);
        return true;
    }
}
