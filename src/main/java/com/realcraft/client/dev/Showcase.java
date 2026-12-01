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
import com.realcraft.station.WorkPlan;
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
            new Shot(1000, "16_expansion_overview", 21.0, -51.0, 2.5, 0f, 45f, null),
            new Shot(1060, "17_workshops", 4.5, -58.4, 6.6, 0f, 32f, null),
            new Shot(1120, "18_casting_liquids", 13.0, -58.4, 7.2, 0f, 32f, null),
            new Shot(1180, "19_storage", 21.0, -58.2, 6.4, 0f, 26f, null),
            new Shot(1240, "20_machines", 31.0, -58.0, 6.6, 0f, 30f, null),
            new Shot(1300, "21_building_paint", 40.0, -58.2, 6.0, 0f, 22f, null),
            new Shot(1360, "22_blueprint_label", 3.5, -58.2, 2.5, 0f, 56f, null),
            new Shot(1430, "23_player_jewelry", 17.5, -58.4, -3.0, 180f, 8f, () -> {
                Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                Minecraft.getInstance().player.getInventory().selected = 1;
                server(l -> l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "gamemode survival @a"));
            }),
            new Shot(1500, "24_custom_tool_hand_label", 17.5, -58.4, -3.0, 0f, 10f, () -> {
                Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                Minecraft.getInstance().player.getInventory().selected = 1;
            }),
            new Shot(1560, "25_engraving_editor", 17.5, -58.4, -3.0, 0f, 10f, () -> com.realcraft.client.ClientAccess.openEngraving(O.offset(4, 0, 6))),
            new Shot(1620, "26_accessories_gui", 17.5, -58.4, -3.0, 0f, 10f, () -> {
                Minecraft.getInstance().setScreen(null);
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.realcraft.network.Payloads.OpenAccessories());
            }),
            new Shot(1700, "27_packages_left", 7.0, -58.2, 13.0, 0f, 26f, null),
            new Shot(1760, "28_packages_right", 22.0, -58.2, 13.0, 0f, 26f, null),
            new Shot(1820, "29_packages_open", 9.0, -57.4, 14.0, 0f, 52f, () -> Minecraft.getInstance().player.getInventory().selected = 8),
            new Shot(1880, "30_heat_colors", 32.8, -58.9, 14.9, 0f, 58f, null),
            new Shot(1960, "31_cargo", 38.5, -57.8, 13.0, 0f, 34f, null),
            new Shot(2030, "32_carry_third", 17.5, -60.0, 8.5, 180f, 8f, () -> {
                Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                Minecraft.getInstance().player.getInventory().selected = 4;
            }),
            new Shot(2090, "33_carry_first_label", 17.5, -60.0, 8.5, 0f, 12f, () -> {
                Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                Minecraft.getInstance().player.getInventory().selected = 4;
            }),
            new Shot(2150, "34_thermometer_label", 6.5, -60.0, 2.0, 0f, 26f, () -> Minecraft.getInstance().player.getInventory().selected = 5),
            new Shot(2210, "35_label_gui", 6.5, -60.0, 2.0, 0f, 42f, () -> com.realcraft.client.ClientAccess.openPackageLabel(O.offset(13, 0, 12))),
            new Shot(2270, "36_minigame_aim", 0.5, -60.0, 2.2, 0f, 30f, () -> mini(O, "AIM", "CHOP", new ItemStack(Items.IRON_AXE))),
            new Shot(2330, "37_minigame_timing", 8.5, -60.0, 2.2, 0f, 30f, () -> mini(O.offset(8, 0, 0), "TIMING", "HAMMER", new ItemStack(ModItems.IRON_HAMMER.get()))),
            new Shot(2390, "38_minigame_stroke", 2.5, -60.0, 2.2, 0f, 30f, () -> mini(O.offset(2, 0, 0), "STROKE", "SAW", new ItemStack(ModItems.IRON_SAW.get()))),
            new Shot(2500, "40_minigame_points", 12.5, -60.0, 2.2, 0f, 30f, () -> mini(O.offset(12, 0, 0), "POINTS", "CHISEL", new ItemStack(ModItems.IRON_CHISEL.get()))),
            new Shot(2560, "41_minigame_circle", 16.5, -60.0, 2.2, 0f, 30f, () -> mini(O.offset(16, 0, 0), "CIRCLE", "GRIND", new ItemStack(ModItems.STONE_PESTLE.get()))),
            new Shot(2620, "42_minigame_trace", 19.5, -60.0, 2.2, 0f, 30f, () -> mini(O.offset(19, 0, 0), "TRACE", "SEW", new ItemStack(ModItems.IRON_NEEDLE.get()))),
            new Shot(2680, "43_minigame_pressure", 8.5, -60.0, 8.0, 0f, 30f, () -> mini(O.offset(8, 0, 6), "PRESSURE", "DRILL", new ItemStack(ModItems.IRON_DRILL.get()))),
            new Shot(2440, "39_book_fixed", 0.5, -60.0, 2.2, 0f, 30f, () -> Minecraft.getInstance().setScreen(new CraftsmansBookScreen("доски"))),
            new Shot(740, "11_book_anvil", 17.5, -56.0, -6.0, 0f, 24f, () -> Minecraft.getInstance().setScreen(new CraftsmansBookScreen("железная кирка"))));

    private static boolean worldRequested;

    private static void mini(BlockPos pos, String mode, String action, ItemStack tool) {
        Minecraft.getInstance().setScreen(new com.realcraft.client.MinigameScreen(pos, com.realcraft.client.MinigameScreen.Mode.valueOf(mode),
                com.realcraft.station.WorkAction.valueOf(action), tool, 99).demo(7, 0.95f));
    }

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
        if (tick >= 950 && tick <= 1000 || tick >= 1650 && tick <= 1985) mc.player.getAbilities().flying = true;   // hover for raised cameras
        if (tick == 1650) server(l -> {
            l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "gamemode creative @a");
            for (var sp : l.players()) { sp.getAbilities().flying = true; sp.onUpdateAbilities(); }
        });
        if (tick == 1990) server(l -> l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "gamemode survival @a"));
        if (tick > 1600 && tick % 10 == 0) server(Showcase::keepHeatShow);
        if (tick == 40) server(Showcase::buildScene);
        if (tick > 60 && tick % 10 == 0) server(Showcase::keepExpansionBusy);
        if (tick == 950) server(l -> {   // back to flying for the expansion overview cameras
            l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "gamemode creative @a");
            for (var sp : l.players()) { sp.getAbilities().flying = true; sp.onUpdateAbilities(); }
        });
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
                RealCraft.LOGGER.info("Showcase shot {} at {} flying={} mode={}", s.name, mc.player.position(), mc.player.getAbilities().flying, mc.gameMode.getPlayerMode());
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
            case PAINTER_TABLE -> new ItemStack(ModItems.PAINT_BRUSH.get());
            case JEWELER_TABLE -> new ItemStack(ModItems.IRON_PINCERS.get());
            case WOOD_VISE -> new ItemStack(ModItems.IRON_KNIFE.get());
            case SMITH_VISE -> new ItemStack(ModItems.IRON_DRILL.get());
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
                "gamerule doWeatherCycle false", "kill @e[type=!player]", "fill -3 -61 -6 44 -61 22 minecraft:spruce_planks",
                "fill -3 -60 -6 44 -50 22 minecraft:air"}) {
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
        buildExpansion(l);
        buildPackaging(l);
    }

    // ------------------------------------------------------------------------------------------ expansion row (z + 6)

    private static final List<BlockPos> CRANKS = new ArrayList<>();

    private static BlockPos at(int dx, int dy) { return O.offset(dx, dy, 6); }

    private static StationBlockEntity put2(ServerLevel l, StationType t, int dx, ItemStack... items) {
        BlockPos p = at(dx, 0);
        l.setBlock(p, ModBlocks.station(t).defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH), 3);
        StationBlockEntity be = (StationBlockEntity) l.getBlockEntity(p);
        for (ItemStack s : items) be.place(s, s.getCount(), -1, false);
        return be;
    }

    private static BlockHitResult hitOf(BlockPos p) { return new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false); }

    private static ItemStack named(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(RealCraft.id(id))); }

    static ItemStack customTool(net.minecraft.world.item.Item item, String head, int shape, String wood, int color, String bind, String fit, String gem) {
        ItemStack r = new ItemStack(item);
        r.set(ModComponents.TOOL_PARTS.get(), new com.realcraft.data.ToolParts(head, shape, wood, color, bind, fit, gem));
        com.realcraft.tools.CustomTools.finish(r, com.realcraft.tools.CustomToolItems.typeOf(item));
        com.realcraft.quality.Quality.apply(r, com.realcraft.quality.Quality.MASTERWORK);
        return r;
    }

    private static ItemStack jewel(com.realcraft.jewelry.JewelryItem.Kind k, String gem) {
        ItemStack s = new ItemStack(ModItems.JEWELRY.get(k).get());
        s.set(ModComponents.VARIANT.get(), gem);
        return s;
    }

    private static ItemStack pot(String color) {
        ItemStack p = new ItemStack(ModItems.PAINT_POT.get());
        p.set(ModComponents.VARIANT.get(), color);
        p.set(ModComponents.CHARGES.get(), 16);
        return p;
    }

    private static void keepExpansionBusy(ServerLevel l) {
        for (BlockPos c : CRANKS) if (l.getBlockEntity(c) instanceof com.realcraft.kinetic.SourceBlockEntity s) s.crank();
        if (l.getBlockEntity(at(10, 0)) != null) l.blockEvent(at(10, 0), ModBlocks.SHARPENING_WHEEL.get(), 1, 0);
    }

    static void buildExpansion(ServerLevel l) {
        var fp = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
        // drying rack in the sun
        put2(l, StationType.DRYING_RACK, 0, new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.KELP), new ItemStack(Items.BEEF), new ItemStack(Items.APPLE));
        // painter: white wool + red paint
        StationBlockEntity painter = put2(l, StationType.PAINTER_TABLE, 2, new ItemStack(Items.WHITE_WOOL, 4), pot("red"));
        painter.selectResult(Items.RED_WOOL);
        WORKING.add(painter);
        // jeweller: emerald ring
        StationBlockEntity jew = put2(l, StationType.JEWELER_TABLE, 4, new ItemStack(Items.GOLD_NUGGET, 4), new ItemStack(Items.EMERALD));
        WORKING.add(jew);
        // vises, clamped
        StationBlockEntity wv = put2(l, StationType.WOOD_VISE, 6, new ItemStack(Items.CHERRY_PLANKS));
        StationBlockEntity sv = put2(l, StationType.SMITH_VISE, 8);
        ItemStack hotIron = new ItemStack(Items.IRON_INGOT);
        Heat.set(hotIron, 1000);
        sv.place(hotIron, 1, -1, false);
        for (int i = 0; i < 4; i++) {
            wv.interact(fp, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hitOf(wv.getBlockPos()));
            sv.interact(fp, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hitOf(sv.getBlockPos()));
        }
        WORKING.add(wv);
        WORKING.add(sv);
        // sharpening wheel
        l.setBlock(at(10, 0), ModBlocks.SHARPENING_WHEEL.get().defaultBlockState(), 3);
        // forge with a crucible of molten bronze on top, a ladle and a jug of water
        StationBlockEntity forge = put2(l, StationType.FORGE, 12);
        fuel(l, forge, new ItemStack(Items.COAL_BLOCK));
        l.setBlock(at(12, 1), ModBlocks.CRUCIBLE.get().defaultBlockState(), 3);
        com.realcraft.liquid.Liquids.fill(l, at(12, 1), new com.realcraft.data.LiquidStack("metal:bronze", 700), false);
        l.setBlock(at(14, 0), ModBlocks.JUG.get().defaultBlockState(), 3);
        com.realcraft.liquid.Liquids.fill(l, at(14, 0), new com.realcraft.data.LiquidStack("water", 800), false);
        l.setBlock(at(15, 0), Blocks.CAULDRON.defaultBlockState(), 3);
        com.realcraft.liquid.Liquids.fill(l, at(15, 0), new com.realcraft.data.LiquidStack("water", 333), false);
        StationBlockEntity tub = put2(l, StationType.QUENCH_TUB, 13);
        com.realcraft.liquid.Liquids.fill(l, tub.getBlockPos(), new com.realcraft.data.LiquidStack("water", 1000), false);
        ItemStack hotSteel = named("steel_sword_blade");
        Heat.set(hotSteel, 900);
        tub.place(hotSteel, 1, -1, false);

        // storage: back wall + racks
        for (int dx = 16; dx <= 26; dx++) for (int dy = 0; dy < 3; dy++) l.setBlock(O.offset(dx, dy, 7), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(), 3);
        java.util.function.BiConsumer<com.realcraft.storage.StorageType, Object[]> store = (t, a) -> {
            BlockPos p = at((Integer) a[0], (Integer) a[1]);
            l.setBlock(p, ModBlocks.STORAGE.get(t).get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH), 3);
            var be = (com.realcraft.storage.StorageBlockEntity) l.getBlockEntity(p);
            for (int i = 2; i < a.length; i++) be.insert(i - 2, (ItemStack) a[i], false);
        };
        store.accept(com.realcraft.storage.StorageType.TOOL_RACK, new Object[]{17, 1, new ItemStack(ModItems.STEEL_HAMMER.get()), new ItemStack(ModItems.STEEL_SAW.get()),
                new ItemStack(ModItems.IRON_CHISEL.get()), new ItemStack(ModItems.ENGRAVER.get())});
        store.accept(com.realcraft.storage.StorageType.SWORD_STAND, new Object[]{18, 0,
                customTool(ModItems.CUSTOM_SWORD.get(), "hardened_steel", 1, "dark_oak", -1, "gold", "gold", "diamond"), new ItemStack(Items.DIAMOND_SWORD)});
        store.accept(com.realcraft.storage.StorageType.TOOL_STAND, new Object[]{19, 0,
                customTool(ModItems.CUSTOM_PICKAXE.get(), "bronze", 0, "cherry", -1, "leather", "", ""),
                customTool(ModItems.CUSTOM_AXE.get(), "steel", 2, "birch", 0x3060C0, "cordage", "brass", ""),
                customTool(ModItems.CUSTOM_SHOVEL.get(), "reinforced_copper", 0, "oak", -1, "string", "", "emerald")});
        store.accept(com.realcraft.storage.StorageType.SHELF, new Object[]{20, 1, named("clay_jug"), new ItemStack(Items.GLASS_BOTTLE), pot("blue"), named("leather_pouch")});
        store.accept(com.realcraft.storage.StorageType.PARTS_CRATE, new Object[]{21, 0, named("steel_pickaxe_head"), named("bronze_axe_head"),
                named("tool_handle"), named("iron_gear"), named("bronze_fittings"), named("leather_strip")});
        store.accept(com.realcraft.storage.StorageType.PRODUCE_BASKET, new Object[]{22, 0, new ItemStack(Items.APPLE, 12), new ItemStack(Items.CARROT, 12), new ItemStack(Items.POTATO, 12)});
        store.accept(com.realcraft.storage.StorageType.WOOD_RACK, new Object[]{23, 0, new ItemStack(Items.OAK_LOG, 16), new ItemStack(Items.BIRCH_LOG, 16), new ItemStack(Items.SPRUCE_LOG, 16)});
        store.accept(com.realcraft.storage.StorageType.INGOT_RACK, new Object[]{24, 0, new ItemStack(Items.IRON_INGOT, 8), new ItemStack(Items.GOLD_INGOT, 8),
                named("bronze_ingot").copyWithCount(8), named("steel_ingot").copyWithCount(8), named("brass_ingot").copyWithCount(8), new ItemStack(Items.COPPER_INGOT, 8)});
        store.accept(com.realcraft.storage.StorageType.CLOTHES_HOOK, new Object[]{25, 1, new ItemStack(Items.LEATHER_CHESTPLATE), named("craftsmans_belt")});

        // machines: crank -> shaft -> gear -> mechanical saw -> conveyor; crank -> auto hammer over a stump
        CRANKS.clear();
        l.setBlock(at(28, 0), ModBlocks.HAND_CRANK.get().defaultBlockState().setValue(com.realcraft.kinetic.KineticBlocks.FACING, Direction.WEST), 3);
        CRANKS.add(at(28, 0));
        l.setBlock(at(29, 0), ModBlocks.SHAFT.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.X), 3);
        l.setBlock(at(30, 0), ModBlocks.WOODEN_GEAR.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.X), 3);
        l.setBlock(at(31, 0), ModBlocks.MACHINES.get(com.realcraft.kinetic.MachineType.MECHANICAL_SAW).get().defaultBlockState()
                .setValue(com.realcraft.kinetic.KineticBlocks.FACING, Direction.NORTH), 3);
        ((com.realcraft.kinetic.MachineBlockEntity) l.getBlockEntity(at(31, 0))).insert(new ItemStack(Items.SPRUCE_LOG, 64), false);
        l.setBlock(O.offset(31, 0, 5), ModBlocks.CONVEYOR.get().defaultBlockState().setValue(com.realcraft.kinetic.KineticBlocks.FACING, Direction.EAST), 3);
        l.setBlock(O.offset(32, 0, 5), ModBlocks.CONVEYOR.get().defaultBlockState().setValue(com.realcraft.kinetic.KineticBlocks.FACING, Direction.EAST), 3);
        StationBlockEntity stump = put2(l, StationType.CHOPPING_STUMP, 34, new ItemStack(Items.OAK_LOG));
        l.setBlock(at(34, 1), ModBlocks.MACHINES.get(com.realcraft.kinetic.MachineType.AUTO_HAMMER).get().defaultBlockState()
                .setValue(com.realcraft.kinetic.KineticBlocks.FACING, Direction.NORTH), 3);
        l.setBlock(at(33, 1), ModBlocks.HAND_CRANK.get().defaultBlockState().setValue(com.realcraft.kinetic.KineticBlocks.FACING, Direction.WEST), 3);
        CRANKS.add(at(33, 1));
        l.setBlock(at(36, 2), ModBlocks.WINDMILL.get().defaultBlockState().setValue(com.realcraft.kinetic.KineticBlocks.FACING, Direction.NORTH), 3);
        l.setBlock(at(36, 1), Blocks.OAK_FENCE.defaultBlockState(), 3);
        l.setBlock(at(36, 0), Blocks.OAK_FENCE.defaultBlockState(), 3);

        // painted planks & door, a fence under construction
        String[] cols = {"red", "yellow", "lime", "light_blue", "purple"};
        for (int i = 0; i < cols.length; i++) for (int dy = 0; dy < 3; dy++)
            l.setBlock(O.offset(38 + i, dy, 7), ModBlocks.PAINTED_PLANKS.get().defaultBlockState()
                    .setValue(com.realcraft.paint.PaintBlocks.COLOR, net.minecraft.world.item.DyeColor.byName(cols[i], net.minecraft.world.item.DyeColor.WHITE))
                    .setValue(com.realcraft.paint.PaintBlocks.COVERAGE, Math.min(3, 1 + dy)), 3);
        var door = ModBlocks.PAINTED_DOOR.get().defaultBlockState().setValue(com.realcraft.paint.PaintBlocks.COLOR, net.minecraft.world.item.DyeColor.CYAN)
                .setValue(com.realcraft.paint.PaintBlocks.COVERAGE, 3).setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.NORTH);
        l.setBlock(at(40, 0), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 3);
        l.setBlock(at(40, 1), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
        l.setBlock(O.offset(40, 0, 7), Blocks.AIR.defaultBlockState(), 3);
        l.setBlock(O.offset(40, 1, 7), Blocks.AIR.defaultBlockState(), 3);
        l.setBlock(at(38, 0), ModBlocks.CONSTRUCTION.get().defaultBlockState(), 3);
        if (l.getBlockEntity(at(38, 0)) instanceof com.realcraft.construction.ConstructionBlockEntity cb) {
            cb.setup(com.realcraft.construction.ConstructionKind.FENCE, List.of(new com.realcraft.construction.ConstructionBlockEntity.Part(BlockPos.ZERO,
                    Blocks.SPRUCE_FENCE.defaultBlockState())), new ItemStack(Items.SPRUCE_FENCE));
            cb.work();
        }
        l.setBlock(at(42, 0), ModBlocks.CERAMIC_VASE.get().defaultBlockState().setValue(com.realcraft.paint.PaintBlocks.COLOR, net.minecraft.world.item.DyeColor.BLUE)
                .setValue(com.realcraft.paint.PaintBlocks.COVERAGE, 3).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACHED, true), 3);

        // blueprint laid out on an empty carpenter table: ghost outlines show what goes where
        StationBlockEntity bpTable = put(l, StationType.CARPENTER_TABLE, 3, new ItemStack(Items.OAK_PLANKS, 2), new ItemStack(Items.STICK, 2));
        WorkPlan plan = bpTable.currentPlan();
        if (plan != null) {
            ItemStack bp = new ItemStack(ModItems.BLUEPRINT.get());
            bp.set(ModComponents.BLUEPRINT.get(), new com.realcraft.data.Blueprint(plan.key(), StationType.CARPENTER_TABLE.id(), plan.result().getHoverName().getString(), "Мастер"));
            while (!bpTable.nonEmptyStacks().isEmpty()) bpTable.take(-1);
            bpTable.interact(fp, InteractionHand.MAIN_HAND, bp, hitOf(bpTable.getBlockPos()));
        }

        // the player: craftsman's belt with tools, pouch and jewellery
        for (var sp : l.players()) {
            var acc = com.realcraft.accessory.Accessories.get(sp);
            acc.set(com.realcraft.accessory.Accessories.BELT, named("craftsmans_belt"));
            ItemStack[] tools = {new ItemStack(ModItems.STEEL_HAMMER.get()), new ItemStack(ModItems.IRON_SAW.get()), new ItemStack(ModItems.IRON_CHISEL.get()),
                    new ItemStack(ModItems.STEEL_KNIFE.get()), new ItemStack(ModItems.SMITHING_TONGS.get()), new ItemStack(ModItems.PAINT_BRUSH.get())};
            for (int i = 0; i < tools.length; i++) acc.set(com.realcraft.accessory.Accessories.TOOL0 + i, tools[i]);
            acc.set(com.realcraft.accessory.Accessories.POUCH, named("leather_pouch"));
            acc.set(com.realcraft.accessory.Accessories.RING1, jewel(com.realcraft.jewelry.JewelryItem.Kind.RING, "emerald"));
            acc.set(com.realcraft.accessory.Accessories.BRACELET, jewel(com.realcraft.jewelry.JewelryItem.Kind.BRACELET, "amethyst"));
            acc.set(com.realcraft.accessory.Accessories.NECK, jewel(com.realcraft.jewelry.JewelryItem.Kind.AMULET, "diamond"));
            acc.set(com.realcraft.accessory.Accessories.BROOCH, jewel(com.realcraft.jewelry.JewelryItem.Kind.BROOCH, "lapis"));
            acc.set(com.realcraft.accessory.Accessories.CROWN, jewel(com.realcraft.jewelry.JewelryItem.Kind.CROWN, "emerald"));
            com.realcraft.accessory.Accessories.changed(sp);
            ItemStack sword = customTool(ModItems.CUSTOM_SWORD.get(), "hardened_steel", 1, "dark_oak", -1, "gold", "gold", "diamond");
            boolean[] px = new boolean[256];
            String[] crown = {"................", "................", "................", "..#....##....#..", "..##..####..##..", "..############..",
                    "..############..", "..#..##..##..#..", "..############..", "................"};
            for (int y = 0; y < crown.length; y++) for (int x = 0; x < 16; x++) px[y * 16 + x] = crown[y].charAt(x) == '#';
            sword.set(ModComponents.ENGRAVING.get(), com.realcraft.data.Engraving.of("Корона", px));
            sp.getInventory().setItem(1, customTool(ModItems.CUSTOM_PICKAXE.get(), "steel", 1, "crimson", -1, "leather", "brass", "amethyst"));
            sp.getInventory().setItem(2, sword);
            sp.getInventory().setItem(3, named("ladle"));
        }
    }

    // ------------------------------------------------------------------------------------------ temperature & packaging row (z + 12)

    private static BlockPos at3(int dx, int dy) { return O.offset(dx, dy, 12); }
    private static final List<Integer> HEAT_SHOW = new ArrayList<>();
    private static final int[] SHOW_TEMPS = {20, 160, 420, 720, 1150};

    private static com.realcraft.packaging.PackageBlockEntity pack(ServerLevel l, com.realcraft.packaging.PackageType t, BlockPos p, int closeSteps, ItemStack... in) {
        l.setBlock(p, ModBlocks.PACKAGES.get(t).get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH), 3);
        var be = (com.realcraft.packaging.PackageBlockEntity) l.getBlockEntity(p);
        for (ItemStack s : in) be.insert(s, false);
        for (int i = 0; i < closeSteps; i++) be.stepClose();
        return be;
    }

    static ItemStack packedItem(com.realcraft.packaging.PackageType t, String label, ItemStack... in) {
        ItemStack st = new ItemStack(ModItems.PACKAGES.get(t).get());
        st.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(in)));
        st.set(ModComponents.PACKAGE.get(), new com.realcraft.packaging.PackageInfo(true, label, "Мастер", "", "", false, -1));
        st.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        return st;
    }

    static void buildPackaging(ServerLevel l) {
        var T = com.realcraft.packaging.PackageType.class;
        pack(l, com.realcraft.packaging.PackageType.PAPER_BAG, at3(0, 0), 3, new ItemStack(Items.SUGAR, 32));
        pack(l, com.realcraft.packaging.PackageType.CLOTH_SACK, at3(2, 0), 0, new ItemStack(Items.WHEAT, 64), new ItemStack(Items.WHEAT, 64), new ItemStack(Items.WHEAT, 40));
        pack(l, com.realcraft.packaging.PackageType.CLOTH_SACK, at3(3, 0), 3, new ItemStack(Items.POTATO, 64), new ItemStack(Items.POTATO, 64),
                new ItemStack(Items.POTATO, 64), new ItemStack(Items.POTATO, 64), new ItemStack(Items.POTATO, 64), new ItemStack(Items.POTATO, 64));
        var bag = pack(l, com.realcraft.packaging.PackageType.LEATHER_BAG, at3(5, 0), 2, new ItemStack(Items.DIAMOND, 5), new ItemStack(ModItems.STEEL_HAMMER.get()));
        bag.setSeal("Мастер");
        pack(l, com.realcraft.packaging.PackageType.CARDBOARD_BOX, at3(7, 0), 0, new ItemStack(Items.TORCH, 64), new ItemStack(Items.BREAD, 12),
                new ItemStack(Items.REDSTONE, 30), new ItemStack(Items.BOOK, 3), new ItemStack(Items.APPLE, 9));
        var box = pack(l, com.realcraft.packaging.PackageType.CARDBOARD_BOX, at3(9, 0), 3, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.TORCH, 64));
        box.setLabel("Инструменты", "Мастер", "Стив");
        box.setSeal("Мастер");
        pack(l, com.realcraft.packaging.PackageType.WOODEN_CRATE, at3(11, 0), 0, new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 40),
                new ItemStack(Items.COAL, 64), new ItemStack(Items.COPPER_INGOT, 64), new ItemStack(Items.EMERALD, 12));
        var crate = pack(l, com.realcraft.packaging.PackageType.WOODEN_CRATE, at3(13, 0), 4, new ItemStack(Items.COBBLESTONE, 64));
        crate.setLabel("Камень", "Мастер", "Алекс");
        var top = pack(l, com.realcraft.packaging.PackageType.WOODEN_CRATE, at3(13, 1), 2, new ItemStack(Items.OAK_LOG, 64));
        top.toString();
        pack(l, com.realcraft.packaging.PackageType.PACKING_BARREL, at3(15, 0), 3, new ItemStack(Items.COD, 64), new ItemStack(Items.SALMON, 32)).setLabel("Рыба", "", "");
        pack(l, com.realcraft.packaging.PackageType.WICKER_BASKET, at3(17, 0), 0, new ItemStack(Items.APPLE, 16), new ItemStack(Items.CARROT, 16),
                new ItemStack(Items.EGG, 12), new ItemStack(Items.SWEET_BERRIES, 20));
        pack(l, com.realcraft.packaging.PackageType.CARDBOARD_BOX, at3(19, 0), 3, new ItemStack(Items.CAKE)).setGift(net.minecraft.world.item.DyeColor.RED.getId());
        pack(l, com.realcraft.packaging.PackageType.PAPER_BAG, at3(20, 0), 3, new ItemStack(Items.COOKIE, 16)).setGift(net.minecraft.world.item.DyeColor.LIGHT_BLUE.getId());
        pack(l, com.realcraft.packaging.PackageType.PLANK_BUNDLE, at3(22, 0), 2, new ItemStack(Items.OAK_PLANKS, 64), new ItemStack(Items.OAK_PLANKS, 64),
                new ItemStack(Items.OAK_PLANKS, 64), new ItemStack(Items.OAK_PLANKS, 64));
        pack(l, com.realcraft.packaging.PackageType.LOG_BUNDLE, at3(24, 0), 2, new ItemStack(Items.BIRCH_LOG, 64), new ItemStack(Items.BIRCH_LOG, 64),
                new ItemStack(Items.BIRCH_LOG, 64), new ItemStack(Items.BIRCH_LOG, 64));
        pack(l, com.realcraft.packaging.PackageType.INGOT_BUNDLE, at3(26, 0), 2, new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.IRON_INGOT, 64),
                new ItemStack(Items.IRON_INGOT, 64));
        pack(l, com.realcraft.packaging.PackageType.CLOTH_ROLL, at3(28, 0), 2, new ItemStack(Items.RED_WOOL, 64), new ItemStack(Items.RED_WOOL, 64));

        // metal at every temperature stage, lying on the floor
        HEAT_SHOW.clear();
        for (int i = 0; i < SHOW_TEMPS.length; i++) {
            ItemStack ingot = new ItemStack(i % 2 == 0 ? Items.IRON_INGOT : ModItems.byName("steel_ingot"));
            Heat.set(ingot, SHOW_TEMPS[i]);
            var e = new net.minecraft.world.entity.item.ItemEntity(l, O.getX() + 31.0 + i * 0.9, O.getY() + 0.05, O.getZ() + 12.5, ingot, 0, 0, 0);
            e.setNeverPickUp();
            e.setUnlimitedLifetime();
            e.setNoGravity(true);
            l.addFreshEntity(e);
            HEAT_SHOW.add(e.getId());
        }

        // a minecart on rails and a boat on a pond, each with a package on board
        for (int dz = 9; dz <= 15; dz++) l.setBlock(O.offset(37, 0, dz), Blocks.RAIL.defaultBlockState(), 3);
        var cart = new net.minecraft.world.entity.vehicle.Minecart(l, O.getX() + 37.5, O.getY(), O.getZ() + 12.5);
        l.addFreshEntity(cart);
        com.realcraft.packaging.PackageEvents.setCargo(cart, packedItem(com.realcraft.packaging.PackageType.WOODEN_CRATE, "Руда", new ItemStack(Items.RAW_IRON, 64)));
        for (int dx = 39; dx <= 42; dx++) for (int dz = 10; dz <= 14; dz++) l.setBlock(O.offset(dx, -1, dz), Blocks.WATER.defaultBlockState(), 3);
        var boat = new net.minecraft.world.entity.vehicle.Boat(l, O.getX() + 40.5, O.getY() - 0.45, O.getZ() + 12.5);
        boat.setYRot(90);
        l.addFreshEntity(boat);
        com.realcraft.packaging.PackageEvents.setCargo(boat, packedItem(com.realcraft.packaging.PackageType.PACKING_BARREL, "", new ItemStack(Items.COD, 64)));

        for (var sp : l.players()) {
            sp.getInventory().setItem(4, packedItem(com.realcraft.packaging.PackageType.WOODEN_CRATE, "Слитки", new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 64)));
            sp.getInventory().setItem(5, new ItemStack(ModItems.THERMOMETER.get()));
            sp.getInventory().setItem(6, new ItemStack(ModItems.SHIPPING_LABEL.get(), 8));
        }
        if (T == null) throw new IllegalStateException();
    }

    /** Keeps the demo ingots at their temperature (they would cool down otherwise) and the forge hot. */
    private static void keepHeatShow(ServerLevel l) {
        for (int i = 0; i < HEAT_SHOW.size(); i++) {
            if (!(l.getEntity(HEAT_SHOW.get(i)) instanceof net.minecraft.world.entity.item.ItemEntity e)) continue;
            ItemStack s = e.getItem().copy();
            Heat.set(s, SHOW_TEMPS[i]);
            e.setItem(s);
        }
    }
}
