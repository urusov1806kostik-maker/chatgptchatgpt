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

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.liquid.CrucibleBlockEntity>> CRUCIBLE = REGISTER.register("crucible",
            () -> BlockEntityType.Builder.of(com.realcraft.liquid.CrucibleBlockEntity::new, ModBlocks.CRUCIBLE.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.liquid.JugBlockEntity>> JUG = REGISTER.register("jug",
            () -> BlockEntityType.Builder.of(com.realcraft.liquid.JugBlockEntity::new, ModBlocks.JUG.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.sharpen.SharpeningWheel.BE>> SHARPENING_WHEEL = REGISTER.register("sharpening_wheel",
            () -> BlockEntityType.Builder.of(com.realcraft.sharpen.SharpeningWheel.BE::new, ModBlocks.SHARPENING_WHEEL.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.construction.ConstructionBlockEntity>> CONSTRUCTION = REGISTER.register("construction",
            () -> BlockEntityType.Builder.of(com.realcraft.construction.ConstructionBlockEntity::new, ModBlocks.CONSTRUCTION.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.packaging.PackageBlockEntity>> PACKAGE = REGISTER.register("package",
            () -> BlockEntityType.Builder.of(com.realcraft.packaging.PackageBlockEntity::new, ModBlocks.PACKAGES.values().stream().map(d -> (Block) d.get()).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.storage.StorageBlockEntity>> STORAGE = REGISTER.register("storage",
            () -> BlockEntityType.Builder.of(com.realcraft.storage.StorageBlockEntity::new, ModBlocks.STORAGE.values().stream().map(d -> (Block) d.get()).toArray(Block[]::new)).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.kinetic.MachineBlockEntity>> MACHINE = REGISTER.register("machine",
            () -> BlockEntityType.Builder.of(com.realcraft.kinetic.MachineBlockEntity::new, ModBlocks.MACHINES.values().stream().map(d -> (Block) d.get()).toArray(Block[]::new)).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.kinetic.ConveyorBlockEntity>> CONVEYOR = REGISTER.register("conveyor",
            () -> BlockEntityType.Builder.of(com.realcraft.kinetic.ConveyorBlockEntity::new, ModBlocks.CONVEYOR.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.kinetic.KineticBlockEntity>> KINETIC = REGISTER.register("kinetic",
            () -> BlockEntityType.Builder.of((p, s) -> new com.realcraft.kinetic.KineticBlockEntity(ModBlockEntities.KINETIC.get(), p, s),
                    ModBlocks.SHAFT.get(), ModBlocks.WOODEN_GEAR.get(), ModBlocks.IRON_GEAR.get(), ModBlocks.BRASS_GEAR.get(), ModBlocks.PULLEY.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.kinetic.SourceBlockEntity>> CRANK = REGISTER.register("crank",
            () -> BlockEntityType.Builder.of((p, s) -> new com.realcraft.kinetic.SourceBlockEntity(ModBlockEntities.CRANK.get(), p, s, com.realcraft.kinetic.SourceBlockEntity.Kind.CRANK),
                    ModBlocks.HAND_CRANK.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.kinetic.SourceBlockEntity>> WATER_WHEEL = REGISTER.register("water_wheel",
            () -> BlockEntityType.Builder.of((p, s) -> new com.realcraft.kinetic.SourceBlockEntity(ModBlockEntities.WATER_WHEEL.get(), p, s, com.realcraft.kinetic.SourceBlockEntity.Kind.WATER),
                    ModBlocks.WATER_WHEEL.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.realcraft.kinetic.SourceBlockEntity>> WINDMILL = REGISTER.register("windmill",
            () -> BlockEntityType.Builder.of((p, s) -> new com.realcraft.kinetic.SourceBlockEntity(ModBlockEntities.WINDMILL.get(), p, s, com.realcraft.kinetic.SourceBlockEntity.Kind.WIND),
                    ModBlocks.WINDMILL.get()).build(null));

    private ModBlockEntities() {}
}
