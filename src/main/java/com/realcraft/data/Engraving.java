package com.realcraft.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/** Engraved text and a 16×16 one-bit pixel picture (4 longs = 256 bits, small enough to sync cheaply). */
public record Engraving(String text, List<Long> bits) {
    public static final int SIZE = 16;
    public static final int MAX_TEXT = 20;
    public static final Codec<Engraving> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("text", "").forGetter(Engraving::text),
            Codec.LONG.listOf().optionalFieldOf("bits", List.of(0L, 0L, 0L, 0L)).forGetter(Engraving::bits)).apply(i, Engraving::new));
    public static final StreamCodec<ByteBuf, Engraving> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Engraving::text,
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(4)), Engraving::bits, Engraving::new);

    public boolean pixel(int x, int y) {
        int i = y * SIZE + x;
        if (bits.size() < 4) return false;
        return (bits.get(i >> 6) >>> (i & 63) & 1L) != 0;
    }

    public static Engraving of(String text, boolean[] px) {
        long[] b = new long[4];
        for (int i = 0; i < 256 && i < px.length; i++) if (px[i]) b[i >> 6] |= 1L << (i & 63);
        List<Long> l = new ArrayList<>();
        for (long v : b) l.add(v);
        String t = text == null ? "" : text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT) : text;
        return new Engraving(t, l);
    }

    /** Server-side validation of client data. */
    public Engraving sanitized() {
        List<Long> l = new ArrayList<>(bits);
        while (l.size() < 4) l.add(0L);
        String t = text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT) : text;
        t = t.replaceAll("[\\p{Cntrl}§]", "");
        return new Engraving(t, l.subList(0, 4));
    }

    public boolean isBlank() { return text.isBlank() && bits.stream().allMatch(v -> v == 0L); }
}
