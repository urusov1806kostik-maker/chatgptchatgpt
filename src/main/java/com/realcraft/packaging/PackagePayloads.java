package com.realcraft.packaging;

import com.realcraft.RealCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Network messages of the packaging system. */
public final class PackagePayloads {
    private PackagePayloads() {}

    /** Client → server: write a shipping label (text + recipient) onto the closed package at pos. */
    public record Label(BlockPos pos, String label, String recipient) implements CustomPacketPayload {
        public static final Type<Label> TYPE = new Type<>(RealCraft.id("package_label"));
        public static final StreamCodec<ByteBuf, Label> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Label::pos,
                ByteBufCodecs.stringUtf8(64), Label::label, ByteBufCodecs.stringUtf8(32), Label::recipient, Label::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server → client: the package a boat/minecart is carrying (empty = none). */
    public record Cargo(int entityId, ItemStack stack) implements CustomPacketPayload {
        public static final Type<Cargo> TYPE = new Type<>(RealCraft.id("cargo"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cargo> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Cargo::entityId,
                ItemStack.OPTIONAL_STREAM_CODEC, Cargo::stack, Cargo::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
