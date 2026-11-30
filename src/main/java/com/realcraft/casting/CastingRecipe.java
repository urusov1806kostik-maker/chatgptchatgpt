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
 * Casting-table recipe: molten metal poured from a faucet into a mold.
 * {"type":"realcraft:casting","mold":{"item":"realcraft:ingot_mold"},"metal":"iron","amount":100,"result":{"id":"minecraft:iron_ingot"},"time":40}
 */
public record CastingRecipe(Ingredient mold, String metal, int amount, ItemStack result, int time, boolean hot) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<CastingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("mold").forGetter(CastingRecipe::mold),
            Codec.STRING.fieldOf("metal").forGetter(CastingRecipe::metal),
            Codec.INT.fieldOf("amount").forGetter(CastingRecipe::amount),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CastingRecipe::result),
            Codec.INT.optionalFieldOf("time", 40).forGetter(CastingRecipe::time),
            Codec.BOOL.optionalFieldOf("hot", true).forGetter(CastingRecipe::hot)
    ).apply(i, CastingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CastingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CastingRecipe::mold,
            ByteBufCodecs.STRING_UTF8, CastingRecipe::metal,
            ByteBufCodecs.VAR_INT, CastingRecipe::amount,
            ItemStack.STREAM_CODEC, CastingRecipe::result,
            ByteBufCodecs.VAR_INT, CastingRecipe::time,
            ByteBufCodecs.BOOL, CastingRecipe::hot,
            CastingRecipe::new);

    @Override public boolean matches(SingleRecipeInput in, Level level) { return mold.test(in.item()); }
    @Override public ItemStack assemble(SingleRecipeInput in, HolderLookup.Provider r) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { return result; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.CASTING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.CASTING.get(); }

    public static class Serializer implements RecipeSerializer<CastingRecipe> {
        @Override public MapCodec<CastingRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, CastingRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
