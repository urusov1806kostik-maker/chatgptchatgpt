package com.realcraft.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Liquid inside a container. id = "water", "lava", "milk", "honey" or "metal:&lt;metal id&gt;". Amount in mB.
 */
public record LiquidStack(String id, int amount) {
    public static final LiquidStack EMPTY = new LiquidStack("", 0);
    public static final Codec<LiquidStack> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(LiquidStack::id), Codec.INT.fieldOf("amount").forGetter(LiquidStack::amount)).apply(i, LiquidStack::new));
    public static final StreamCodec<ByteBuf, LiquidStack> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, LiquidStack::id, ByteBufCodecs.VAR_INT, LiquidStack::amount, LiquidStack::new);

    public boolean isEmpty() { return amount <= 0 || id.isEmpty(); }

    public LiquidStack withAmount(int a) { return a <= 0 ? EMPTY : new LiquidStack(id, a); }

    public boolean isMetal() { return id.startsWith("metal:"); }

    public String metal() { return isMetal() ? id.substring(6) : ""; }

    /** Display colour (RGB) of the liquid. */
    public int color() {
        if (isMetal()) {
            var m = com.realcraft.casting.Metal.get(metal());
            return m == null ? 0xFF8800 : m.liquidColor();
        }
        return switch (id) {
            case "water" -> 0x3F76E4;
            case "lava" -> 0xFF6A10;
            case "milk" -> 0xF4F4EE;
            case "honey" -> 0xF2A91C;
            default -> 0xFFFFFF;
        };
    }

    public boolean glows() { return isMetal() || id.equals("lava"); }
}
