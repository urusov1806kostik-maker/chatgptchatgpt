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
