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

import java.util.List;

/**
 * Alloying inside the smelter: {"type":"realcraft:alloy","inputs":[{"metal":"copper","amount":30},{"metal":"iron","amount":10}],
 * "result":{"metal":"bronze","amount":40}}. Runs automatically while all inputs are molten together.
 */
public record AlloyRecipe(List<Part> inputs, Part result) implements Recipe<SingleRecipeInput> {
    public record Part(String metal, int amount) {
        public static final Codec<Part> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("metal").forGetter(Part::metal),
                Codec.INT.fieldOf("amount").forGetter(Part::amount)).apply(i, Part::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Part> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Part::metal,
                ByteBufCodecs.VAR_INT, Part::amount, Part::new);
    }

    public static final MapCodec<AlloyRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Part.CODEC.listOf().fieldOf("inputs").forGetter(AlloyRecipe::inputs), Part.CODEC.fieldOf("result").forGetter(AlloyRecipe::result)).apply(i, AlloyRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> STREAM_CODEC = StreamCodec.composite(
            Part.STREAM.apply(ByteBufCodecs.list()), AlloyRecipe::inputs, Part.STREAM, AlloyRecipe::result, AlloyRecipe::new);

    @Override public boolean matches(SingleRecipeInput in, Level l) { return false; }
    @Override public ItemStack assemble(SingleRecipeInput in, HolderLookup.Provider r) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { return ItemStack.EMPTY; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.ALLOY_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.ALLOY.get(); }

    public static class Serializer implements RecipeSerializer<AlloyRecipe> {
        @Override public MapCodec<AlloyRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
