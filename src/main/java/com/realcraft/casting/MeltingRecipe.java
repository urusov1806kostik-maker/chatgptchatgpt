package com.realcraft.casting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realcraft.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/**
 * Smelter recipe: {"type":"realcraft:melting","input":{"item":"minecraft:iron_ingot"},"metal":"iron","amount":100,"time":60}
 */
public record MeltingRecipe(Ingredient input, String metal, int amount, int time) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<MeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("input").forGetter(MeltingRecipe::input),
            Codec.STRING.fieldOf("metal").forGetter(MeltingRecipe::metal),
            Codec.INT.fieldOf("amount").forGetter(MeltingRecipe::amount),
            Codec.INT.optionalFieldOf("time", 60).forGetter(MeltingRecipe::time)
    ).apply(i, MeltingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeltingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, MeltingRecipe::input,
            ByteBufCodecs.STRING_UTF8, MeltingRecipe::metal,
            ByteBufCodecs.VAR_INT, MeltingRecipe::amount,
            ByteBufCodecs.VAR_INT, MeltingRecipe::time,
            MeltingRecipe::new);

    @Override public boolean matches(SingleRecipeInput in, Level level) { return input.test(in.item()); }
    @Override public ItemStack assemble(SingleRecipeInput in, HolderLookup.Provider r) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { return ItemStack.EMPTY; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.MELTING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.MELTING.get(); }

    public static class Serializer implements RecipeSerializer<MeltingRecipe> {
        @Override public MapCodec<MeltingRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, MeltingRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
