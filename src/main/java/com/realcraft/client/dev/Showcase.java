package com.realcraft.client.dev;

import com.realcraft.RealCraft;
import com.realcraft.automation.TripHammerBlockEntity;
import com.realcraft.client.CraftsmansBookScreen;
import com.realcraft.registry.ModBlocks;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import com.realcraft.station.Heat;
import com.realcraft.station.StationBlock;
import com.realcraft.station.StationBlockEntity;
import com.realcraft.station.StationType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Development-only showcase used to verify rendering: builds a scene with every station mid-work in the integrated
 * server, takes screenshots from several cameras and quits. Enabled only with {@code -Drealcraft.showcase=true}.
 */
@EventBusSubscriber(modid = RealCraft.MODID, value = Dist.CLIENT)
public final class Showcase {
    private static final boolean ENABLED = Boolean.getBoolean("realcraft.showcase");
    private static int tick = -1;
    private static final List<StationBlockEntity> WORKING = new ArrayList<>();
    private static final BlockPos O = new BlockPos(0, -60, 4);

    private Showcase() {}

    private record Shot(int at, String name, double x, double y, double z, float yaw, float pitch, Runnable extra) {}

    private static final List<Shot> SHOTS = List.of(
            new Shot(140, "01_overview", 17.5, -56.0, -6.0, 0f, 24f, null),
            new Shot(200, "02_wood", 2.0, -58.6, 1.8, 0f, 30f, null),
            new Shot(260, "03_smithing", 8.0, -58.6, 1.8, 0f, 30f, null),
            new Shot(320, "04_kitchen", 14.0, -58.6, 1.8, 0f, 30f, null),
            new Shot(380, "05_textile_pottery", 19.0, -58.6, 1.8, 0f, 30f, null),
            new Shot(440, "06_alchemy_mechanisms", 24.5, -58.6, 1.8, 0f, 30f, null),
            new Shot(500, "07_assembly_casting", 30.0, -58.6, 1.8, 0f, 30f, null),
            new Shot(560, "08_anvil_label", 8.5, -58.9, 2.6, 0f, 38f, null),
            new Shot(620, "09_forge_label", 6.5, -58.9, 2.6, 0f, 38f, null),
            new Shot(650, "12_hand_label", 8.5, -58.9, 1.2, 0f, 30f, null),
            new Shot(680, "10_book", 17.5, -56.0, -6.0, 0f, 24f, () -> Minecraft.getInstance().setScreen(new CraftsmansBookScreen("pickaxe"))),
            new Shot(770, "13_casting_pour_a", 35.2, -58.7, 3.2, -90f, 18f, null),
            new Shot(780, "13_casting_pour_b", 35.2, -58.7, 3.2, -90f, 18f, null),
            new Shot(790, "13_casting_pour_c", 35.2, -58.7, 3.2, -90f, 18f, null),
            new Shot(800, "13_casting_pour_d", 35.2, -58.7, 3.2, -90f, 18f, null),
            new Shot(810, "13_casting_pour_e", 35.2, -58.7, 3.2, -90f, 18f, null),
            new Shot(860, "14_ghost_label", 4.5, -58.9, 2.4, 0f, 40f, () -> Minecraft.getInstance().player.getInventory().selected = 8),
            new Shot(920, "15_inventory_3d", 17.5, -56.0, -6.0, 0f, 24f, () -> {
                server(l -> l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "gamemode survival @a"));
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(
                        new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
            }),
            new Shot(740, "11_book_anvil", 17.5, -56.0, -6.0, 0f, 24f, () -> Minecraft.getInstance().setScreen(new CraftsmansBookScreen("железная кирка"))));

    private static boolean worldRequested;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post e) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        if (!worldRequested && mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen title) {
            worldRequested = true;
            String name = "showcase_" + System.currentTimeMillis();
            var settings = new net.minecraft.world.level.LevelSettings(name, net.minecraft.world.level.GameType.CREATIVE, false,
                    net.minecraft.world.Difficulty.PEACEFUL, true, new net.minecraft.world.level.GameRules(),
                    net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(name, settings, new net.minecraft.world.level.levelgen.WorldOptions(42L, false, false),
                    reg -> reg.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                            .getHolderOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT).value().createWorldDimensions(), title);
            return;
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        tick++;
        if (tick == 40) server(Showcase::buildScene);
        if (tick > 60 && tick % 6 == 0) server(l -> {
            for (StationBlockEntity be : WORKING) {
                // keep things visibly busy without finishing them
                if (be.getProgress() < 2f) be.applyWork(null, toolFor(be.type), 0.05f, false);
                else be.triggerAnim();
                if (be.type == StationType.SMITHING_ANVIL) for (ItemStack s : be.nonEmptyStacks()) Heat.set(s, 1150);
            }
        });
        for (Shot s : SHOTS) {
            if (tick == s.at - 30) {
                mc.setScreen(null);
                mc.options.hideGui = !s.name.contains("label");
                String cmd = String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", s.x, s.y, s.z, s.yaw, s.pitch);
                server(l -> l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), cmd));
                if (s.extra != null) mc.execute(() -> {});
            }
            if (tick == s.at - 10 && s.extra != null) s.extra.run();
            if (tick == s.at && s.name.startsWith("13")) server(l -> {
                var sm = (com.realcraft.casting.SmelterBlockEntity) l.getBlockEntity(O.offset(37, 1, 0));
                var fa = (com.realcraft.casting.FaucetBlockEntity) l.getBlockEntity(O.offset(37, 1, -1));
                var tb = (StationBlockEntity) l.getBlockEntity(O.offset(37, 0, -1));
                RealCraft.LOGGER.info("Showcase casting: smelter={} temp={} tank={} faucet={} streaming={} auto={} table cast={}/{} out={} slots={}",
                        sm, sm == null ? 0 : sm.getTemperature(), sm == null ? null : sm.getTank(), fa, fa == null ? false : fa.isStreaming(),
                        fa == null ? false : fa.isAuto(), tb == null ? -1 : tb.getCastAmount(), tb == null ? -1 : tb.getCastNeed(),
                        tb == null ? null : tb.getOutput(), tb == null ? null : tb.nonEmptyStacks());
            });
            if (tick == s.at) {
                Screenshot.grab(mc.gameDirectory, "realcraft_" + s.name + ".png", mc.getMainRenderTarget(), c -> RealCraft.LOGGER.info("Showcase: {}", c.getString()));
            }
        }
        if (tick == SHOTS.stream().mapToInt(Shot::at).max().orElse(0) + 20) mc.stop();
    }

    private static ItemStack toolFor(StationType t) {
        return switch (t) {
            case CHOPPING_STUMP -> new ItemStack(Items.IRON_AXE);
            case SAWMILL -> new ItemStack(ModItems.IRON_SAW.get());
            case SMITHING_ANVIL, ASSEMBLY_WORKBENCH -> new ItemStack(ModItems.IRON_HAMMER.get());
            case STONEMASON_TABLE -> new ItemStack(ModItems.IRON_CHISEL.get());
            case CARPENTER_TABLE -> new ItemStack(ModItems.IRON_PLANE.get());
            case KITCHEN_TABLE -> new ItemStack(ModItems.ROLLING_PIN.get());
            case SEWING_TABLE -> new ItemStack(ModItems.IRON_NEEDLE.get());
            case MECHANISM_TABLE -> new ItemStack(ModItems.IRON_PINCERS.get());
            case MORTAR -> new ItemStack(ModItems.STONE_PESTLE.get());
            default -> ItemStack.EMPTY;
        };
    }

    private static void server(Consumer<ServerLevel> job) {
        var srv = Minecraft.getInstance().getSingleplayerServer();
        srv.execute(() -> job.accept(srv.overworld()));
    }

    private static StationBlockEntity put(ServerLevel l, StationType t, int dx, ItemStack... items) {
        BlockPos p = O.offset(dx, 0, 0);
        BlockState st = ModBlocks.station(t).defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH);
        l.setBlock(p, st, 3);
        StationBlockEntity be = (StationBlockEntity) l.getBlockEntity(p);
        for (ItemStack s : items) be.place(s, s.getCount(), -1, false);
        return be;
    }

    private static void grid(StationBlockEntity be, ItemStack... cells) {
        for (int i = 0; i < cells.length; i++) if (!cells[i].isEmpty()) be.place(cells[i], 1, i, false);
    }

    private static void fuel(ServerLevel l, StationBlockEntity be, ItemStack fuel) {
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
        be.interact(p, InteractionHand.MAIN_HAND, fuel, new BlockHitResult(Vec3.atCenterOf(be.getBlockPos()), Direction.UP, be.getBlockPos(), false));
    }

    private static void buildScene(ServerLevel l) {
        var srv = l.getServer();
        for (String c : new String[]{"time set 6000", "weather clear", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "gamerule doWeatherCycle false", "kill @e[type=!player]", "fill -3 -61 -6 40 -61 12 minecraft:spruce_planks",
                "fill -3 -60 -6 40 -50 12 minecraft:air"}) {
            srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withSuppressedOutput(), c);
        }
        for (var sp : l.players()) {
            sp.getAbilities().flying = true;
            sp.onUpdateAbilities();
            ItemStack tongs = new ItemStack(ModItems.SMITHING_TONGS.get());
            ItemStack held = new ItemStack(BuiltInRegistries.ITEM.get(RealCraft.id("iron_pickaxe_head")));
            Heat.set(held, 1100);
            com.realcraft.item.TongsItem.setHeld(tongs, held);
            ItemStack ingot = new ItemStack(Items.IRON_INGOT, 3);
            Heat.set(ingot, 1000);
            ItemStack plate = new ItemStack(ModItems.IRON_PLATE.get(), 2);
            Heat.set(plate, 900);
            ItemStack[] bar = {tongs, ingot, plate, new ItemStack(ModItems.IRON_HAMMER.get()), new ItemStack(ModItems.IRON_SAW.get()),
                    new ItemStack(ModItems.FLINT_HATCHET.get()), new ItemStack(ModItems.CUT_DIAMOND.get()), new ItemStack(ModItems.ROLLING_PIN.get()),
                    new ItemStack(Items.OAK_LOG, 16)};
            for (int i = 0; i < 9; i++) sp.getInventory().setItem(i, bar[i]);
            String[] inv = {"stone_hammer", "iron_hammer", "diamond_hammer", "rolling_pin", "stone_pestle", "iron_plate", "gold_plate",
                    "cut_diamond", "cut_emerald", "dough", "flat_dough", "flour", "cake_batter", "thread", "cloth", "leather_panel",
                    "unfired_vase", "unfired_flower_pot", "ingot_mold", "pickaxe_head_mold", "axe_head_mold", "sword_blade_mold",
                    "plate_mold", "bottle_mold", "smelter", "faucet", "iron_saw"};
            for (int i = 0; i < inv.length && i < 27; i++) sp.getInventory().setItem(9 + i, new ItemStack(BuiltInRegistries.ITEM.get(RealCraft.id(inv[i]))));
            sp.getInventory().selected = 0;
        }
        WORKING.clear();
        WORKING.add(put(l, StationType.CHOPPING_STUMP, 0, new ItemStack(Items.OAK_LOG)));
        WORKING.add(put(l, StationType.SAWMILL, 2, new ItemStack(Items.BIRCH_LOG)));
        WORKING.add(put(l, StationType.CARPENTER_TABLE, 4, new ItemStack(Items.SPRUCE_LOG)));
        StationBlockEntity forge = put(l, StationType.FORGE, 6);
        fuel(l, forge, new ItemStack(Items.COAL_BLOCK));
        ItemStack hot = new ItemStack(Items.IRON_INGOT, 2);
        forge.place(hot, 2, -1, false);
        forge.place(new ItemStack(Items.GOLD_INGOT), 1, -1, false);
        ItemStack billet = new ItemStack(Items.IRON_INGOT, 3);
        Heat.set(billet, 1150);
        StationBlockEntity anvil = put(l, StationType.SMITHING_ANVIL, 8, billet);
        anvil.selectResult(BuiltInRegistries.ITEM.get(RealCraft.id("iron_pickaxe_head")));
        WORKING.add(anvil);
        StationBlockEntity tub = put(l, StationType.QUENCH_TUB, 10);
        var fp = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
        fp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        tub.interact(fp, InteractionHand.MAIN_HAND, fp.getMainHandItem(), new BlockHitResult(Vec3.atCenterOf(tub.getBlockPos()), Direction.UP, tub.getBlockPos(), false));
        WORKING.add(put(l, StationType.STONEMASON_TABLE, 12, new ItemStack(Items.STONE, 3)));
        WORKING.add(put(l, StationType.KITCHEN_TABLE, 13, new ItemStack(ModItems.DOUGH.get())));
        StationBlockEntity stove = put(l, StationType.KITCHEN_STOVE, 14, new ItemStack(Items.BEEF), new ItemStack(Items.PORKCHOP), new ItemStack(Items.POTATO));
        fuel(l, stove, new ItemStack(Items.COAL));
        WORKING.add(put(l, StationType.MILLSTONE, 15, new ItemStack(Items.WHEAT, 8)));
        WORKING.add(put(l, StationType.MORTAR, 16, new ItemStack(Items.NETHER_WART, 2)));
        WORKING.add(put(l, StationType.WEAVING_LOOM, 18, new ItemStack(ModItems.THREAD.get(), 4)));
        WORKING.add(put(l, StationType.SEWING_TABLE, 19, new ItemStack(ModItems.LEATHER_PANEL.get(), 5), new ItemStack(ModItems.THREAD.get(), 2)));
        StationBlockEntity wheel = put(l, StationType.POTTERY_WHEEL, 20, new ItemStack(Items.CLAY_BALL, 4));
        wheel.selectResult(ModItems.UNFIRED_VASE.get());
        WORKING.add(wheel);
        StationBlockEntity alch = put(l, StationType.ALCHEMY_TABLE, 23);
        alch.place(PotionContents.createItemStack(Items.POTION, Potions.WATER), 1, -1, false);
        alch.place(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD), 1, -1, false);
        alch.place(PotionContents.createItemStack(Items.POTION, Potions.WATER), 1, -1, false);
        ItemStack wart = new ItemStack(Items.NETHER_WART, 2);
        wart.set(ModComponents.GROUND.get(), Unit.INSTANCE);
        alch.place(wart, 2, -1, false);
        fuel(l, alch, new ItemStack(Items.BLAZE_POWDER));
        StationBlockEntity mech = put(l, StationType.MECHANISM_TABLE, 25);
        grid(mech, new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COBBLESTONE),
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.REDSTONE), new ItemStack(Items.COBBLESTONE));
        WORKING.add(mech);
        StationBlockEntity asm = put(l, StationType.ASSEMBLY_WORKBENCH, 27);
        grid(asm, new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY,
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS));
        WORKING.add(asm);
        StationBlockEntity cast = put(l, StationType.CASTING_TABLE, 29, new ItemStack(ModItems.BOTTLE_MOLD.get()));
        ItemStack glass = new ItemStack(ModItems.MOLTEN_GLASS.get());
        Heat.set(glass, 1100);
        cast.place(glass, 1, -1, false);
        StationBlockEntity ground = put(l, StationType.GROUND_SPOT, 31, new ItemStack(Items.STICK, 2), new ItemStack(ModItems.FLINT_BLADE.get(), 2), new ItemStack(ModItems.CORDAGE.get()));
        WORKING.add(ground);
        l.setBlock(O.offset(31, -1, 0), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        // trip hammer over a second stump
        StationBlockEntity stump2 = put(l, StationType.CHOPPING_STUMP, 33, new ItemStack(Items.CHERRY_LOG));
        l.setBlock(O.offset(33, 1, 0), ModBlocks.TRIP_HAMMER.get().defaultBlockState(), 3);
        ((TripHammerBlockEntity) l.getBlockEntity(O.offset(33, 1, 0))).setTool(new ItemStack(Items.IRON_AXE));
        WORKING.add(stump2);
        l.setBlock(O.offset(35, 0, 0), ModBlocks.CERAMIC_VASE.get().defaultBlockState(), 3);
        // smelter -> faucet -> casting table
        l.setBlock(O.offset(37, 0, 0), Blocks.BRICKS.defaultBlockState(), 3);
        l.setBlock(O.offset(37, 1, 0), ModBlocks.SMELTER.get().defaultBlockState(), 3);
        var smelter = (com.realcraft.casting.SmelterBlockEntity) l.getBlockEntity(O.offset(37, 1, 0));
        smelter.addFuel(new ItemStack(Items.COAL_BLOCK));
        smelter.addFuel(new ItemStack(Items.COAL_BLOCK));
        smelter.insert(new ItemStack(Items.IRON_INGOT, 64), false);
        smelter.insert(new ItemStack(Items.IRON_INGOT, 64), false);
        smelter.insert(new ItemStack(Items.RAW_GOLD, 4), false);
        l.setBlock(O.offset(37, 1, -1), ModBlocks.FAUCET.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH), 3);
        BlockPos tablePos = O.offset(37, 0, -1);
        l.setBlock(tablePos, ModBlocks.station(StationType.CASTING_TABLE).defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH), 3);
        ((StationBlockEntity) l.getBlockEntity(tablePos)).place(new ItemStack(BuiltInRegistries.ITEM.get(RealCraft.id("sword_blade_mold"))), 1, -1, false);
        ((com.realcraft.casting.FaucetBlockEntity) l.getBlockEntity(O.offset(37, 1, -1))).toggleAuto();
        // a hopper under the table collects finished castings -> fully automatic production line
        l.setBlock(tablePos.below(), Blocks.HOPPER.defaultBlockState(), 3);
        l.setBlock(tablePos.below().north(), Blocks.CHEST.defaultBlockState(), 3);

        // the hot billet in the tub, steaming
        ItemStack part = new ItemStack(BuiltInRegistries.ITEM.get(RealCraft.id("iron_sword_blade")));
        Heat.set(part, 900);
        tub.place(part, 1, -1, false);
    }
}
