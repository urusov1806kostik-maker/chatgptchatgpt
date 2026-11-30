package com.realcraft.gametest;

import com.realcraft.RealCraft;
import com.realcraft.event.RecipeAudit;
import com.realcraft.registry.ModBlocks;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import com.realcraft.station.Heat;
import com.realcraft.station.StationBlockEntity;
import com.realcraft.station.StationType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Server-side verification of the core mechanics. Run with {@code ./gradlew runGameTestServer}.
 */
@GameTestHolder(RealCraft.MODID)
@PrefixGameTestTemplate(false)
public class RealCraftGameTests {
    private static final String T = "empty";

    private static StationBlockEntity station(GameTestHelper h, StationType type, BlockPos rel) {
        h.setBlock(rel.below(), Blocks.STONE);
        h.setBlock(rel, ModBlocks.station(type));
        StationBlockEntity be = (StationBlockEntity) h.getBlockEntity(rel);
        if (be == null) throw new IllegalStateException("no block entity for " + type);
        return be;
    }

    private static BlockHitResult hit(GameTestHelper h, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        return new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
    }

    /** Works the current plan until something appears in the output (max n strokes). */
    private static void work(StationBlockEntity be, ItemStack tool, int max) {
        for (int i = 0; i < max && be.getOutput().isEmpty(); i++) be.applyWork(null, tool, 1f, false);
    }

    private static void check(GameTestHelper h, boolean cond, String msg) {
        if (!cond) h.fail(msg);
    }

    @GameTest(template = T)
    public static void stumpSplitsLogIntoPlanks(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.CHOPPING_STUMP, new BlockPos(2, 1, 2));
        check(h, be.place(new ItemStack(Items.OAK_LOG), 1, -1, false) == 1, "log not placed");
        check(h, be.currentPlan() != null, "no plan for oak log");
        work(be, new ItemStack(Items.IRON_AXE), 30);
        check(h, be.getOutput().is(Items.OAK_PLANKS) && be.getOutput().getCount() == 4, "expected 4 oak planks, got " + be.getOutput());
        check(h, be.nonEmptyStacks().isEmpty(), "log was not consumed");
        h.succeed();
    }

    @GameTest(template = T)
    public static void sawmillGivesBonusPlanks(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.SAWMILL, new BlockPos(2, 1, 2));
        be.place(new ItemStack(Items.SPRUCE_LOG), 1, -1, false);
        check(h, be.selectResult(Items.SPRUCE_PLANKS), "no planks plan");
        work(be, new ItemStack(ModItems.IRON_SAW.get()), 40);
        check(h, be.getOutput().is(Items.SPRUCE_PLANKS) && be.getOutput().getCount() == 6, "expected 6 spruce planks, got " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T)
    public static void wrongToolDoesNothing(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.CHOPPING_STUMP, new BlockPos(2, 1, 2));
        be.place(new ItemStack(Items.BIRCH_LOG), 1, -1, false);
        work(be, new ItemStack(Items.STICK), 30);
        check(h, be.getOutput().isEmpty(), "a stick must not chop logs");
        check(h, !be.nonEmptyStacks().isEmpty(), "log vanished");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 500)
    public static void forgeHeatsIron(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        StationBlockEntity be = station(h, StationType.FORGE, pos);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack coal = new ItemStack(Items.COAL, 4);
        be.interact(p, InteractionHand.MAIN_HAND, coal, hit(h, pos));
        check(h, be.getFuel() > 0, "coal was not accepted as fuel");
        check(h, be.place(new ItemStack(Items.IRON_INGOT), 1, -1, false) == 1, "forge refused iron");
        h.succeedWhen(() -> {
            int heat = Heat.get(be.getSlot(0));
            h.assertTrue(heat >= 900, "iron only at " + heat + "°C, forge " + be.getTemperature() + " fuel " + be.getFuel() + " be=" + (h.getBlockEntity(pos) == be));
            h.assertTrue(h.getBlockState(pos).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "forge not lit");
        });
    }

    @GameTest(template = T, timeoutTicks = 300)
    public static void forgeFiresClayAndSmeltsGlass(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        StationBlockEntity be = station(h, StationType.FORGE, pos);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        be.interact(p, InteractionHand.MAIN_HAND, new ItemStack(Items.COAL_BLOCK), hit(h, pos));
        be.place(new ItemStack(ModItems.UNFIRED_FLOWER_POT.get()), 1, -1, false);
        be.place(new ItemStack(Items.SAND), 1, -1, false);
        h.succeedWhen(() -> {
            boolean pot = false, glass = false;
            for (ItemStack s : be.nonEmptyStacks()) {
                pot |= s.is(Items.FLOWER_POT);
                glass |= s.is(ModItems.MOLTEN_GLASS.get()) && Heat.isHot(s);
            }
            h.assertTrue(pot && glass, "pot fired: " + pot + ", molten glass: " + glass);
        });
    }

    @GameTest(template = T, timeoutTicks = 400)
    public static void anvilForgesHotIronAndTubQuenches(GameTestHelper h) {
        StationBlockEntity anvil = station(h, StationType.SMITHING_ANVIL, new BlockPos(1, 1, 2));
        ItemStack ingots = new ItemStack(Items.IRON_INGOT, 3);
        Heat.set(ingots, 1100);
        check(h, anvil.place(ingots, 3, -1, false) == 3, "anvil refused hot iron");
        var head = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RealCraft.id("iron_pickaxe_head"));
        check(h, anvil.selectResult(head), "no pickaxe head plan; plans=" + anvil.getPlans().size());
        work(anvil, new ItemStack(ModItems.IRON_HAMMER.get()), 40);
        ItemStack out = anvil.getOutput();
        check(h, out.is(head), "expected hot pickaxe head, got " + out);
        check(h, Heat.isHot(out), "forged part should still be hot");
        ItemStack hot = anvil.take(-1);

        BlockPos tubPos = new BlockPos(4, 1, 2);
        StationBlockEntity tub = station(h, StationType.QUENCH_TUB, tubPos);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        tub.interact(p, InteractionHand.MAIN_HAND, p.getMainHandItem(), hit(h, tubPos));
        check(h, tub.getWater() == 3, "tub not filled");
        check(h, tub.place(hot, 1, -1, false) == 1, "tub refused hot part");
        h.succeedWhen(() -> h.assertTrue(!tub.getSlot(0).has(ModComponents.HEAT.get()), "still hot: " + Heat.get(tub.getSlot(0))));
    }

    @GameTest(template = T)
    public static void coldMetalCannotBeForged(GameTestHelper h) {
        StationBlockEntity anvil = station(h, StationType.SMITHING_ANVIL, new BlockPos(2, 1, 2));
        anvil.place(new ItemStack(Items.IRON_INGOT, 3), 3, -1, false);
        var head = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RealCraft.id("iron_pickaxe_head"));
        check(h, !anvil.selectResult(head), "cold iron must not offer a forged head");
        h.succeed();
    }

    @GameTest(template = T)
    public static void assemblyWorkbenchMakesAnyCraftingRecipe(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.ASSEMBLY_WORKBENCH, new BlockPos(2, 1, 2));
        // a crafting table: 2x2 planks in the grid
        for (int cell : new int[]{0, 1, 3, 4}) be.place(new ItemStack(Items.OAK_PLANKS), 1, cell, false);
        check(h, be.currentPlan() != null && be.currentPlan().result().is(Items.CRAFTING_TABLE), "no crafting table plan");
        work(be, new ItemStack(ModItems.STONE_HAMMER.get()), 60);
        check(h, be.getOutput().is(Items.CRAFTING_TABLE), "expected crafting table, got " + be.getOutput());
        check(h, be.nonEmptyStacks().isEmpty(), "planks not consumed");
        h.succeed();
    }

    @GameTest(template = T)
    public static void gridKeepsBucketsAsRemainder(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.ASSEMBLY_WORKBENCH, new BlockPos(2, 1, 2));
        // cake: milk x3 / sugar egg sugar / wheat x3
        ItemStack[] grid = {new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET),
                new ItemStack(Items.SUGAR), new ItemStack(Items.EGG), new ItemStack(Items.SUGAR),
                new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT)};
        for (int i = 0; i < 9; i++) be.place(grid[i], 1, i, false);
        work(be, new ItemStack(ModItems.IRON_HAMMER.get()), 60);
        check(h, be.getOutput().is(Items.CAKE), "expected cake, got " + be.getOutput());
        int buckets = 0;
        for (ItemStack s : be.nonEmptyStacks()) if (s.is(Items.BUCKET)) buckets++;
        check(h, buckets == 3, "expected 3 empty buckets left, got " + buckets);
        h.succeed();
    }

    @GameTest(template = T)
    public static void mechanismTableAssemblesPiston(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.MECHANISM_TABLE, new BlockPos(2, 1, 2));
        ItemStack[] parts = {new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COBBLESTONE),
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.REDSTONE), new ItemStack(Items.COBBLESTONE)};
        // deliberately scrambled layout: physical assembly is shapeless
        int[] order = {4, 0, 8, 2, 6, 1, 3, 5, 7};
        for (int i = 0; i < 9; i++) be.place(parts[order[i]], 1, i, false);
        check(h, be.selectResult(Items.PISTON), "no piston plan");
        work(be, new ItemStack(ModItems.IRON_PINCERS.get()), 60);
        check(h, be.getOutput().is(Items.PISTON), "expected piston, got " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T)
    public static void stonemasonCutsAllStonecutterShapes(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.STONEMASON_TABLE, new BlockPos(2, 1, 2));
        be.place(new ItemStack(Items.STONE, 4), 4, -1, false);
        check(h, be.getPlans().size() >= 5, "stone should offer many shapes, got " + be.getPlans().size());
        check(h, be.selectResult(Items.STONE_BRICKS), "no stone bricks option");
        work(be, new ItemStack(ModItems.IRON_CHISEL.get()), 40);
        check(h, be.getOutput().is(Items.STONE_BRICKS) && be.getOutput().getCount() == 4, "batch should give 4 stone bricks, got " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T)
    public static void kitchenKneadsDoughAndReturnsBucket(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.KITCHEN_TABLE, new BlockPos(2, 1, 2));
        be.place(new ItemStack(ModItems.FLOUR.get(), 3), 3, -1, false);
        be.place(new ItemStack(Items.WATER_BUCKET), 1, -1, false);
        check(h, be.selectResult(ModItems.DOUGH.get()), "no dough plan");
        work(be, ItemStack.EMPTY, 40);
        check(h, be.getOutput().is(ModItems.DOUGH.get()) && be.getOutput().getCount() == 3, "expected 3 dough, got " + be.getOutput());
        check(h, be.nonEmptyStacks().size() == 1 && be.nonEmptyStacks().get(0).is(Items.BUCKET), "bucket should remain");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 300)
    public static void stoveBakesBread(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        StationBlockEntity be = station(h, StationType.KITCHEN_STOVE, pos);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        be.interact(p, InteractionHand.MAIN_HAND, new ItemStack(Items.CHARCOAL, 2), hit(h, pos));
        be.place(new ItemStack(ModItems.DOUGH.get(), 2), 2, -1, false);
        h.succeedWhen(() -> h.assertTrue(be.getSlot(0).is(Items.BREAD) && be.getSlot(0).getCount() == 2, "slot: " + be.getSlot(0)));
    }

    @GameTest(template = T, timeoutTicks = 300)
    public static void stoveCooksStewInPot(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        StationBlockEntity be = station(h, StationType.KITCHEN_STOVE, pos);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        be.interact(p, InteractionHand.MAIN_HAND, new ItemStack(Items.COAL), hit(h, pos));
        be.place(new ItemStack(Items.BOWL), 1, -1, false);
        be.place(new ItemStack(Items.RED_MUSHROOM), 1, -1, false);
        be.place(new ItemStack(Items.BROWN_MUSHROOM), 1, -1, false);
        h.succeedWhen(() -> h.assertTrue(be.getOutput().is(Items.MUSHROOM_STEW), "output: " + be.getOutput()));
    }

    @GameTest(template = T)
    public static void mortarGrindsForAlchemy(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.MORTAR, new BlockPos(2, 1, 2));
        be.place(new ItemStack(Items.NETHER_WART, 3), 3, -1, false);
        work(be, new ItemStack(ModItems.STONE_PESTLE.get()), 40);
        check(h, be.getOutput().is(Items.NETHER_WART) && be.getOutput().has(ModComponents.GROUND.get()) && be.getOutput().getCount() == 3,
                "expected 3 ground nether wart, got " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 400)
    public static void alchemyTableBrewsAwkwardPotions(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        StationBlockEntity be = station(h, StationType.ALCHEMY_TABLE, pos);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < 3; i++) be.place(new ItemStack(Items.GLASS_BOTTLE), 1, -1, false);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        be.interact(p, InteractionHand.MAIN_HAND, p.getMainHandItem(), hit(h, pos));
        be.interact(p, InteractionHand.MAIN_HAND, new ItemStack(Items.BLAZE_POWDER), hit(h, pos));
        check(h, be.getFuel() == 20, "blaze powder not used as fuel");
        ItemStack wart = new ItemStack(Items.NETHER_WART);
        wart.set(ModComponents.GROUND.get(), Unit.INSTANCE);
        be.place(wart, 1, -1, false);
        h.succeedWhen(() -> {
            for (int i = 0; i < 3; i++) {
                PotionContents pc = be.getSlot(i).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
                h.assertTrue(pc.is(Potions.AWKWARD), "bottle " + i + " is " + be.getSlot(i));
            }
        });
    }

    @GameTest(template = T)
    public static void unGroundIngredientDoesNotBrew(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.ALCHEMY_TABLE, new BlockPos(2, 1, 2));
        be.place(PotionContents.createItemStack(Items.POTION, Potions.WATER), 1, -1, false);
        be.place(new ItemStack(Items.NETHER_WART), 1, -1, false);
        h.runAfterDelay(30, () -> {
            check(h, be.getBrew() == 0, "brewing started with an unground ingredient");
            h.succeed();
        });
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void castingTableMakesBottlesAndKeepsMold(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.CASTING_TABLE, new BlockPos(2, 1, 2));
        be.place(new ItemStack(ModItems.BOTTLE_MOLD.get()), 1, -1, false);
        ItemStack glass = new ItemStack(ModItems.MOLTEN_GLASS.get());
        Heat.set(glass, 1000);
        be.place(glass, 1, -1, false);
        h.succeedWhen(() -> {
            h.assertTrue(be.getOutput().is(Items.GLASS_BOTTLE) && be.getOutput().getCount() == 3, "output: " + be.getOutput());
            boolean mold = false;
            for (ItemStack s : be.nonEmptyStacks()) mold |= s.is(ModItems.BOTTLE_MOLD.get());
            h.assertTrue(mold, "mold should be returned");
        });
    }

    @GameTest(template = T)
    public static void potteryWheelShapesByHand(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.POTTERY_WHEEL, new BlockPos(2, 1, 2));
        be.place(new ItemStack(Items.CLAY_BALL, 3), 3, -1, false);
        check(h, be.selectResult(ModItems.UNFIRED_FLOWER_POT.get()), "no flower pot shape");
        work(be, ItemStack.EMPTY, 40);
        check(h, be.getOutput().is(ModItems.UNFIRED_FLOWER_POT.get()), "expected unfired pot, got " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T)
    public static void sewingLeatherArmor(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.SEWING_TABLE, new BlockPos(2, 1, 2));
        be.place(new ItemStack(ModItems.LEATHER_PANEL.get(), 4), 4, -1, false);
        be.place(new ItemStack(ModItems.THREAD.get(), 2), 2, -1, false);
        check(h, be.selectResult(Items.LEATHER_BOOTS), "no boots plan");
        work(be, new ItemStack(ModItems.IRON_NEEDLE.get()), 40);
        check(h, be.getOutput().is(Items.LEATHER_BOOTS), "expected leather boots, got " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T)
    public static void groundSpotPrimitiveTools(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.GROUND_SPOT, new BlockPos(2, 1, 2));
        be.place(new ItemStack(Items.STICK, 2), 2, -1, false);
        be.place(new ItemStack(Items.COBBLESTONE), 1, -1, false);
        be.place(new ItemStack(ModItems.CORDAGE.get()), 1, -1, false);
        check(h, be.selectResult(ModItems.STONE_HAMMER.get()), "no stone hammer plan");
        work(be, ItemStack.EMPTY, 40);
        check(h, be.getOutput().is(ModItems.STONE_HAMMER.get()), "expected stone hammer, got " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T)
    public static void progressSurvivesSaveAndLoad(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.CHOPPING_STUMP, new BlockPos(2, 1, 2));
        be.place(new ItemStack(Items.OAK_LOG), 1, -1, false);
        be.applyWork(null, new ItemStack(Items.IRON_AXE), 1f, false);
        float before = be.getProgress();
        var tag = be.saveWithoutMetadata(h.getLevel().registryAccess());
        StationBlockEntity copy = new StationBlockEntity(be.getBlockPos(), be.getBlockState());
        copy.loadWithComponents(tag, h.getLevel().registryAccess());
        check(h, before > 0 && copy.getProgress() == before, "progress not persisted: " + before + " vs " + copy.getProgress());
        check(h, copy.getSlot(0).is(Items.OAK_LOG), "contents not persisted");
        h.succeed();
    }

    @GameTest(template = T)
    public static void hoppersFeedAndEmptyStations(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        StationBlockEntity be = station(h, StationType.SAWMILL, pos);
        var handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), Direction.UP);
        check(h, handler != null, "no item handler");
        ItemStack rest = handler.insertItem(0, new ItemStack(Items.OAK_LOG, 2), false);
        check(h, rest.isEmpty() && be.getSlot(0).getCount() == 2, "insert failed, rest=" + rest);
        be.selectResult(Items.OAK_PLANKS);
        work(be, new ItemStack(ModItems.DIAMOND_SAW.get()), 40);
        ItemStack out = handler.extractItem(handler.getSlots() - 1, 64, false);
        check(h, out.is(Items.OAK_PLANKS) && out.getCount() == 12, "expected 12 planks from 2 logs, got " + out);
        h.succeed();
    }

    @GameTest(template = T)
    public static void tripHammerWorksStationBelow(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        StationBlockEntity be = station(h, StationType.CHOPPING_STUMP, pos);
        be.place(new ItemStack(Items.OAK_LOG), 1, -1, false);
        h.setBlock(pos.above(), ModBlocks.TRIP_HAMMER.get());
        var th = (com.realcraft.automation.TripHammerBlockEntity) h.getBlockEntity(pos.above());
        th.setTool(new ItemStack(Items.DIAMOND_AXE));
        for (int i = 0; i < 10 && be.getOutput().isEmpty(); i++) th.strike();
        check(h, be.getOutput().is(Items.OAK_PLANKS), "trip hammer did not chop, output " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T)
    public static void everyVanillaRecipeIsObtainable(GameTestHelper h) {
        RecipeAudit.Result r = RecipeAudit.run(h.getLevel());
        RealCraft.LOGGER.info("RealCraft audit: {} crafting recipes, {} specialised, {} via workbench, {} dynamic",
                r.total(), r.specialised(), r.fallbackOnly(), r.special());
        check(h, r.unreachable().isEmpty(), "unreachable recipes: " + r.unreachable());
        check(h, r.specialised() > r.total() / 2, "too few specialised recipes: " + r.specialised());
        h.succeed();
    }
}
