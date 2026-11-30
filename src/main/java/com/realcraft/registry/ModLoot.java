package com.realcraft.registry;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realcraft.RealCraft;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModLoot {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, RealCraft.MODID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<AddItemModifier>> ADD_ITEM =
            REGISTER.register("add_item", () -> AddItemModifier.CODEC);

    /** Adds an item to a loot table result (used for plant fibre from grass). */
    public static class AddItemModifier extends LootModifier {
        public static final MapCodec<AddItemModifier> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(m -> m.item),
                com.mojang.serialization.Codec.INT.optionalFieldOf("count", 1).forGetter(m -> m.count)
        )).apply(i, AddItemModifier::new));

        private final Item item;
        private final int count;

        public AddItemModifier(LootItemCondition[] conditions, Item item, int count) {
            super(conditions);
            this.item = item;
            this.count = count;
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
            loot.add(new ItemStack(item, count));
            return loot;
        }

        @Override
        public MapCodec<? extends IGlobalLootModifier> codec() { return CODEC; }
    }

    private ModLoot() {}
}
