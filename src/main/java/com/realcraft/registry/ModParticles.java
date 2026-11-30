package com.realcraft.registry;

import com.realcraft.RealCraft;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> REGISTER = DeferredRegister.create(Registries.PARTICLE_TYPE, RealCraft.MODID);

    /** Bright bouncing forge spark. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK = REGISTER.register("spark", () -> new SimpleParticleType(false));
    /** Slow rising glowing ember from hot metal. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER = REGISTER.register("ember", () -> new SimpleParticleType(false));
    /** Soft white steam puff. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STEAM = REGISTER.register("steam", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
