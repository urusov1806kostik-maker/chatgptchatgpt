package com.realcraft.registry;

import com.realcraft.RealCraft;
import com.realcraft.automation.TripHammerBlock;
import com.realcraft.station.StationBlock;
import com.realcraft.station.StationType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RealCraft.MODID);
    public static final Map<StationType, DeferredBlock<StationBlock>> STATIONS = new EnumMap<>(StationType.class);

    static {
        for (StationType t : StationType.values()) {
            STATIONS.put(t, BLOCKS.registerBlock(t.id(), p -> new StationBlock(t, p), props(t)));
        }
    }

    public static final DeferredBlock<TripHammerBlock> TRIP_HAMMER = BLOCKS.registerBlock("trip_hammer", TripHammerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<Block> CERAMIC_VASE = BLOCKS.registerBlock("ceramic_vase", com.realcraft.station.VaseBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.6f).sound(SoundType.DECORATED_POT).noOcclusion());

    public static final DeferredBlock<com.realcraft.casting.SmelterBlock> SMELTER = BLOCKS.registerBlock("smelter", com.realcraft.casting.SmelterBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.5f).sound(SoundType.STONE).requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0));
    public static final DeferredBlock<com.realcraft.casting.FaucetBlock> FAUCET = BLOCKS.registerBlock("faucet", com.realcraft.casting.FaucetBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2f).sound(SoundType.STONE).noOcclusion());

    // ---- Advanced Crafting Expansion
    public static final DeferredBlock<com.realcraft.liquid.LiquidBlocks.Crucible> CRUCIBLE = BLOCKS.registerBlock("crucible", com.realcraft.liquid.LiquidBlocks.Crucible::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5f).sound(SoundType.DECORATED_POT).noOcclusion());
    public static final DeferredBlock<com.realcraft.liquid.LiquidBlocks.Jug> JUG = BLOCKS.registerBlock("clay_jug", com.realcraft.liquid.LiquidBlocks.Jug::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.6f).sound(SoundType.DECORATED_POT).noOcclusion().noLootTable());
    public static final DeferredBlock<com.realcraft.sharpen.SharpeningWheel> SHARPENING_WHEEL = BLOCKS.registerBlock("sharpening_wheel", com.realcraft.sharpen.SharpeningWheel::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5f).sound(SoundType.STONE).noOcclusion());
    public static final DeferredBlock<com.realcraft.paint.PaintBlocks.Planks> PAINTED_PLANKS = BLOCKS.registerBlock("painted_planks", com.realcraft.paint.PaintBlocks.Planks::new,
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_PLANKS));
    public static final DeferredBlock<com.realcraft.paint.PaintBlocks.Door> PAINTED_DOOR = BLOCKS.registerBlock("painted_door", com.realcraft.paint.PaintBlocks.Door::new,
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_DOOR));
    public static final DeferredBlock<com.realcraft.construction.ConstructionBlock> CONSTRUCTION = BLOCKS.registerBlock("construction", com.realcraft.construction.ConstructionBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.5f).sound(SoundType.SCAFFOLDING).noOcclusion().noLootTable());
    public static final Map<com.realcraft.storage.StorageType, DeferredBlock<com.realcraft.storage.StorageBlock>> STORAGE = new java.util.EnumMap<>(com.realcraft.storage.StorageType.class);
    static {
        for (com.realcraft.storage.StorageType t : com.realcraft.storage.StorageType.values()) {
            boolean metal = t == com.realcraft.storage.StorageType.INGOT_RACK || t == com.realcraft.storage.StorageType.SWORD_STAND;
            STORAGE.put(t, BLOCKS.registerBlock(t.id(), p -> new com.realcraft.storage.StorageBlock(t, p), BlockBehaviour.Properties.of()
                    .mapColor(metal ? MapColor.METAL : MapColor.WOOD).strength(1.5f).sound(metal ? SoundType.METAL : SoundType.WOOD).noOcclusion()));
        }
    }
    public static final Map<com.realcraft.packaging.PackageType, DeferredBlock<com.realcraft.packaging.PackageBlock>> PACKAGES = new java.util.EnumMap<>(com.realcraft.packaging.PackageType.class);
    static {
        for (com.realcraft.packaging.PackageType t : com.realcraft.packaging.PackageType.values()) {
            SoundType snd = switch (t) {
                case WOODEN_CRATE, PACKING_BARREL, PLANK_BUNDLE, LOG_BUNDLE -> SoundType.WOOD;
                case INGOT_BUNDLE -> SoundType.METAL;
                case CLOTH_SACK, CLOTH_ROLL, LEATHER_BAG, WICKER_BASKET -> SoundType.WOOL;
                default -> SoundType.SCAFFOLDING;
            };
            PACKAGES.put(t, BLOCKS.registerBlock(t.id(), p -> new com.realcraft.packaging.PackageBlock(t, p), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(t.heavy ? 1.2f : 0.5f).sound(snd).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
        }
    }
    private static BlockBehaviour.Properties kin(MapColor c, SoundType s) { return BlockBehaviour.Properties.of().mapColor(c).strength(2f).sound(s).noOcclusion(); }
    public static final DeferredBlock<com.realcraft.kinetic.KineticBlocks.Shaft> SHAFT = BLOCKS.registerBlock("shaft", com.realcraft.kinetic.KineticBlocks.Shaft::new, kin(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<com.realcraft.kinetic.KineticBlocks.Gear> WOODEN_GEAR = BLOCKS.registerBlock("wooden_gear", com.realcraft.kinetic.KineticBlocks.Gear::new, kin(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<com.realcraft.kinetic.KineticBlocks.Gear> IRON_GEAR = BLOCKS.registerBlock("iron_gear", com.realcraft.kinetic.KineticBlocks.Gear::new, kin(MapColor.METAL, SoundType.METAL));
    public static final DeferredBlock<com.realcraft.kinetic.KineticBlocks.Gear> BRASS_GEAR = BLOCKS.registerBlock("brass_gear", com.realcraft.kinetic.KineticBlocks.Gear::new, kin(MapColor.GOLD, SoundType.METAL));
    public static final DeferredBlock<com.realcraft.kinetic.KineticBlocks.Pulley> PULLEY = BLOCKS.registerBlock("pulley", com.realcraft.kinetic.KineticBlocks.Pulley::new, kin(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<com.realcraft.kinetic.KineticBlocks.Crank> HAND_CRANK = BLOCKS.registerBlock("hand_crank", com.realcraft.kinetic.KineticBlocks.Crank::new, kin(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<com.realcraft.kinetic.KineticBlocks.WaterWheel> WATER_WHEEL = BLOCKS.registerBlock("water_wheel", com.realcraft.kinetic.KineticBlocks.WaterWheel::new, kin(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<com.realcraft.kinetic.KineticBlocks.Windmill> WINDMILL = BLOCKS.registerBlock("windmill", com.realcraft.kinetic.KineticBlocks.Windmill::new, kin(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<com.realcraft.kinetic.ConveyorBlock> CONVEYOR = BLOCKS.registerBlock("conveyor", com.realcraft.kinetic.ConveyorBlock::new, kin(MapColor.COLOR_BLACK, SoundType.WOOD));
    public static final Map<com.realcraft.kinetic.MachineType, DeferredBlock<com.realcraft.kinetic.MachineBlock>> MACHINES = new java.util.EnumMap<>(com.realcraft.kinetic.MachineType.class);
    static {
        for (com.realcraft.kinetic.MachineType t : com.realcraft.kinetic.MachineType.values())
            MACHINES.put(t, BLOCKS.registerBlock(t.id(), p -> new com.realcraft.kinetic.MachineBlock(t, p), kin(MapColor.METAL, SoundType.METAL).strength(3f)));
    }

    private static BlockBehaviour.Properties props(StationType t) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().noOcclusion().pushReaction(PushReaction.BLOCK);
        switch (t) {
            case GROUND_SPOT -> p = BlockBehaviour.Properties.of().noOcclusion().noCollission().instabreak()
                    .sound(SoundType.GRAVEL).pushReaction(PushReaction.DESTROY).replaceable().noLootTable();
            case FORGE, KITCHEN_STOVE -> p.mapColor(MapColor.STONE).strength(3.5f).sound(SoundType.STONE)
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0);
            case ALCHEMY_TABLE -> p.mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD)
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 7 : 0);
            case STONEMASON_TABLE, MILLSTONE, MORTAR, CASTING_TABLE -> p.mapColor(MapColor.STONE).strength(2.5f).sound(SoundType.STONE);
            case SMITHING_ANVIL -> p.mapColor(MapColor.METAL).strength(5f).sound(SoundType.ANVIL);
            case POTTERY_WHEEL -> p.mapColor(MapColor.WOOD).strength(2f).sound(SoundType.WOOD);
            case QUENCH_TUB -> p.mapColor(MapColor.WOOD).strength(2f).sound(SoundType.WOOD);
            default -> p.mapColor(MapColor.WOOD).strength(2f).sound(SoundType.WOOD).ignitedByLava();
        }
        return p;
    }

    public static Block station(StationType t) { return STATIONS.get(t).get(); }

    private ModBlocks() {}
}
