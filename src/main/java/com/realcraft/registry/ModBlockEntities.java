package com.realcraft.registry;

import com.realcraft.RealCraft;
import com.realcraft.automation.TripHammerBlockEntity;
import com.realcraft.station.StationBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RealCraft.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StationBlockEntity>> STATION = REGISTER.register("station",
            () -> BlockEntityType.Builder.of(StationBlockEntity::new,
                    ModBlocks.STATIONS.values().stream().map(d -> (Block) d.get()).toArray(Block[]::new)).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TripHammerBlockEntity>> TRIP_HAMMER = REGISTER.register("trip_hammer",
            () -> BlockEntityType.Builder.of(TripHammerBlockEntity::new, ModBlocks.TRIP_HAMMER.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.casting.SmelterBlockEntity>> SMELTER = REGISTER.register("smelter",
            () -> BlockEntityType.Builder.of(com.realcraft.casting.SmelterBlockEntity::new, ModBlocks.SMELTER.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.casting.FaucetBlockEntity>> FAUCET = REGISTER.register("faucet",
            () -> BlockEntityType.Builder.of(com.realcraft.casting.FaucetBlockEntity::new, ModBlocks.FAUCET.get()).build(null));

    private ModBlockEntities() {}
}
