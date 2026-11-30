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
}
