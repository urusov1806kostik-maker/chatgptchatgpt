package com.realcraft.registry;

import com.realcraft.RealCraft;
import com.realcraft.item.*;
import com.realcraft.station.StationType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RealCraft.MODID);
    public static final List<DeferredItem<? extends Item>> ALL = new ArrayList<>();
    public static final Map<StationType, DeferredItem<BlockItem>> STATIONS = new EnumMap<>(StationType.class);

    static {
        for (StationType t : StationType.values()) {
            if (t == StationType.GROUND_SPOT) continue;
            DeferredItem<BlockItem> it = ITEMS.registerSimpleBlockItem(ModBlocks.STATIONS.get(t));
            STATIONS.put(t, it);
            ALL.add(it);
        }
    }

    public static final DeferredItem<BlockItem> TRIP_HAMMER = add(ITEMS.registerSimpleBlockItem(ModBlocks.TRIP_HAMMER));
    public static final DeferredItem<BlockItem> CERAMIC_VASE = add(ITEMS.registerSimpleBlockItem(ModBlocks.CERAMIC_VASE));

    public static final DeferredItem<BlockItem> SMELTER = add(ITEMS.registerSimpleBlockItem(ModBlocks.SMELTER));
    public static final DeferredItem<BlockItem> FAUCET = add(ITEMS.registerSimpleBlockItem(ModBlocks.FAUCET));

    // ---- book
    public static final DeferredItem<CraftsmansBookItem> CRAFTSMANS_BOOK = add(ITEMS.registerItem("craftsmans_book", CraftsmansBookItem::new, new Item.Properties().stacksTo(1)));

    // ---- tools
    public static final DeferredItem<RealToolItem> STONE_HAMMER = tool("stone_hammer", ToolKind.HAMMER, 1.0f, 131);
    public static final DeferredItem<RealToolItem> IRON_HAMMER = tool("iron_hammer", ToolKind.HAMMER, 1.5f, 500);
    public static final DeferredItem<RealToolItem> DIAMOND_HAMMER = tool("diamond_hammer", ToolKind.HAMMER, 2.2f, 1800);
    public static final DeferredItem<RealToolItem> IRON_SAW = tool("iron_saw", ToolKind.SAW, 1.5f, 400);
    public static final DeferredItem<RealToolItem> DIAMOND_SAW = tool("diamond_saw", ToolKind.SAW, 2.2f, 1500);
    public static final DeferredItem<RealToolItem> FLINT_CHISEL = tool("flint_chisel", ToolKind.CHISEL, 0.9f, 80);
    public static final DeferredItem<RealToolItem> IRON_CHISEL = tool("iron_chisel", ToolKind.CHISEL, 1.5f, 400);
    public static final DeferredItem<RealToolItem> DIAMOND_CHISEL = tool("diamond_chisel", ToolKind.CHISEL, 2.2f, 1500);
    public static final DeferredItem<RealToolItem> FLINT_KNIFE = tool("flint_knife", ToolKind.KNIFE, 0.9f, 80);
    public static final DeferredItem<RealToolItem> IRON_KNIFE = tool("iron_knife", ToolKind.KNIFE, 1.5f, 400);
    public static final DeferredItem<RealToolItem> DIAMOND_KNIFE = tool("diamond_knife", ToolKind.KNIFE, 2.2f, 1500);
    public static final DeferredItem<RealToolItem> IRON_PLANE = tool("iron_plane", ToolKind.PLANE, 1.5f, 400);
    public static final DeferredItem<RealToolItem> DIAMOND_PLANE = tool("diamond_plane", ToolKind.PLANE, 2.2f, 1500);
    public static final DeferredItem<RealToolItem> BOW_DRILL = tool("bow_drill", ToolKind.DRILL, 0.9f, 60);
    public static final DeferredItem<RealToolItem> IRON_DRILL = tool("iron_drill", ToolKind.DRILL, 1.5f, 400);
    public static final DeferredItem<RealToolItem> DIAMOND_DRILL = tool("diamond_drill", ToolKind.DRILL, 2.2f, 1500);
    public static final DeferredItem<RealToolItem> BONE_NEEDLE = tool("bone_needle", ToolKind.NEEDLE, 1.0f, 100);
    public static final DeferredItem<RealToolItem> IRON_NEEDLE = tool("iron_needle", ToolKind.NEEDLE, 1.6f, 500);
    public static final DeferredItem<RealToolItem> ROLLING_PIN = tool("rolling_pin", ToolKind.ROLLING_PIN, 1.2f, 250);
    public static final DeferredItem<RealToolItem> STONE_PESTLE = tool("stone_pestle", ToolKind.PESTLE, 1.2f, 250);
    public static final DeferredItem<RealToolItem> PAINT_BRUSH = tool("paint_brush", ToolKind.PAINT_BRUSH, 1.2f, 200);
    public static final DeferredItem<RealToolItem> IRON_PINCERS = tool("iron_pincers", ToolKind.PINCERS, 1.5f, 400);
    public static final DeferredItem<TongsItem> SMITHING_TONGS = add(ITEMS.registerItem("smithing_tongs", TongsItem::new, new Item.Properties().durability(600)));
    public static final DeferredItem<AxeItem> FLINT_HATCHET = add(ITEMS.registerItem("flint_hatchet",
            p -> new AxeItem(RCTiers.FLINT, p.attributes(AxeItem.createAttributes(RCTiers.FLINT, 5.0f, -3.2f))), new Item.Properties()));

    // ---- primitive materials
    public static final DeferredItem<Item> PLANT_FIBER = simple("plant_fiber");
    public static final DeferredItem<Item> CORDAGE = simple("cordage");
    public static final DeferredItem<Item> FLINT_BLADE = simple("flint_blade");

    // ---- food
    public static final DeferredItem<Item> FLOUR = simple("flour");
    public static final DeferredItem<Item> DOUGH = simple("dough");
    public static final DeferredItem<Item> FLAT_DOUGH = simple("flat_dough");
    public static final DeferredItem<Item> COOKIE_DOUGH = simple("cookie_dough");
    public static final DeferredItem<Item> RAW_COOKIES = simple("raw_cookies");
    public static final DeferredItem<Item> CAKE_BATTER = simple("cake_batter");
    public static final DeferredItem<Item> PUMPKIN_SLICE = add(ITEMS.registerSimpleItem("pumpkin_slice",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build())));
    public static final DeferredItem<Item> RAW_PUMPKIN_PIE = simple("raw_pumpkin_pie");

    // ---- textile & paper
    public static final DeferredItem<Item> THREAD = simple("thread");
    public static final DeferredItem<Item> CLOTH = simple("cloth");
    public static final DeferredItem<Item> LEATHER_PANEL = simple("leather_panel");
    public static final DeferredItem<Item> PAPER_PULP = simple("paper_pulp");

    // ---- metal parts
    public static final String[] PARTS = {"pickaxe_head", "axe_head", "shovel_head", "hoe_head", "sword_blade"};
    public static final DeferredItem<Item> IRON_PLATE = simple("iron_plate");
    public static final DeferredItem<Item> GOLD_PLATE = simple("gold_plate");
    public static final DeferredItem<Item> IRON_SHEARS_BLADE = simple("iron_shears_blade");
    static {
        for (String m : new String[]{"iron", "gold", "stone"}) for (String p : PARTS) simple(m + "_" + p);
    }

    // ---- gems
    public static final DeferredItem<Item> CUT_DIAMOND = simple("cut_diamond");
    public static final DeferredItem<Item> CUT_EMERALD = simple("cut_emerald");

    // ---- ceramics & glass
    public static final DeferredItem<Item> UNFIRED_BRICK = simple("unfired_brick");
    public static final DeferredItem<Item> UNFIRED_FLOWER_POT = simple("unfired_flower_pot");
    public static final DeferredItem<Item> UNFIRED_VASE = simple("unfired_vase");
    public static final DeferredItem<Item> UNFIRED_BOTTLE_MOLD = simple("unfired_bottle_mold");
    public static final DeferredItem<Item> UNFIRED_PANE_MOLD = simple("unfired_pane_mold");
    public static final DeferredItem<Item> UNFIRED_BLOCK_MOLD = simple("unfired_block_mold");
    public static final DeferredItem<MoldItem> BOTTLE_MOLD = add(ITEMS.registerItem("bottle_mold", MoldItem::new, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MoldItem> PANE_MOLD = add(ITEMS.registerItem("pane_mold", MoldItem::new, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MoldItem> BLOCK_MOLD = add(ITEMS.registerItem("block_mold", MoldItem::new, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> MOLTEN_GLASS = simple("molten_glass");

    // ---- stone casting molds (cut on the stonemason's table)
    public static final String[] CAST_SHAPES = {"ingot", "nugget", "plate", "pickaxe_head", "axe_head", "shovel_head", "hoe_head", "sword_blade"};
    static {
        for (String sh : CAST_SHAPES) add(ITEMS.registerItem(sh + "_mold", MoldItem::new, new Item.Properties().stacksTo(16)));
    }

    private static DeferredItem<RealToolItem> tool(String name, ToolKind kind, float eff, int durability) {
        return add(ITEMS.registerItem(name, p -> new RealToolItem(p, kind, eff), new Item.Properties().durability(durability)));
    }

    private static DeferredItem<Item> simple(String name) {
        return add(ITEMS.registerSimpleItem(name, new Item.Properties()));
    }

    private static <T extends Item> DeferredItem<T> add(DeferredItem<T> item) {
        ALL.add(item);
        return item;
    }

    private ModItems() {}
}
