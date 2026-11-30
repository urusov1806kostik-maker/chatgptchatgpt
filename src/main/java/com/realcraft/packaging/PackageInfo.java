package com.realcraft.packaging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Everything about a package except its contents: closed or not, label, sender and recipient, seal and gift wrapping. */
public record PackageInfo(boolean closed, String label, String sender, String recipient, String seal, boolean sealBroken, int gift) {
    public static final PackageInfo EMPTY = new PackageInfo(false, "", "", "", "", false, -1);
    public static final int MAX_LABEL = 24, MAX_NAME = 16;

    public static final Codec<PackageInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("closed", false).forGetter(PackageInfo::closed),
            Codec.STRING.optionalFieldOf("label", "").forGetter(PackageInfo::label),
            Codec.STRING.optionalFieldOf("sender", "").forGetter(PackageInfo::sender),
            Codec.STRING.optionalFieldOf("recipient", "").forGetter(PackageInfo::recipient),
            Codec.STRING.optionalFieldOf("seal", "").forGetter(PackageInfo::seal),
            Codec.BOOL.optionalFieldOf("seal_broken", false).forGetter(PackageInfo::sealBroken),
            Codec.INT.optionalFieldOf("gift", -1).forGetter(PackageInfo::gift)).apply(i, PackageInfo::new));
    public static final StreamCodec<ByteBuf, PackageInfo> STREAM = new StreamCodec<>() {
        @Override public PackageInfo decode(ByteBuf b) {
            return new PackageInfo(b.readBoolean(), ByteBufCodecs.STRING_UTF8.decode(b), ByteBufCodecs.STRING_UTF8.decode(b), ByteBufCodecs.STRING_UTF8.decode(b),
                    ByteBufCodecs.STRING_UTF8.decode(b), b.readBoolean(), ByteBufCodecs.VAR_INT.decode(b));
        }
        @Override public void encode(ByteBuf b, PackageInfo p) {
            b.writeBoolean(p.closed);
            ByteBufCodecs.STRING_UTF8.encode(b, p.label);
            ByteBufCodecs.STRING_UTF8.encode(b, p.sender);
            ByteBufCodecs.STRING_UTF8.encode(b, p.recipient);
            ByteBufCodecs.STRING_UTF8.encode(b, p.seal);
            b.writeBoolean(p.sealBroken);
            ByteBufCodecs.VAR_INT.encode(b, p.gift);
        }
    };

    public boolean sealed() { return !seal.isEmpty() && !sealBroken; }
    public boolean isDefault() { return equals(EMPTY); }
}
