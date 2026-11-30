package com.realcraft.registry;

import com.realcraft.RealCraft;
import com.realcraft.recipe.WorkingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, RealCraft.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, RealCraft.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<WorkingRecipe>> WORKING =
            TYPES.register("working", () -> RecipeType.simple(RealCraft.id("working")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WorkingRecipe>> WORKING_SERIALIZER =
            SERIALIZERS.register("working", WorkingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<com.realcraft.casting.MeltingRecipe>> MELTING =
            TYPES.register("melting", () -> RecipeType.simple(RealCraft.id("melting")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.realcraft.casting.MeltingRecipe>> MELTING_SERIALIZER =
            SERIALIZERS.register("melting", com.realcraft.casting.MeltingRecipe.Serializer::new);
    public static final DeferredHolder<RecipeType<?>, RecipeType<com.realcraft.casting.CastingRecipe>> CASTING =
            TYPES.register("casting", () -> RecipeType.simple(RealCraft.id("casting")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.realcraft.casting.CastingRecipe>> CASTING_SERIALIZER =
            SERIALIZERS.register("casting", com.realcraft.casting.CastingRecipe.Serializer::new);

    private ModRecipes() {}
}
