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

    // =========================================================== Advanced Crafting Expansion
    public static final String[] ALLOYS = {"bronze", "brass", "steel", "hardened_steel", "reinforced_copper"};
    static {
        for (String a : ALLOYS) simple(a + "_ingot");
        for (String m : new String[]{"bronze", "steel", "hardened_steel"}) for (String p : PARTS) simple(m + "_" + p);
    }
    public static final DeferredItem<Item> BRONZE_FITTINGS = simple("bronze_fittings");
    public static final DeferredItem<Item> STEEL_FITTINGS = simple("steel_fittings");
    public static final DeferredItem<Item> MAINTENANCE_KIT = simple("maintenance_kit");
    public static final DeferredItem<RealToolItem> STEEL_HAMMER = tool("steel_hammer", ToolKind.HAMMER, 1.9f, 900);
    public static final DeferredItem<RealToolItem> STEEL_SAW = tool("steel_saw", ToolKind.SAW, 1.9f, 800);
    public static final DeferredItem<RealToolItem> STEEL_CHISEL = tool("steel_chisel", ToolKind.CHISEL, 1.9f, 800);
    public static final DeferredItem<RealToolItem> STEEL_KNIFE = tool("steel_knife", ToolKind.KNIFE, 1.9f, 800);
    public static final DeferredItem<RealToolItem> ENGRAVER = tool("engraver", ToolKind.ENGRAVER, 1.3f, 300);
    public static final DeferredItem<com.realcraft.liquid.LadleItem> LADLE = add(ITEMS.registerItem("ladle", com.realcraft.liquid.LadleItem::new, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.realcraft.liquid.JugItem> CLAY_JUG = add(ITEMS.registerItem("clay_jug", p -> new com.realcraft.liquid.JugItem(ModBlocks.JUG.get(), p), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> UNFIRED_JUG = simple("unfired_jug");
    public static final DeferredItem<Item> UNFIRED_CRUCIBLE = simple("unfired_crucible");
    public static final DeferredItem<BlockItem> CRUCIBLE = add(ITEMS.registerSimpleBlockItem(ModBlocks.CRUCIBLE));
    public static final DeferredItem<BlockItem> SHARPENING_WHEEL = add(ITEMS.registerSimpleBlockItem(ModBlocks.SHARPENING_WHEEL));
    public static final DeferredItem<BlockItem> PAINTED_PLANKS = add(ITEMS.registerSimpleBlockItem(ModBlocks.PAINTED_PLANKS));
    public static final DeferredItem<DoubleHighBlockItem> PAINTED_DOOR = add(ITEMS.registerItem("painted_door", p -> new DoubleHighBlockItem(ModBlocks.PAINTED_DOOR.get(), p), new Item.Properties()));
    public static final DeferredItem<PaintPotItem> PAINT_POT = add(ITEMS.registerItem("paint_pot", PaintPotItem::new, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> BLANK_BLUEPRINT = simple("blank_blueprint");
    public static final DeferredItem<com.realcraft.blueprint.BlueprintItem> BLUEPRINT = add(ITEMS.registerItem("blueprint", com.realcraft.blueprint.BlueprintItem::new, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.realcraft.accessory.BeltItem> CRAFTSMANS_BELT = add(ITEMS.registerItem("craftsmans_belt", com.realcraft.accessory.BeltItem::new, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.realcraft.accessory.PouchItem> LEATHER_POUCH = add(ITEMS.registerItem("leather_pouch", com.realcraft.accessory.PouchItem::new, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> TOOL_HANDLE = simple("tool_handle");
    public static final DeferredItem<Item> LEATHER_STRIP = simple("leather_strip");
    public static final DeferredItem<Item> GOLD_WIRE = simple("gold_wire");
    public static final DeferredItem<Item> IRON_ROD = simple("iron_rod");
    public static final DeferredItem<com.realcraft.kinetic.DriveBeltItem> DRIVE_BELT = add(ITEMS.registerItem("drive_belt", com.realcraft.kinetic.DriveBeltItem::new, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> SEASONED_TIMBER = simple("seasoned_timber");
    public static final DeferredItem<Item> DRIED_HERBS = simple("dried_herbs");
    public static final DeferredItem<Item> JERKY = add(ITEMS.registerSimpleItem("jerky", new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8f).build())));
    public static final DeferredItem<Item> DRIED_APPLE = add(ITEMS.registerSimpleItem("dried_apple", new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6f).fast().build())));
    public static final Map<com.realcraft.jewelry.JewelryItem.Kind, DeferredItem<com.realcraft.jewelry.JewelryItem>> JEWELRY = new java.util.EnumMap<>(com.realcraft.jewelry.JewelryItem.Kind.class);
    static {
        for (var k : com.realcraft.jewelry.JewelryItem.Kind.values())
            JEWELRY.put(k, add(ITEMS.registerItem(k.name().toLowerCase(), p -> new com.realcraft.jewelry.JewelryItem(p, k), new Item.Properties().stacksTo(1))));
    }
    public static final Map<com.realcraft.packaging.PackageType, DeferredItem<com.realcraft.packaging.PackageItem>> PACKAGES = new java.util.EnumMap<>(com.realcraft.packaging.PackageType.class);
    static {
        for (var t : com.realcraft.packaging.PackageType.values())
            PACKAGES.put(t, add(ITEMS.registerItem(t.id(), p -> new com.realcraft.packaging.PackageItem(ModBlocks.PACKAGES.get(t).get(), p), new Item.Properties().stacksTo(16))));
    }
    public static final DeferredItem<Item> SHIPPING_LABEL = simple("shipping_label");
    public static final DeferredItem<Item> WAX_SEAL = simple("wax_seal");
    public static final DeferredItem<com.realcraft.packaging.GiftPaperItem> GIFT_PAPER = add(ITEMS.registerItem("gift_paper", com.realcraft.packaging.GiftPaperItem::new, new Item.Properties()));
    public static final DeferredItem<com.realcraft.heat.ThermometerItem> THERMOMETER = add(ITEMS.registerItem("thermometer", com.realcraft.heat.ThermometerItem::new, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.realcraft.tools.CustomToolItems.Pickaxe> CUSTOM_PICKAXE = add(ITEMS.registerItem("custom_pickaxe", com.realcraft.tools.CustomToolItems.Pickaxe::new, new Item.Properties().durability(250)));
    public static final DeferredItem<com.realcraft.tools.CustomToolItems.Axe> CUSTOM_AXE = add(ITEMS.registerItem("custom_axe", com.realcraft.tools.CustomToolItems.Axe::new, new Item.Properties().durability(250)));
    public static final DeferredItem<com.realcraft.tools.CustomToolItems.Shovel> CUSTOM_SHOVEL = add(ITEMS.registerItem("custom_shovel", com.realcraft.tools.CustomToolItems.Shovel::new, new Item.Properties().durability(250)));
    public static final DeferredItem<com.realcraft.tools.CustomToolItems.Hoe> CUSTOM_HOE = add(ITEMS.registerItem("custom_hoe", com.realcraft.tools.CustomToolItems.Hoe::new, new Item.Properties().durability(250)));
    public static final DeferredItem<com.realcraft.tools.CustomToolItems.Sword> CUSTOM_SWORD = add(ITEMS.registerItem("custom_sword", com.realcraft.tools.CustomToolItems.Sword::new, new Item.Properties().durability(250)));
    static {
        for (var t : com.realcraft.storage.StorageType.values()) add(ITEMS.registerSimpleBlockItem(ModBlocks.STORAGE.get(t)));
        for (var b : java.util.List.of(ModBlocks.SHAFT, ModBlocks.PULLEY, ModBlocks.HAND_CRANK, ModBlocks.WATER_WHEEL, ModBlocks.WINDMILL, ModBlocks.CONVEYOR))
            add(ITEMS.registerSimpleBlockItem(b));
        for (var b : java.util.List.of(ModBlocks.WOODEN_GEAR, ModBlocks.IRON_GEAR, ModBlocks.BRASS_GEAR)) add(ITEMS.registerSimpleBlockItem(b));
        for (var t : com.realcraft.kinetic.MachineType.values()) add(ITEMS.registerSimpleBlockItem(ModBlocks.MACHINES.get(t)));
    }

    public static Item byName(String name) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RealCraft.id(name));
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
