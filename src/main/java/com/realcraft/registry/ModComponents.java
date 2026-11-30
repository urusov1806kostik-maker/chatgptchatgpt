package com.realcraft.registry;

import com.mojang.serialization.Codec;
import com.realcraft.RealCraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents REGISTER = DeferredRegister.createDataComponents(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, RealCraft.MODID);

    /** Item temperature in °C. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HEAT = REGISTER.registerComponentType("heat",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Ingredient was ground in a mortar (required for alchemy). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> GROUND = REGISTER.registerComponentType("ground",
            b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Workpiece held by smithing tongs. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> HELD = REGISTER.registerComponentType("held",
            b -> b.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding());

    private ModComponents() {}
}
