package com.realcraft.repair;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realcraft.registry.ModRecipes;
import com.realcraft.station.StationType;
import com.realcraft.station.WorkAction;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Physical disassembly: {"type":"realcraft:disassembly","station":"carpenter_table","input":{"item":"minecraft:iron_pickaxe"},
 * "tool":{"tag":"realcraft:tools/hammers"},"action":"split","work":4,"results":[{"id":"realcraft:iron_pickaxe_head"},{"id":"minecraft:stick"}]}
 * Returned amounts scale with the item's remaining durability, so a part never yields more than went in.
 */
public record DisassemblyRecipe(StationType station, Ingredient input, Optional<Ingredient> tool, WorkAction action, float work, List<ItemStack> results)
        implements Recipe<SingleRecipeInput> {
    public static final MapCodec<DisassemblyRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            StationType.CODEC.fieldOf("station").forGetter(DisassemblyRecipe::station),
            Ingredient.CODEC_NONEMPTY.fieldOf("input").forGetter(DisassemblyRecipe::input),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("tool").forGetter(DisassemblyRecipe::tool),
            WorkAction.CODEC.optionalFieldOf("action", WorkAction.SPLIT).forGetter(DisassemblyRecipe::action),
            Codec.FLOAT.optionalFieldOf("work", 4f).forGetter(DisassemblyRecipe::work),
            ItemStack.STRICT_CODEC.listOf().fieldOf("results").forGetter(DisassemblyRecipe::results)).apply(i, DisassemblyRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, DisassemblyRecipe> STREAM_CODEC = StreamCodec.of((b, r) -> {
        b.writeEnum(r.station);
        Ingredient.CONTENTS_STREAM_CODEC.encode(b, r.input);
        ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).encode(b, r.tool);
        b.writeEnum(r.action);
        b.writeFloat(r.work);
        ItemStack.LIST_STREAM_CODEC.encode(b, r.results);
    }, b -> new DisassemblyRecipe(b.readEnum(StationType.class), Ingredient.CONTENTS_STREAM_CODEC.decode(b),
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).decode(b), b.readEnum(WorkAction.class), b.readFloat(), ItemStack.LIST_STREAM_CODEC.decode(b)));

    @Override public boolean matches(SingleRecipeInput in, Level l) { return input.test(in.item()); }
    @Override public ItemStack assemble(SingleRecipeInput in, HolderLookup.Provider r) { return results.isEmpty() ? ItemStack.EMPTY : results.get(0).copy(); }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { return results.isEmpty() ? ItemStack.EMPTY : results.get(0); }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.DISASSEMBLY_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.DISASSEMBLY.get(); }

    public static class Serializer implements RecipeSerializer<DisassemblyRecipe> {
        @Override public MapCodec<DisassemblyRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, DisassemblyRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
