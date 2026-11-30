package com.realcraft.network;

import com.realcraft.RealCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Server → clients: what a player wears (belt, tools on it, pouch, jewellery), for rendering on the player model. */
public record SyncAccessoriesPayload(int entityId, List<ItemStack> items) implements CustomPacketPayload {
    public static final Type<SyncAccessoriesPayload> TYPE = new Type<>(RealCraft.id("sync_accessories"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAccessoriesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncAccessoriesPayload::entityId, ItemStack.OPTIONAL_LIST_STREAM_CODEC, SyncAccessoriesPayload::items, SyncAccessoriesPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /** Sends only to clients that have RealCraft installed (vanilla clients and fake players are skipped). */
    public static void send(net.minecraft.server.level.ServerPlayer target, SyncAccessoriesPayload msg) {
        if (target.connection != null && target.connection.hasChannel(TYPE))
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(target, msg);
    }

    /** The wearer and every nearby player who can see them. */
    public static void broadcast(net.minecraft.server.level.ServerPlayer about, SyncAccessoriesPayload msg) {
        for (net.minecraft.server.level.ServerPlayer p : about.serverLevel().players())
            if (p == about || p.distanceToSqr(about) < 160 * 160) send(p, msg);
    }
}
