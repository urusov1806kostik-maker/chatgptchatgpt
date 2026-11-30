package com.realcraft.data;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Temperature of an item, stored lazily: the temperature {@code temp} (°C) it had at game time {@code time}, and the
 * Newtonian cooling coefficient {@code rate} (per second) of the place it is in. The current temperature is computed
 * on read, so nothing has to tick while an item cools in a chest, a pocket, an unloaded chunk or after a relog.
 * Older worlds stored a plain integer; that is still accepted.
 */
public record HeatState(float temp, long time, float rate) {
    public static final float DEFAULT_RATE = 0.03f;

    private static final Codec<HeatState> RECORD = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("t").forGetter(HeatState::temp), Codec.LONG.optionalFieldOf("at", -1L).forGetter(HeatState::time),
            Codec.FLOAT.optionalFieldOf("k", DEFAULT_RATE).forGetter(HeatState::rate)).apply(i, HeatState::new));
    public static final Codec<HeatState> CODEC = Codec.either(Codec.INT, RECORD).xmap(
            e -> e.map(t -> new HeatState(t, -1L, DEFAULT_RATE), r -> r), Either::right);
    public static final StreamCodec<ByteBuf, HeatState> STREAM = StreamCodec.composite(ByteBufCodecs.FLOAT, HeatState::temp,
            ByteBufCodecs.VAR_LONG, HeatState::time, ByteBufCodecs.FLOAT, HeatState::rate, HeatState::new);

    /** Temperature at game time {@code now} for the given ambient temperature. */
    public float at(long now, float ambient) {
        if (time < 0 || now <= time || temp <= ambient) return Math.max(ambient, temp);
        double dt = (now - time) / 20.0;
        return (float) (ambient + (temp - ambient) * Math.exp(-rate * dt));
    }
}
