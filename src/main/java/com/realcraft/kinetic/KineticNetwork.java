package com.realcraft.kinetic;

import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;

/**
 * Solves mechanical networks: flood-fills connected parts (axial links, meshing gears, belts), sums supply and demand,
 * and gives everyone the same speed with the correct turning direction. Recomputed only when something changes.
 */
@EventBusSubscriber(modid = RealCraft.MODID)
public final class KineticNetwork {
    public static final float BASE_SPEED = 16f;
    private static final Map<Level, Set<BlockPos>> QUEUE = new WeakHashMap<>();

    private KineticNetwork() {}

    public static void schedule(Level level, BlockPos pos) {
        QUEUE.computeIfAbsent(level, l -> new HashSet<>()).add(pos.immutable());
        for (Direction d : Direction.values()) QUEUE.get(level).add(pos.relative(d).immutable());
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        Set<BlockPos> q = QUEUE.get(level);
        if (q == null || q.isEmpty()) return;
        Set<BlockPos> done = new HashSet<>();
        for (BlockPos start : new ArrayList<>(q)) {
            if (done.contains(start)) continue;
            if (!(level.getBlockEntity(start) instanceof KineticBlockEntity)) continue;
            solve(level, start, done);
        }
        q.clear();
    }

    /** Neighbours of a part with relative turning sign (+1 same, -1 opposite). */
    static List<Map.Entry<BlockPos, Integer>> links(Level level, BlockPos pos, KineticBlockEntity be) {
        List<Map.Entry<BlockPos, Integer>> out = new ArrayList<>();
        var st = be.getBlockState();
        KineticBlock kb = be.kineticBlock();
        for (Direction d : Direction.values()) {
            BlockPos np = pos.relative(d);
            if (!(level.getBlockEntity(np) instanceof KineticBlockEntity n)) continue;
            var ns = n.getBlockState();
            KineticBlock nk = n.kineticBlock();
            if (kb.connects(st, d) && nk.connects(ns, d.getOpposite())) out.add(Map.entry(np, 1));
            else if (kb.isGear(st) && nk.isGear(ns) && kb.axis(st) == nk.axis(ns) && d.getAxis() != kb.axis(st)) out.add(Map.entry(np, -1));
        }
        if (be.beltLink() != null && level.getBlockEntity(be.beltLink()) instanceof KineticBlockEntity o && pos.equals(o.beltLink())) out.add(Map.entry(be.beltLink(), 1));
        return out;
    }

    public static void solve(Level level, BlockPos start, Set<BlockPos> done) {
        Map<BlockPos, Integer> sign = new HashMap<>();
        Deque<BlockPos> dq = new ArrayDeque<>();
        sign.put(start, 1);
        dq.add(start);
        boolean jam = false;
        int supply = 0, demand = 0;
        while (!dq.isEmpty() && sign.size() < 512) {
            BlockPos p = dq.poll();
            if (!(level.getBlockEntity(p) instanceof KineticBlockEntity be)) continue;
            supply += be.supply();
            demand += be.demand();
            for (var l : links(level, p, be)) {
                int s = sign.get(p) * l.getValue();
                Integer prev = sign.get(l.getKey());
                if (prev == null) { sign.put(l.getKey(), s); dq.add(l.getKey()); }
                else if (prev != s) jam = true;
            }
        }
        boolean over = supply > 0 && supply < demand;
        float speed = (jam || supply <= 0 || over) ? 0 : BASE_SPEED * RCConfig.MACHINE_SPEED.get().floatValue();
        for (var en : sign.entrySet()) {
            done.add(en.getKey());
            if (level.getBlockEntity(en.getKey()) instanceof KineticBlockEntity be) be.setSpeed(speed * en.getValue(), over || jam);
        }
    }
}
