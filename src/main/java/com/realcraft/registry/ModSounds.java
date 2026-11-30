package com.realcraft.registry;

import com.realcraft.RealCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.Map;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(Registries.SOUND_EVENT, RealCraft.MODID);
    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> BY_NAME = new HashMap<>();

    public static final String[] NAMES = {
            "chop", "saw", "plane", "drill", "carve", "join", "forge_hit", "chisel", "crush", "polish",
            "cut", "knead", "roll", "mix", "grind", "mill", "weave", "sew", "shape", "paint", "assemble",
            "bind", "sizzle", "bubble", "quench", "bellows", "complete", "place", "take", "forge_roar"
    };

    static {
        for (String n : NAMES) {
            BY_NAME.put(n, REGISTER.register("station." + n, () -> SoundEvent.createVariableRangeEvent(RealCraft.id("station." + n))));
        }
    }

    public static SoundEvent get(String name) {
        DeferredHolder<SoundEvent, SoundEvent> h = BY_NAME.get(name);
        return h == null ? BY_NAME.get("assemble").get() : h.get();
    }

    private ModSounds() {}
}
