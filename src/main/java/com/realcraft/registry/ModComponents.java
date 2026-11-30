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
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.realcraft.data.HeatState>> HEAT = REGISTER.registerComponentType("heat",
            b -> b.persistent(com.realcraft.data.HeatState.CODEC).networkSynchronized(com.realcraft.data.HeatState.STREAM));

    /** Package state: closed, label, sender/recipient, seal, gift wrap (contents use minecraft:container). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.realcraft.packaging.PackageInfo>> PACKAGE = REGISTER.registerComponentType("package",
            b -> b.persistent(com.realcraft.packaging.PackageInfo.CODEC).networkSynchronized(com.realcraft.packaging.PackageInfo.STREAM));

    /** Metal that was heated past its limit (burnt): it forges into lower-quality work. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> OVERHEATED = REGISTER.registerComponentType("overheated",
            b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Ingredient was ground in a mortar (required for alchemy). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> GROUND = REGISTER.registerComponentType("ground",
            b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Workpiece held by smithing tongs. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> HELD = REGISTER.registerComponentType("held",
            b -> b.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> QUALITY = REGISTER.registerComponentType("quality",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.realcraft.data.Sharpness>> SHARPNESS = REGISTER.registerComponentType("sharpness",
            b -> b.persistent(com.realcraft.data.Sharpness.CODEC).networkSynchronized(com.realcraft.data.Sharpness.STREAM));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> DRIED = REGISTER.registerComponentType("dried",
            b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> WET = REGISTER.registerComponentType("wet",
            b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.realcraft.data.LiquidStack>> LIQUID = REGISTER.registerComponentType("liquid",
            b -> b.persistent(com.realcraft.data.LiquidStack.CODEC).networkSynchronized(com.realcraft.data.LiquidStack.STREAM));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.realcraft.data.Blueprint>> BLUEPRINT = REGISTER.registerComponentType("blueprint",
            b -> b.persistent(com.realcraft.data.Blueprint.CODEC).networkSynchronized(com.realcraft.data.Blueprint.STREAM));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.realcraft.data.Engraving>> ENGRAVING = REGISTER.registerComponentType("engraving",
            b -> b.persistent(com.realcraft.data.Engraving.CODEC).networkSynchronized(com.realcraft.data.Engraving.STREAM));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.realcraft.data.ToolParts>> TOOL_PARTS = REGISTER.registerComponentType("tool_parts",
            b -> b.persistent(com.realcraft.data.ToolParts.CODEC).networkSynchronized(com.realcraft.data.ToolParts.STREAM));
    /** Gem set into a piece of jewellery / handle wood of a tool handle / dye of a paint pot. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> VARIANT = REGISTER.registerComponentType("variant",
            b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    /** Remaining uses (paint pot). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGES = REGISTER.registerComponentType("charges",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Contents of a leather pouch. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> POUCH = REGISTER.registerComponentType("pouch",
            b -> b.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding());

    private ModComponents() {}
}
