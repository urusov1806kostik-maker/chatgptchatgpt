package com.realcraft.gametest;

import com.mojang.serialization.JsonOps;
import com.google.gson.JsonPrimitive;
import com.realcraft.RealCraft;
import com.realcraft.data.HeatState;
import com.realcraft.packaging.*;
import com.realcraft.quality.Quality;
import com.realcraft.registry.ModBlocks;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import com.realcraft.station.Heat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** GameTests for lazy item temperature and physical packaging. */
@GameTestHolder(RealCraft.MODID)
@PrefixGameTestTemplate(false)
public class TemperaturePackagingTests {
    private static final String T = "empty";

    private static void check(GameTestHelper h, boolean c, String msg) { if (!c) h.fail(msg); }

    private static PackageBlockEntity pkg(GameTestHelper h, PackageType t, BlockPos rel) {
        h.setBlock(rel.below(), Blocks.STONE);
        h.setBlock(rel, ModBlocks.PACKAGES.get(t).get());
        return (PackageBlockEntity) h.getBlockEntity(rel);
    }

    private static BlockHitResult hit(GameTestHelper h, BlockPos rel) {
        return new BlockHitResult(Vec3.atCenterOf(h.absolutePos(rel)), Direction.UP, h.absolutePos(rel), false);
    }

    private static List<ItemEntity> drops(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(2));
    }

    // ------------------------------------------------------------------------------------------ temperature

    @GameTest(template = T)
    public static void temperatureIsComputedLazily(GameTestHelper h) {
        long now = Heat.now();
        HeatState st = new HeatState(1000, now, Heat.RATE_INDOOR);
        int t = Math.round(st.at(now + 20 * 30, Heat.AMBIENT));   // 30 s later
        double expect = 20 + 980 * Math.exp(-Heat.RATE_INDOOR * 30);
        check(h, Math.abs(t - expect) < 8, "after 30 s indoors expected ~" + Math.round(expect) + "°C, got " + t);
        check(h, new HeatState(900, now, Heat.RATE_INDOOR).at(now + 20 * 600, Heat.AMBIENT) < Heat.AMBIENT + 1, "an ingot left for 10 minutes should be cold");
        ItemStack ingot = new ItemStack(Items.IRON_INGOT);
        Heat.set(ingot, 600);
        check(h, Heat.get(ingot) == 600 && ingot.get(ModComponents.HEAT.get()).time() == now, "set() must anchor at the current game time");
        // worlds from older versions stored a plain number
        HeatState legacy = HeatState.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(850)).getOrThrow();
        check(h, legacy.temp() == 850 && legacy.at(now, 20) == 850, "legacy heat value not read: " + legacy);
        h.succeed();
    }

    @GameTest(template = T, skyAccess = true)
    public static void surroundingsChangeCooling(GameTestHelper h) {
        BlockPos open = new BlockPos(1, 1, 1), water = new BlockPos(3, 1, 3), roofed = new BlockPos(5, 1, 5);
        h.setBlock(water, Blocks.WATER);
        h.setBlock(roofed.above(2), Blocks.STONE);
        var l = h.getLevel();
        float kOpen = Heat.envRate(l, h.absolutePos(open), false), kWater = Heat.envRate(l, h.absolutePos(water), false),
                kRoof = Heat.envRate(l, h.absolutePos(roofed), false);
        check(h, kWater > kOpen * 5, "water must cool much faster: " + kWater + " vs " + kOpen);
        check(h, kOpen > kRoof, "outdoors must cool faster than under a roof: " + kOpen + " vs " + kRoof + " height "
                + l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, h.absolutePos(open).getX(), h.absolutePos(open).getZ()) + " y " + h.absolutePos(open).getY());
        h.setBlock(roofed.east().below(), Blocks.NETHERRACK);
        h.setBlock(roofed.east(), Blocks.FIRE);
        check(h, Heat.envRate(l, h.absolutePos(roofed), false) < kRoof, "next to fire metal must cool slower");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void hotMetalDroppedInWaterQuenches(GameTestHelper h) {
        BlockPos w = new BlockPos(2, 1, 2);
        h.setBlock(w.below(), Blocks.STONE);
        for (Direction d : Direction.Plane.HORIZONTAL) { h.setBlock(w.relative(d), Blocks.GLASS); h.setBlock(w.relative(d).above(), Blocks.GLASS); }
        h.setBlock(w, Blocks.WATER);
        ItemStack ingot = new ItemStack(Items.IRON_INGOT);
        Heat.set(ingot, 1100);
        ItemEntity e = new ItemEntity(h.getLevel(), h.absolutePos(w).getX() + 0.5, h.absolutePos(w).getY() + 0.3, h.absolutePos(w).getZ() + 0.5, ingot);
        h.getLevel().addFreshEntity(e);
        h.succeedWhen(() -> h.assertTrue(Heat.get(e.getItem()) < Heat.HOT, "still " + Heat.get(e.getItem()) + "°C in water; inWater=" + e.isInWater()
                + " pos=" + e.position() + " state=" + e.getItem().get(ModComponents.HEAT.get()) + " now=" + Heat.now()));
    }

    @GameTest(template = T)
    public static void overheatingLowersQuality(GameTestHelper h) {
        ItemStack gold = new ItemStack(Items.GOLD_INGOT), iron = new ItemStack(Items.IRON_INGOT);
        Heat.set(gold, 1150);
        Heat.set(iron, 1150);
        check(h, Heat.checkOverheat(gold) && Heat.isOverheated(gold), "gold at 1150°C should be burnt");
        check(h, !Heat.checkOverheat(iron), "iron at 1150°C is fine");
        var good = new Quality.Context();
        good.minHeat = 650; good.heat = 900; good.strokes = 8; good.goodStrokes = 8;
        var burnt = new Quality.Context();
        burnt.minHeat = 650; burnt.heat = 900; burnt.strokes = 8; burnt.goodStrokes = 8; burnt.overheated = true;
        check(h, burnt.compute().ordinal() < good.compute().ordinal(), "overheating must lower quality: " + burnt.compute() + " vs " + good.compute());
        check(h, Heat.stage(100) == Heat.Stage.WARM && Heat.stage(400) == Heat.Stage.HOT && Heat.stage(700) == Heat.Stage.GLOWING
                && Heat.stage(1100) == Heat.Stage.WHITE_HOT, "colour stages");
        h.succeed();
    }

    // ------------------------------------------------------------------------------------------ packaging

    @GameTest(template = T)
    public static void crateIsFilledNailedAndCarried(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        PackageBlockEntity be = pkg(h, PackageType.WOODEN_CRATE, pos);
        check(h, be.insert(new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(), "crate refused ingots");
        be.insert(new ItemStack(Items.APPLE, 10), false);
        ItemStack hot = new ItemStack(Items.GOLD_INGOT);
        Heat.set(hot, 800);
        check(h, !be.canAccept(hot), "hot metal must not go into a crate");
        ItemStack full = new ItemStack(ModItems.PACKAGES.get(PackageType.PAPER_BAG).get());
        full.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.WHEAT_SEEDS, 8))));
        check(h, !be.canAccept(full), "a filled package must not be packed into another (no nesting)");
        check(h, be.canAccept(new ItemStack(ModItems.PACKAGES.get(PackageType.PAPER_BAG).get())), "an empty paper bag may be packed");

        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setShiftKeyDown(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.IRON_HAMMER.get()));
        for (int i = 0; i < PackageType.WOODEN_CRATE.closeSteps; i++) PackageBlock.interact(h.getLevel(), h.absolutePos(pos), p, InteractionHand.MAIN_HAND, hit(h, pos));
        check(h, be.isClosed(), "crate not closed after " + PackageType.WOODEN_CRATE.closeSteps + " hammer strokes, progress " + be.closeProgress());
        check(h, be.insert(new ItemStack(Items.STONE), true).getCount() == 1, "a closed crate must not take items");

        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        PackageBlock.interact(h.getLevel(), h.absolutePos(pos), p, InteractionHand.MAIN_HAND, hit(h, pos));
        check(h, h.getBlockState(pos).isAir(), "crate still standing after pick-up");
        ItemStack carried = p.getMainHandItem();
        check(h, carried.getItem() instanceof PackageItem && PackageItem.info(carried).closed(), "player is not holding the closed crate: " + carried);
        List<ItemStack> in = PackageItem.contents(carried);
        check(h, in.stream().mapToInt(ItemStack::getCount).sum() == 74, "contents lost or duplicated: " + in);
        check(h, drops(h, pos).isEmpty(), "picking up must not drop anything");
        check(h, PackageRules.isHeavyLoad(carried), "a full crate is a heavy load");
        check(h, PackageRules.holdsSomething(carried), "a full crate counts as a container");
        h.succeed();
    }

    @GameTest(template = T)
    public static void sealedBoxIsOpenedInPlace(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        PackageBlockEntity be = pkg(h, PackageType.CARDBOARD_BOX, pos);
        ItemStack item = new ItemStack(ModItems.PACKAGES.get(PackageType.CARDBOARD_BOX).get());
        item.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.BREAD, 5), new ItemStack(Items.TORCH, 16))));
        item.set(ModComponents.PACKAGE.get(), new PackageInfo(true, "Еда", "Алекс", "Стив", "Алекс", false, -1));
        be.applyComponentsFromItemStack(item);
        check(h, be.isClosed() && be.itemCount() == 21 && "Стив".equals(be.recipient()) && be.hasSeal(), "placed box lost its state");
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.IRON_KNIFE.get()));
        PackageBlock.interact(h.getLevel(), h.absolutePos(pos), p, InteractionHand.MAIN_HAND, hit(h, pos));
        check(h, !be.isClosed(), "the knife should cut the tape");
        check(h, be.info().sealBroken(), "opening must break the seal");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        PackageBlock.interact(h.getLevel(), h.absolutePos(pos), p, InteractionHand.MAIN_HAND, hit(h, pos));
        check(h, p.getInventory().countItem(Items.TORCH) == 16 || p.getInventory().countItem(Items.BREAD) == 5, "nothing taken out of the open box");
        h.succeed();
    }

    @GameTest(template = T)
    public static void breakingDropsExactlyOnce(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 1, 1), b = new BlockPos(4, 1, 4);
        PackageBlockEntity open = pkg(h, PackageType.CLOTH_SACK, a);
        open.insert(new ItemStack(Items.WHEAT, 20), false);
        h.getLevel().destroyBlock(h.absolutePos(a), true);
        int wheat = 0, sacks = 0;
        for (ItemEntity e : drops(h, a)) {
            if (e.getItem().is(Items.WHEAT)) wheat += e.getItem().getCount();
            if (e.getItem().getItem() instanceof PackageItem) { sacks++; check(h, PackageItem.contents(e.getItem()).isEmpty(), "spilled sack still holds items"); }
        }
        check(h, wheat == 20 && sacks == 1, "open sack should spill 20 wheat + 1 empty sack, got " + wheat + " / " + sacks);
        for (ItemEntity e : drops(h, a)) e.discard();

        PackageBlockEntity closed = pkg(h, PackageType.LEATHER_BAG, b);
        closed.insert(new ItemStack(Items.DIAMOND, 3), false);
        while (!closed.isClosed()) closed.stepClose();
        h.getLevel().destroyBlock(h.absolutePos(b), true);
        var d = drops(h, b);
        check(h, d.size() == 1 && d.get(0).getItem().getItem() instanceof PackageItem
                && PackageItem.contents(d.get(0).getItem()).stream().mapToInt(ItemStack::getCount).sum() == 3, "closed bag should drop whole, got " + d);
        h.succeed();
    }

    @GameTest(template = T)
    public static void bundlesHoldOneKind(GameTestHelper h) {
        PackageBlockEntity logs = pkg(h, PackageType.LOG_BUNDLE, new BlockPos(2, 1, 2));
        check(h, logs.insert(new ItemStack(Items.OAK_LOG, 64), false).isEmpty(), "log bundle refused oak logs");
        check(h, !logs.canAccept(new ItemStack(Items.BIRCH_LOG)), "one kind of log per bundle");
        check(h, !logs.canAccept(new ItemStack(Items.OAK_PLANKS)), "planks are not logs");
        PackageBlockEntity bag = pkg(h, PackageType.PAPER_BAG, new BlockPos(4, 1, 4));
        check(h, !bag.canAccept(new ItemStack(Items.IRON_PICKAXE)) && !bag.canAccept(new ItemStack(Items.STONE)), "paper bags take small loose goods only");
        check(h, bag.canAccept(new ItemStack(Items.SUGAR)), "sugar fits a paper bag");
        h.succeed();
    }

    @GameTest(template = T)
    public static void cargoRidesAndFallsOff(GameTestHelper h) {
        Minecart cart = h.spawn(EntityType.MINECART, new Vec3(2.5, 1, 2.5));
        ItemStack crate = new ItemStack(ModItems.PACKAGES.get(PackageType.WOODEN_CRATE).get());
        crate.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.COAL, 64))));
        crate.set(ModComponents.PACKAGE.get(), new PackageInfo(true, "", "", "", "", false, -1));
        PackageEvents.setCargo(cart, crate);
        check(h, PackageEvents.cargo(cart).getItem() == crate.getItem(), "cargo not stored");
        cart.kill();
        h.runAfterDelay(2, () -> {
            boolean found = drops(h, new BlockPos(2, 1, 2)).stream().anyMatch(e -> e.getItem().getItem() instanceof PackageItem
                    && PackageItem.contents(e.getItem()).stream().mapToInt(ItemStack::getCount).sum() == 64);
            check(h, found, "the crate should fall off the destroyed minecart with its coal");
            h.succeed();
        });
    }

    @GameTest(template = T)
    public static void minigameAccuracyDrivesWork(GameTestHelper h) {
        var a = (com.realcraft.station.StationBlockEntity) placeStation(h, com.realcraft.station.StationType.CHOPPING_STUMP, new BlockPos(1, 1, 1));
        var b = (com.realcraft.station.StationBlockEntity) placeStation(h, com.realcraft.station.StationType.CHOPPING_STUMP, new BlockPos(4, 1, 4));
        a.place(new ItemStack(Items.OAK_LOG), 1, -1, false);
        b.place(new ItemStack(Items.OAK_LOG), 1, -1, false);
        Player p1 = h.makeMockPlayer(GameType.SURVIVAL), p2 = h.makeMockPlayer(GameType.SURVIVAL);
        check(h, a.applyMinigameStroke(p1, new ItemStack(Items.IRON_AXE), 1f), "perfect stroke refused");
        check(h, b.applyMinigameStroke(p2, new ItemStack(Items.IRON_AXE), 0f), "missed stroke refused");
        check(h, a.getProgress() > b.getProgress() * 4, "a perfect hit must do much more work: " + a.getProgress() + " vs " + b.getProgress());
        h.succeed();
    }

    private static net.minecraft.world.level.block.entity.BlockEntity placeStation(GameTestHelper h, com.realcraft.station.StationType t, BlockPos rel) {
        h.setBlock(rel.below(), Blocks.STONE);
        h.setBlock(rel, ModBlocks.station(t));
        return h.getBlockEntity(rel);
    }
}
