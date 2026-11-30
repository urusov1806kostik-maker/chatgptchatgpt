package com.realcraft.paint;

import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.DyedItemColor;

/** What an item becomes when painted on the painter's table, using the vanilla dye palette. */
public final class PaintResults {
    private static final String[] FAMILIES = {"wool", "carpet", "bed", "banner", "terracotta", "stained_glass", "stained_glass_pane",
            "concrete_powder", "candle", "shulker_box"};

    private PaintResults() {}

    public static ItemStack paint(ItemStack in, DyeColor c) {
        if (in.isEmpty()) return ItemStack.EMPTY;
        int rgb = c.getTextureDiffuseColor() & 0xFFFFFF;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(in.getItem());
        if (id.getNamespace().equals("minecraft")) {
            String path = id.getPath();
            String fam = null;
            for (DyeColor d : DyeColor.values()) for (String f : FAMILIES) if (path.equals(d.getName() + "_" + f)) fam = f;
            if (fam == null) {
                switch (path) {
                    case "terracotta" -> fam = "terracotta";
                    case "glass" -> fam = "stained_glass";
                    case "glass_pane" -> fam = "stained_glass_pane";
                    case "candle" -> fam = "candle";
                    case "shulker_box" -> fam = "shulker_box";
                    default -> {}
                }
            }
            if (fam != null) {
                Item to = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(c.getName() + "_" + fam));
                if (to == in.getItem() || to == Items.AIR) return ItemStack.EMPTY;
                ItemStack r = in.transmuteCopy(to, 1);
                if (fam.equals("wool") || fam.equals("carpet") || fam.equals("banner")) r.set(ModComponents.WET.get(), net.minecraft.util.Unit.INSTANCE);
                return r;
            }
        }
        if (in.is(Items.SHIELD)) {
            if (in.get(DataComponents.BASE_COLOR) == c) return ItemStack.EMPTY;
            ItemStack r = in.copyWithCount(1);
            r.set(DataComponents.BASE_COLOR, c);
            return r;
        }
        if (in.has(ModComponents.TOOL_PARTS.get())) {
            var p = in.get(ModComponents.TOOL_PARTS.get());
            if (p.handleColor() == rgb) return ItemStack.EMPTY;
            ItemStack r = in.copyWithCount(1);
            r.set(ModComponents.TOOL_PARTS.get(), p.withHandleColor(rgb));
            return r;
        }
        if (in.is(ItemTags.DYEABLE) || in.is(ModItems.CLOTH.get()) || in.is(ModItems.TOOL_HANDLE.get()) || in.is(ModItems.LEATHER_STRIP.get())) {
            DyedItemColor cur = in.get(DataComponents.DYED_COLOR);
            if (cur != null && cur.rgb() == rgb) return ItemStack.EMPTY;
            ItemStack r = in.copyWithCount(1);
            r.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb, true));
            if (in.is(ModItems.CLOTH.get()) || in.is(ItemTags.DYEABLE)) r.set(ModComponents.WET.get(), net.minecraft.util.Unit.INSTANCE);
            return r;
        }
        if (in.is(ItemTags.PLANKS) || in.is(ModItems.PAINTED_PLANKS.get())) return block(ModItems.PAINTED_PLANKS.get(), c, in);
        if (in.is(ItemTags.WOODEN_DOORS) || in.is(ModItems.PAINTED_DOOR.get())) return block(ModItems.PAINTED_DOOR.get(), c, in);
        if (in.is(ModItems.CERAMIC_VASE.get())) {
            ItemStack r = new ItemStack(ModItems.CERAMIC_VASE.get());
            r.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(PaintBlocks.COLOR, c).with(PaintBlocks.COVERAGE, 3)
                    .with(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACHED, true));
            return same(in, r) ? ItemStack.EMPTY : r;
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack block(Item to, DyeColor c, ItemStack in) {
        ItemStack r = new ItemStack(to);
        r.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(PaintBlocks.COLOR, c).with(PaintBlocks.COVERAGE, 3));
        return same(in, r) ? ItemStack.EMPTY : r;
    }

    private static boolean same(ItemStack a, ItemStack b) { return ItemStack.isSameItemSameComponents(a.copyWithCount(1), b); }
}
