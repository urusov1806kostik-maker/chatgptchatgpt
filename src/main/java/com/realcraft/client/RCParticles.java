package com.realcraft.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Forge sparks, glowing embers and steam. */
public final class RCParticles {
    private RCParticles() {}

    public static class Spark extends TextureSheetParticle {
        private final SpriteSet sprites;

        Spark(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z, vx, vy, vz);
            this.sprites = sprites;
            this.xd = vx + (random.nextDouble() - 0.5) * 0.12;
            this.yd = Math.abs(vy) * 0.6 + 0.08 + random.nextDouble() * 0.12;
            this.zd = vz + (random.nextDouble() - 0.5) * 0.12;
            this.gravity = 0.9f;
            this.friction = 0.96f;
            this.lifetime = 10 + random.nextInt(14);
            this.quadSize = 0.035f + random.nextFloat() * 0.03f;
            this.hasPhysics = true;
            setColor(1f, 0.75f + random.nextFloat() * 0.25f, 0.25f);
            setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            if (onGround) { yd = 0.12 * random.nextDouble(); xd *= 0.6; zd *= 0.6; }
            float t = (float) age / lifetime;
            setColor(1f, Mth.lerp(t, 0.9f, 0.3f), Mth.lerp(t, 0.4f, 0.05f));
            setSpriteFromAge(sprites);
        }

        @Override public int getLightColor(float partial) { return 0xF000F0; }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_OPAQUE; }
        @Override public float getQuadSize(float partial) { return quadSize * (1f - ((float) age + partial) / lifetime * 0.5f); }
    }

    public static class Ember extends TextureSheetParticle {
        Ember(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
            super(level, x, y, z, 0, 0, 0);
            this.xd = (random.nextDouble() - 0.5) * 0.01;
            this.yd = 0.015 + random.nextDouble() * 0.02;
            this.zd = (random.nextDouble() - 0.5) * 0.01;
            this.gravity = -0.01f;
            this.lifetime = 25 + random.nextInt(25);
            this.quadSize = 0.025f + random.nextFloat() * 0.02f;
            setColor(1f, 0.55f, 0.15f);
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            float flick = 0.7f + 0.3f * Mth.sin(age * 0.8f);
            setColor(flick, 0.45f * flick, 0.1f);
            alpha = 1f - (float) age / lifetime;
        }

        @Override public int getLightColor(float partial) { return 0xF000F0; }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }

    public static class Steam extends TextureSheetParticle {
        private final SpriteSet sprites;

        Steam(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z, 0, 0, 0);
            this.sprites = sprites;
            this.xd = vx * 0.5 + (random.nextDouble() - 0.5) * 0.02;
            this.yd = 0.04 + random.nextDouble() * 0.03;
            this.zd = vz * 0.5 + (random.nextDouble() - 0.5) * 0.02;
            this.gravity = -0.02f;
            this.friction = 0.92f;
            this.lifetime = 20 + random.nextInt(15);
            this.quadSize = 0.12f + random.nextFloat() * 0.1f;
            float g = 0.9f + random.nextFloat() * 0.1f;
            setColor(g, g, g);
            this.alpha = 0.55f;
            setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            setSpriteFromAge(sprites);
            alpha = 0.55f * (1f - (float) age / lifetime);
        }

        @Override public float getQuadSize(float partial) { return quadSize * (1f + ((float) age + partial) / lifetime * 1.5f); }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }

    public record SparkProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            return new Spark(l, x, y, z, vx, vy, vz, sprites);
        }
    }

    public record EmberProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            return new Ember(l, x, y, z, sprites);
        }
    }

    public record SteamProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            return new Steam(l, x, y, z, vx, vy, vz, sprites);
        }
    }
}
