package com.realcraft.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realcraft.registry.ModRecipes;
import com.realcraft.station.Heat;
import com.realcraft.station.StationType;
import com.realcraft.station.WorkAction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data-driven physical crafting recipe ("type": "realcraft:working").
 *
 * <pre>
 * {
 *   "type": "realcraft:working",
 *   "station": "chopping_stump",
 *   "ingredients": [ {"tag": "minecraft:oak_logs", "count": 1} ],
 *   "tool": {"tag": "minecraft:axes"},          // optional, omitted = bare hands
 *   "action": "chop",
 *   "work": 4,                                  // tool strokes (scaled by tool efficiency)
 *   "time": 0,                                  // passive ticks for heated stations
 *   "heat": 0,                                  // minimum workpiece temperature in °C
 *   "result": {"id": "minecraft:oak_planks", "count": 4}
 * }
 * </pre>
 */
public record WorkingRecipe(StationType station, List<SizedIngredient> ingredients, Optional<Ingredient> tool,
                            WorkAction action, float work, int time, int heat, ItemStack result, String category)
        implements Recipe<StationInput> {

    public static final Codec<SizedIngredient> SIZED = Codec.withAlternative(SizedIngredient.FLAT_CODEC, SizedIngredient.NESTED_CODEC);

    public static final MapCodec<WorkingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            StationType.CODEC.fieldOf("station").forGetter(WorkingRecipe::station),
            SIZED.listOf().fieldOf("ingredients").forGetter(WorkingRecipe::ingredients),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("tool").forGetter(WorkingRecipe::tool),
            WorkAction.CODEC.optionalFieldOf("action", WorkAction.ASSEMBLE).forGetter(WorkingRecipe::action),
            Codec.FLOAT.optionalFieldOf("work", 4f).forGetter(WorkingRecipe::work),
            Codec.INT.optionalFieldOf("time", 0).forGetter(WorkingRecipe::time),
            Codec.INT.optionalFieldOf("heat", 0).forGetter(WorkingRecipe::heat),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(WorkingRecipe::result),
            Codec.STRING.optionalFieldOf("category", "").forGetter(WorkingRecipe::category)
    ).apply(i, WorkingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WorkingRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, r) -> {
                buf.writeEnum(r.station);
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.ingredients);
                ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).encode(buf, r.tool);
                buf.writeEnum(r.action);
                buf.writeFloat(r.work);
                buf.writeVarInt(r.time);
                buf.writeVarInt(r.heat);
                ItemStack.STREAM_CODEC.encode(buf, r.result);
                buf.writeUtf(r.category);
            },
            buf -> new WorkingRecipe(
                    buf.readEnum(StationType.class),
                    SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).decode(buf),
                    buf.readEnum(WorkAction.class),
                    buf.readFloat(), buf.readVarInt(), buf.readVarInt(),
                    ItemStack.STREAM_CODEC.decode(buf),
                    buf.readUtf()));

    /**
     * How many times this recipe can be performed at once with the given station contents.
     * Every stack must be usable by the recipe (no foreign items) and the requirements must be met at least once.
     */
    public int maxBatch(List<ItemStack> stacks) {
        if (stacks.isEmpty()) return 0;
        for (ItemStack s : stacks) {
            boolean used = false;
            for (SizedIngredient ing : ingredients) if (ing.ingredient().test(s)) { used = true; break; }
            if (!used) return 0;
            if (heat <= 0 && Heat.isHot(s)) return 0;
            if (s.has(com.realcraft.registry.ModComponents.WET.get()) && station != StationType.DRYING_RACK) return 0;      // can't assemble glowing metal with bare hands
            if (heat > 0 && Heat.get(s) < heat && time <= 0) return 0;
        }
        int estimate = Integer.MAX_VALUE;
        for (SizedIngredient ing : ingredients) {
            int avail = 0;
            for (ItemStack s : stacks) if (ing.ingredient().test(s)) avail += s.getCount();
            estimate = Math.min(estimate, avail / Math.max(1, ing.count()));
        }
        for (int k = estimate; k > 0; k--) if (feasible(stacks, k)) return k;
        return 0;
    }

    private boolean feasible(List<ItemStack> stacks, int k) {
        int[] left = new int[stacks.size()];
        for (int i = 0; i < left.length; i++) left[i] = stacks.get(i).getCount();
        for (SizedIngredient ing : ingredients) {
            int need = ing.count() * k;
            for (int i = 0; i < left.length && need > 0; i++) {
                if (left[i] > 0 && ing.ingredient().test(stacks.get(i))) {
                    int take = Math.min(left[i], need);
                    left[i] -= take;
                    need -= take;
                }
            }
            if (need > 0) return false;
        }
        return true;
    }

    @Override
    public boolean matches(StationInput input, Level level) { return maxBatch(input.stacks()) > 0; }

    @Override
    public ItemStack assemble(StationInput input, HolderLookup.Provider registries) { return result.copy(); }

    @Override
    public boolean canCraftInDimensions(int w, int h) { return true; }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) { return result; }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (SizedIngredient s : ingredients) list.add(s.ingredient());
        return list;
    }

    public List<ItemStack> displayInputs(SizedIngredient s) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack st : s.getItems()) out.add(st);
        return out;
    }

    @Override public boolean isSpecial() { return false; }
    @Override public boolean showNotification() { return false; }
    @Override public String getGroup() { return category; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.WORKING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.WORKING.get(); }

    public static class Serializer implements RecipeSerializer<WorkingRecipe> {
        @Override public MapCodec<WorkingRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, WorkingRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
