package com.realcraft.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A drawn blueprint: which recipe, for which station, its title and the signing author. */
public record Blueprint(String recipe, String station, String title, String author) {
    public static final Codec<Blueprint> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("recipe").forGetter(Blueprint::recipe), Codec.STRING.fieldOf("station").forGetter(Blueprint::station),
            Codec.STRING.optionalFieldOf("title", "").forGetter(Blueprint::title), Codec.STRING.optionalFieldOf("author", "").forGetter(Blueprint::author)
    ).apply(i, Blueprint::new));
    public static final StreamCodec<ByteBuf, Blueprint> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Blueprint::recipe,
            ByteBufCodecs.STRING_UTF8, Blueprint::station, ByteBufCodecs.STRING_UTF8, Blueprint::title, ByteBufCodecs.STRING_UTF8, Blueprint::author, Blueprint::new);
}
