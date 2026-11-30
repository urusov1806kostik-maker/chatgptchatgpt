package com.realcraft.storage;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;

import java.util.Locale;
import java.util.function.Predicate;

/** Decorative/functional storage. Every placed item is drawn as a 3D object. */
public enum StorageType implements net.minecraft.util.StringRepresentable {
    TOOL_RACK(4, true, s -> s.getMaxStackSize() == 1 && (s.getItem() instanceof TieredItem || s.getItem() instanceof com.realcraft.item.RealToolItem
            || s.getItem() instanceof ShearsItem || s.getItem() instanceof com.realcraft.item.TongsItem || s.isDamageableItem())),
    SHELF(4, true, s -> true),
    SWORD_STAND(2, false, s -> s.getItem() instanceof SwordItem || s.is(ItemTags.SWORDS) || s.getItem() instanceof TridentItem),
    TOOL_STAND(4, false, s -> s.getMaxStackSize() == 1 && s.isDamageableItem()),
    PARTS_CRATE(9, false, s -> s.getMaxStackSize() > 1 && !(s.getItem() instanceof BlockItem)),
    PRODUCE_BASKET(4, false, s -> s.has(net.minecraft.core.component.DataComponents.FOOD) || s.is(ItemTags.VILLAGER_PLANTABLE_SEEDS)),
    WOOD_RACK(6, false, s -> s.is(ItemTags.LOGS) || s.is(ItemTags.PLANKS) || s.is(net.minecraft.world.item.Items.STICK)
            || s.is(com.realcraft.registry.ModItems.SEASONED_TIMBER.get())),
    INGOT_RACK(8, false, s -> s.is(net.neoforged.neoforge.common.Tags.Items.INGOTS) || s.getItem().toString().endsWith("_ingot")),
    CLOTHES_HOOK(2, true, s -> s.getItem() instanceof ArmorItem || s.is(com.realcraft.registry.ModItems.CLOTH.get())
            || s.is(Items.LEATHER) || s.getItem() instanceof com.realcraft.accessory.BeltItem || s.is(ItemTags.BANNERS));

    public final int slots;
    public final boolean wall;
    public final Predicate<ItemStack> filter;

    StorageType(int slots, boolean wall, Predicate<ItemStack> filter) {
        this.slots = slots;
        this.wall = wall;
        this.filter = filter;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    @Override public String getSerializedName() { return id(); }
}
