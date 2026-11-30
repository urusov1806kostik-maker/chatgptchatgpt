package com.realcraft.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The parts a custom tool was assembled from. They decide its stats and its look.
 * head: metal id; shape: head form 0..2; handle: wood id; handleColor: RGB or -1; binding/fitting/inlay: ids or "".
 */
public record ToolParts(String head, int shape, String handle, int handleColor, String binding, String fitting, String inlay) {
    public static final Codec<ToolParts> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("head").forGetter(ToolParts::head), Codec.INT.optionalFieldOf("shape", 0).forGetter(ToolParts::shape),
            Codec.STRING.optionalFieldOf("handle", "oak").forGetter(ToolParts::handle), Codec.INT.optionalFieldOf("handle_color", -1).forGetter(ToolParts::handleColor),
            Codec.STRING.optionalFieldOf("binding", "").forGetter(ToolParts::binding), Codec.STRING.optionalFieldOf("fitting", "").forGetter(ToolParts::fitting),
            Codec.STRING.optionalFieldOf("inlay", "").forGetter(ToolParts::inlay)).apply(i, ToolParts::new));
    public static final StreamCodec<ByteBuf, ToolParts> STREAM = new StreamCodec<>() {
        @Override public ToolParts decode(ByteBuf b) {
            return new ToolParts(ByteBufCodecs.STRING_UTF8.decode(b), ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.STRING_UTF8.decode(b),
                    ByteBufCodecs.INT.decode(b), ByteBufCodecs.STRING_UTF8.decode(b), ByteBufCodecs.STRING_UTF8.decode(b), ByteBufCodecs.STRING_UTF8.decode(b));
        }
        @Override public void encode(ByteBuf b, ToolParts p) {
            ByteBufCodecs.STRING_UTF8.encode(b, p.head); ByteBufCodecs.VAR_INT.encode(b, p.shape); ByteBufCodecs.STRING_UTF8.encode(b, p.handle);
            ByteBufCodecs.INT.encode(b, p.handleColor); ByteBufCodecs.STRING_UTF8.encode(b, p.binding); ByteBufCodecs.STRING_UTF8.encode(b, p.fitting);
            ByteBufCodecs.STRING_UTF8.encode(b, p.inlay);
        }
    };

    public ToolParts withHandle(String wood, int color) { return new ToolParts(head, shape, wood, color, binding, fitting, inlay); }

    public ToolParts withHandleColor(int color) { return new ToolParts(head, shape, handle, color, binding, fitting, inlay); }
}
