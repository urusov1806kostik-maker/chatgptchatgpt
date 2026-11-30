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

    private ModRecipes() {}
}
