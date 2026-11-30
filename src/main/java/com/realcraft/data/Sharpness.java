package com.realcraft.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A sharpened edge: charges are used up by mining/hitting; repaired = durability restored since the last real repair. */
public record Sharpness(int charges, int repaired) {
    public static final int MAX_CHARGES = 64;
    public static final Codec<Sharpness> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("charges").forGetter(Sharpness::charges), Codec.INT.fieldOf("repaired").forGetter(Sharpness::repaired)).apply(i, Sharpness::new));
    public static final StreamCodec<ByteBuf, Sharpness> STREAM = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sharpness::charges, ByteBufCodecs.VAR_INT, Sharpness::repaired, Sharpness::new);
}
