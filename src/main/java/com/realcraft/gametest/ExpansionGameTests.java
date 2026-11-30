package com.realcraft.gametest;

import com.realcraft.RealCraft;
import com.realcraft.accessory.Accessories;
import com.realcraft.casting.Alloying;
import com.realcraft.data.LiquidStack;
import com.realcraft.data.Sharpness;
import com.realcraft.data.ToolParts;
import com.realcraft.kinetic.KineticBlocks;
import com.realcraft.kinetic.MachineBlockEntity;
import com.realcraft.kinetic.MachineType;
import com.realcraft.kinetic.SourceBlockEntity;
import com.realcraft.liquid.JugBlockEntity;
import com.realcraft.liquid.Liquids;
import com.realcraft.quality.Quality;
import com.realcraft.registry.ModBlocks;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import com.realcraft.sharpen.SharpeningWheel;
import com.realcraft.station.Heat;
import com.realcraft.station.StationBlockEntity;
import com.realcraft.station.StationType;
import com.realcraft.storage.StorageBlockEntity;
import com.realcraft.storage.StorageType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.Map;

/** GameTests for the Advanced Crafting Expansion systems. */
@GameTestHolder(RealCraft.MODID)
@PrefixGameTestTemplate(false)
public class ExpansionGameTests {
    private static final String T = "empty";

    private static StationBlockEntity station(GameTestHelper h, StationType type, BlockPos rel) {
        h.setBlock(rel.below(), Blocks.STONE);
        h.setBlock(rel, ModBlocks.station(type));
        return (StationBlockEntity) h.getBlockEntity(rel);
    }

    private static Item item(String id) { return BuiltInRegistries.ITEM.get(RealCraft.id(id)); }

    private static void work(StationBlockEntity be, ItemStack tool, int max) {
        for (int i = 0; i < max && be.getOutput().isEmpty(); i++) be.applyWork(null, tool, 1f, false);
    }

    private static void check(GameTestHelper h, boolean cond, String msg) { if (!cond) h.fail(msg); }

    @GameTest(template = T)
    public static void alloysMixInTheTank(GameTestHelper h) {
        Map<String, Integer> tank = new HashMap<>();
        tank.put("copper", 90);
        tank.put("iron", 30);
        String made = null;
        for (int i = 0; i < 5; i++) { String m = Alloying.step(h.getLevel(), tank, 1000); if (m != null) made = m; }
        check(h, "bronze".equals(made), "no bronze made: " + tank);
        check(h, tank.getOrDefault("bronze", 0) == 120 && !tank.containsKey("copper") && !tank.containsKey("iron"), "wrong proportions: " + tank);
        Map<String, Integer> cold = new HashMap<>(Map.of("iron", 40, "carbon", 10));
        check(h, Alloying.step(h.getLevel(), cold, 500) == null, "steel must need heat");
        check(h, "steel".equals(Alloying.step(h.getLevel(), cold, 1100)), "no steel: " + cold);
        h.succeed();
    }

    @GameTest(template = T)
    public static void disassemblyDependsOnCondition(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.CARPENTER_TABLE, new BlockPos(2, 1, 2));
        check(h, be.place(new ItemStack(Items.IRON_PICKAXE), 1, -1, false) == 1, "pickaxe not placed");
        check(h, be.selectResult(item("iron_pickaxe_head")), "no disassembly plan");
        work(be, new ItemStack(ModItems.IRON_HAMMER.get()), 40);
        check(h, be.getOutput().is(item("iron_pickaxe_head")), "expected a pickaxe head, got " + be.getOutput());
        boolean stick = be.nonEmptyStacks().stream().anyMatch(s -> s.is(Items.STICK));
        check(h, stick, "the handle stick should be returned as well");
        // a broken-down tool gives nothing back: no infinite resources
        StationBlockEntity be2 = station(h, StationType.CARPENTER_TABLE, new BlockPos(4, 1, 2));
        ItemStack worn = new ItemStack(Items.IRON_SWORD);
        worn.setDamageValue(worn.getMaxDamage() - 5);
        be2.place(worn, 1, -1, false);
        check(h, !be2.selectResult(item("iron_sword_blade")), "a worn-out sword must not yield a full blade");
        h.succeed();
    }

    @GameTest(template = T)
    public static void physicalRepairKeepsEnchantments(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.SMITHING_ANVIL, new BlockPos(2, 1, 2));
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        var ench = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.EFFICIENCY);
        pick.enchant(ench, 3);
        pick.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Old Friend"));
        pick.setDamageValue(200);
        be.place(pick, 1, -1, false);
        be.place(new ItemStack(Items.IRON_INGOT), 1, -1, false);
        check(h, be.selectResult(Items.IRON_PICKAXE), "no repair plan");
        work(be, new ItemStack(ModItems.IRON_HAMMER.get()), 40);
        ItemStack out = be.getOutput();
        check(h, out.is(Items.IRON_PICKAXE), "expected repaired pickaxe, got " + out);
        check(h, out.getDamageValue() < 200 && out.getDamageValue() > 0, "repair should be partial: " + out.getDamageValue());
        check(h, out.getEnchantmentLevel(ench) == 3, "enchantment lost");
        check(h, "Old Friend".equals(out.getHoverName().getString()), "name lost");
        check(h, be.nonEmptyStacks().isEmpty(), "materials not consumed");
        h.succeed();
    }

    @GameTest(template = T)
    public static void sharpeningGivesChargesAndLimitedRepair(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.SHARPENING_WHEEL.get());
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(200);
        for (int i = 0; i < 200; i++) SharpeningWheel.stroke(sword, null, h.getLevel(), h.absolutePos(pos), 1f);
        Sharpness sh = sword.get(ModComponents.SHARPNESS.get());
        check(h, sh != null && sh.charges() == Sharpness.MAX_CHARGES, "charges " + sh);
        int cap = sword.getMaxDamage() * 6 / 100;
        check(h, sword.getDamageValue() >= 200 - cap && sword.getDamageValue() < 200, "repair must be small but present: " + sword.getDamageValue());
        h.succeed();
    }

    @GameTest(template = T)
    public static void liquidsPourBetweenContainers(GameTestHelper h) {
        BlockPos jug = new BlockPos(1, 1, 2), cauldron = new BlockPos(3, 1, 2);
        h.setBlock(jug, ModBlocks.JUG.get());
        h.setBlock(cauldron, Blocks.CAULDRON);
        var lvl = h.getLevel();
        check(h, Liquids.fill(lvl, h.absolutePos(jug), new LiquidStack("water", 1000), false) == 1000, "jug did not take 1000 mB");
        check(h, ((JugBlockEntity) h.getBlockEntity(jug)).getLiquid().amount() == 1000, "jug level");
        int put = 0;
        for (int i = 0; i < 5; i++) {   // the jug pours into the cauldron level by level (333 mB each)
            int can = Liquids.fill(lvl, h.absolutePos(cauldron), new LiquidStack("water", 333), true);
            if (can == 0) break;
            LiquidStack taken = Liquids.drain(lvl, h.absolutePos(jug), "water", can, false);
            put += Liquids.fill(lvl, h.absolutePos(cauldron), taken, false);
        }
        check(h, put == 999, "cauldron accepted " + put);
        check(h, ((JugBlockEntity) h.getBlockEntity(jug)).getLiquid().amount() == 1, "jug should keep the rest");
        check(h, h.getBlockState(cauldron).is(Blocks.WATER_CAULDRON) && h.getBlockState(cauldron).getValue(BlockStateProperties.LEVEL_CAULDRON) == 3, "cauldron not full");
        check(h, Liquids.fill(lvl, h.absolutePos(cauldron), new LiquidStack("lava", 1000), true) == 0, "lava must not mix into water");
        ItemStack bottle = Liquids.fillContainer(new ItemStack(Items.GLASS_BOTTLE), new LiquidStack("water", 250));
        check(h, bottle.is(Items.POTION), "bottle not filled: " + bottle);
        h.succeed();
    }

    @GameTest(template = T)
    public static void customToolAssembly(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.CARPENTER_TABLE, new BlockPos(2, 1, 2));
        ItemStack handle = new ItemStack(ModItems.TOOL_HANDLE.get());
        handle.set(ModComponents.VARIANT.get(), "cherry");
        be.place(new ItemStack(item("steel_pickaxe_head")), 1, -1, false);
        be.place(handle, 1, -1, false);
        be.place(new ItemStack(ModItems.LEATHER_STRIP.get()), 1, -1, false);
        be.place(new ItemStack(ModItems.CUT_DIAMOND.get()), 1, -1, false);
        check(h, be.selectResult(ModItems.CUSTOM_PICKAXE.get()), "no custom pickaxe plan; plans=" + be.getPlans().size());
        work(be, new ItemStack(ModItems.IRON_HAMMER.get()), 40);
        ItemStack out = be.getOutput();
        ToolParts p = out.get(ModComponents.TOOL_PARTS.get());
        check(h, out.is(ModItems.CUSTOM_PICKAXE.get()) && p != null, "expected custom pickaxe, got " + out);
        check(h, "steel".equals(p.head()) && "cherry".equals(p.handle()) && "leather".equals(p.binding()) && "diamond".equals(p.inlay()), "parts " + p);
        check(h, out.getMaxDamage() > new ItemStack(Items.IRON_PICKAXE).getMaxDamage(), "steel should outlast iron: " + out.getMaxDamage());
        check(h, out.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "steel pickaxe must mine diamond ore");
        h.succeed();
    }

    @GameTest(template = T)
    public static void qualityScalesDurability(GameTestHelper h) {
        ItemStack a = new ItemStack(Items.IRON_AXE), b = new ItemStack(Items.IRON_AXE);
        Quality.apply(a, Quality.MASTERWORK);
        Quality.apply(b, Quality.LOW);
        check(h, Quality.of(a) == Quality.MASTERWORK && Quality.of(b) == Quality.LOW, "quality not stored");
        check(h, a.getMaxDamage() > 250 && b.getMaxDamage() < 250 && b.getMaxDamage() > 100, "durability " + a.getMaxDamage() + " / " + b.getMaxDamage());
        h.succeed();
    }

    @GameTest(template = T)
    public static void jewelryGrantsEffects(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        ItemStack ring = new ItemStack(ModItems.JEWELRY.get(com.realcraft.jewelry.JewelryItem.Kind.RING).get());
        ring.set(ModComponents.VARIANT.get(), "emerald");
        double before = p.getAttributeValue(Attributes.LUCK);
        check(h, Accessories.equip(p, ring), "ring not equipped");
        check(h, Accessories.get(p).get(Accessories.RING1).getItem() == ring.getItem() || !Accessories.get(p).get(Accessories.RING1).isEmpty(), "ring slot empty");
        check(h, p.getAttributeValue(Attributes.LUCK) > before, "luck not raised: " + p.getAttributeValue(Attributes.LUCK));
        Accessories.get(p).set(Accessories.RING1, ItemStack.EMPTY);
        Accessories.changed(p);
        check(h, p.getAttributeValue(Attributes.LUCK) == before, "effect must go away when removed");
        h.succeed();
    }

    @GameTest(template = T)
    public static void storageHoldsOnlyFittingItems(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.STORAGE.get(StorageType.INGOT_RACK).get());
        StorageBlockEntity be = (StorageBlockEntity) h.getBlockEntity(pos);
        check(h, be.insert(0, new ItemStack(Items.IRON_INGOT, 5), false).isEmpty(), "ingots refused");
        check(h, !be.insert(1, new ItemStack(Items.OAK_LOG), true).isEmpty(), "ingot rack must refuse logs");
        check(h, be.extract(0, 64, false).getCount() == 5, "extract");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 400)
    public static void handCrankDrivesMechanicalSaw(GameTestHelper h) {
        BlockPos crank = new BlockPos(1, 1, 2), shaft = new BlockPos(2, 1, 2), saw = new BlockPos(3, 1, 2);
        h.setBlock(crank, ModBlocks.HAND_CRANK.get().defaultBlockState().setValue(KineticBlocks.FACING, Direction.WEST));
        h.setBlock(shaft, ModBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        h.setBlock(saw, ModBlocks.MACHINES.get(MachineType.MECHANICAL_SAW).get().defaultBlockState().setValue(KineticBlocks.FACING, Direction.NORTH));
        MachineBlockEntity m = (MachineBlockEntity) h.getBlockEntity(saw);
        check(h, m.insert(new ItemStack(Items.OAK_LOG, 2), false).isEmpty(), "saw refused logs");
        h.succeedWhen(() -> {
            ((SourceBlockEntity) h.getBlockEntity(crank)).crank();
            h.assertTrue(m.getSpeed() != 0, "saw is not turning");
            h.assertTrue(m.getInput().getCount() < 2 || m.getOutput().is(Items.OAK_PLANKS)
                    || !h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(saw)).inflate(3)).isEmpty(),
                    "no planks yet, progress " + m.getProgress());
        });
    }

    @GameTest(template = T)
    public static void smithViseNeedsClamping(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        StationBlockEntity be = station(h, StationType.SMITH_VISE, pos);
        ItemStack hotIron = new ItemStack(Items.IRON_INGOT);
        Heat.set(hotIron, 900);
        be.place(hotIron, 1, -1, false);
        check(h, be.currentPlan() != null, "no vise plan for iron");
        work(be, new ItemStack(ModItems.IRON_DRILL.get()), 10);
        check(h, be.getOutput().isEmpty(), "worked without clamping");
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), false);
        for (int i = 0; i < 4; i++) be.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit);
        check(h, be.isClamped(), "vise not clamped");
        Heat.set(be.getSlot(0), 900);
        work(be, new ItemStack(ModItems.IRON_DRILL.get()), 60);
        check(h, be.getOutput().is(ModItems.IRON_ROD.get()), "expected iron rods, got " + be.getOutput());
        h.succeed();
    }

    @GameTest(template = T)
    public static void painterTableDyesWool(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.PAINTER_TABLE, new BlockPos(2, 1, 2));
        ItemStack pot = new ItemStack(ModItems.PAINT_POT.get());
        pot.set(ModComponents.VARIANT.get(), "red");
        pot.set(ModComponents.CHARGES.get(), 16);
        be.place(new ItemStack(Items.WHITE_WOOL, 4), 4, -1, false);
        be.place(pot, 1, -1, false);
        check(h, be.selectResult(Items.RED_WOOL), "no painting plan; plans=" + be.getPlans().size());
        work(be, new ItemStack(ModItems.PAINT_BRUSH.get()), 60);
        check(h, be.getOutput().is(Items.RED_WOOL) && be.getOutput().getCount() == 4, "expected 4 red wool, got " + be.getOutput());
        ItemStack left = be.nonEmptyStacks().stream().filter(s -> s.is(ModItems.PAINT_POT.get())).findFirst().orElse(ItemStack.EMPTY);
        check(h, left.getOrDefault(ModComponents.CHARGES.get(), 16) == 15, "one charge should be used: " + left);
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 1600)
    public static void dryingRackDriesKelp(GameTestHelper h) {
        StationBlockEntity be = station(h, StationType.DRYING_RACK, new BlockPos(2, 1, 2));
        h.getLevel().setDayTime(6000);
        check(h, be.place(new ItemStack(Items.KELP), 1, -1, false) == 1, "rack refused kelp");
        h.succeedWhen(() -> h.assertTrue(be.nonEmptyStacks().stream().anyMatch(s -> s.is(Items.DRIED_KELP)) || be.getOutput().is(Items.DRIED_KELP),
                "kelp not dry yet, factor " + be.dryingFactor()));
    }
}
