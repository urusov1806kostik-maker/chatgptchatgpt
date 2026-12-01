package com.realcraft.network;

import com.realcraft.RealCraft;
import com.realcraft.data.Engraving;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

/** Client → server requests. Every one is validated on the server before it changes anything. */
public final class Payloads {
    private Payloads() {}

    public record OpenAccessories() implements CustomPacketPayload {
        public static final Type<OpenAccessories> TYPE = new Type<>(RealCraft.id("open_accessories"));
        public static final StreamCodec<ByteBuf, OpenAccessories> CODEC = StreamCodec.unit(new OpenAccessories());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SelectBeltTool(int slot) implements CustomPacketPayload {
        public static final Type<SelectBeltTool> TYPE = new Type<>(RealCraft.id("select_belt_tool"));
        public static final StreamCodec<ByteBuf, SelectBeltTool> CODEC = ByteBufCodecs.VAR_INT.map(SelectBeltTool::new, SelectBeltTool::slot);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record HoldStation(BlockPos pos) implements CustomPacketPayload {
        public static final Type<HoldStation> TYPE = new Type<>(RealCraft.id("hold_station"));
        public static final StreamCodec<ByteBuf, HoldStation> CODEC = BlockPos.STREAM_CODEC.map(HoldStation::new, HoldStation::pos);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Engrave(BlockPos pos, Engraving design) implements CustomPacketPayload {
        public static final Type<Engrave> TYPE = new Type<>(RealCraft.id("engrave"));
        public static final StreamCodec<ByteBuf, Engrave> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Engrave::pos, Engraving.STREAM, Engrave::design, Engrave::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SignBlueprint(String title, boolean offhand) implements CustomPacketPayload {
        public static final Type<SignBlueprint> TYPE = new Type<>(RealCraft.id("sign_blueprint"));
        public static final StreamCodec<ByteBuf, SignBlueprint> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), SignBlueprint::title,
                ByteBufCodecs.BOOL, SignBlueprint::offhand, SignBlueprint::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        public InteractionHand hand() { return offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND; }
    }

    /** Client → server: one stroke of the skill mini-game on the station at pos, with the hit accuracy 0..1. */
    public record MinigameStroke(net.minecraft.core.BlockPos pos, float accuracy) implements CustomPacketPayload {
        public static final Type<MinigameStroke> TYPE = new Type<>(RealCraft.id("minigame_stroke"));
        public static final StreamCodec<ByteBuf, MinigameStroke> CODEC = StreamCodec.composite(net.minecraft.core.BlockPos.STREAM_CODEC, MinigameStroke::pos,
                ByteBufCodecs.FLOAT, MinigameStroke::accuracy, MinigameStroke::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    @SuppressWarnings("unused") private static RegistryFriendlyByteBuf x() { return null; }
}
