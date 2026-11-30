package com.realcraft.repair;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realcraft.recipe.WorkingRecipe;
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
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.List;
import java.util.Optional;

/**
 * Physical repair of a damaged item on a station. The item itself is kept (enchantments, name, engraving survive).
 * {"type":"realcraft:repair","station":"carpenter_table","target":{"tag":"minecraft:pickaxes"},"materials":[{"item":"realcraft:tool_handle"}],
 *  "tool":{"tag":"realcraft:tools/hammers"},"action":"join","work":4,"repair":0.25,"replace_handle":true}
 */
public record RepairRecipe(StationType station, Ingredient target, List<SizedIngredient> materials, Optional<Ingredient> tool, WorkAction action,
                           float work, float repair, boolean replaceHandle) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<RepairRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            StationType.CODEC.fieldOf("station").forGetter(RepairRecipe::station),
            Ingredient.CODEC_NONEMPTY.fieldOf("target").forGetter(RepairRecipe::target),
            WorkingRecipe.SIZED.listOf().fieldOf("materials").forGetter(RepairRecipe::materials),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("tool").forGetter(RepairRecipe::tool),
            WorkAction.CODEC.optionalFieldOf("action", WorkAction.JOIN).forGetter(RepairRecipe::action),
            Codec.FLOAT.optionalFieldOf("work", 4f).forGetter(RepairRecipe::work),
            Codec.FLOAT.optionalFieldOf("repair", 0.25f).forGetter(RepairRecipe::repair),
            Codec.BOOL.optionalFieldOf("replace_handle", false).forGetter(RepairRecipe::replaceHandle)).apply(i, RepairRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, RepairRecipe> STREAM_CODEC = StreamCodec.of((b, r) -> {
        b.writeEnum(r.station);
        Ingredient.CONTENTS_STREAM_CODEC.encode(b, r.target);
        SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(b, r.materials);
        ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).encode(b, r.tool);
        b.writeEnum(r.action);
        b.writeFloat(r.work);
        b.writeFloat(r.repair);
        b.writeBoolean(r.replaceHandle);
    }, b -> new RepairRecipe(b.readEnum(StationType.class), Ingredient.CONTENTS_STREAM_CODEC.decode(b), SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(b),
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).decode(b), b.readEnum(WorkAction.class), b.readFloat(), b.readFloat(), b.readBoolean()));

    @Override public boolean matches(SingleRecipeInput in, Level l) { return target.test(in.item()); }
    @Override public ItemStack assemble(SingleRecipeInput in, HolderLookup.Provider r) { return in.item().copy(); }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { ItemStack[] it = target.getItems(); return it.length > 0 ? it[0] : ItemStack.EMPTY; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.REPAIR_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.REPAIR.get(); }

    public static class Serializer implements RecipeSerializer<RepairRecipe> {
        @Override public MapCodec<RepairRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, RepairRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
