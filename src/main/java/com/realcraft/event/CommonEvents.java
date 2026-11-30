package com.realcraft.event;

import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.item.TongsItem;
import com.realcraft.registry.ModBlocks;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModTags;
import com.realcraft.station.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = RealCraft.MODID)
public final class CommonEvents {
    private static final Map<UUID, Long> LAST_CYCLE = new HashMap<>();

    private CommonEvents() {}

    // ---------------------------------------------------------------- LMB: strike / cycle
    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock e) {
        if (e.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Level level = e.getLevel();
        if (!(level.getBlockEntity(e.getPos()) instanceof StationBlockEntity be)) return;
        Player p = e.getEntity();
        if (p.isShiftKeyDown() || be.isEmpty()) return;     // sneak + LMB (or an empty station) breaks normally
        e.setCanceled(true);
        if (level.isClientSide) return;
        ItemStack held = p.getMainHandItem();
        if (held.getItem() instanceof TongsItem) return;
        WorkPlan plan = be.currentPlan();
        if (held.isEmpty() && (plan == null || plan.tool() != null || be.getPlans().size() > 1)) {
            long now = level.getGameTime();
            Long last = LAST_CYCLE.get(p.getUUID());
            if (last != null && now - last < 8 && now >= last) return;
            LAST_CYCLE.put(p.getUUID(), now);
            be.cycle(p);
            return;
        }
        be.applyWork(p, held, 1f, false);
    }

    // ---------------------------------------------------------------- RMB special cases
    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        Level level = e.getLevel();
        BlockPos pos = e.getPos();
        BlockState state = level.getBlockState(pos);
        ItemStack held = e.getItemStack();
        Direction face = e.getFace();

        // Sneak + RMB on a station: take result / material
        if (state.getBlock() instanceof StationBlock && p.isSecondaryUseActive()
                && level.getBlockEntity(pos) instanceof StationBlockEntity be) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            if (e.getHand() != InteractionHand.MAIN_HAND) return;
            if (held.getItem() instanceof TongsItem) {
                be.interact(p, e.getHand(), held, e.getHitVec());
                return;
            }
            if (level.isClientSide) return;
            int cell = be.cellFromHit(e.getHitVec());
            ItemStack peek = be.peekTake(cell);
            if (peek.isEmpty()) return;
            if (Heat.isHot(peek) && !holdsTongs(p)) {
                p.displayClientMessage(Component.translatable("message.realcraft.too_hot_take"), true);
                p.hurt(level.damageSources().hotFloor(), 1.0f);
                return;
            }
            ItemStack got = be.take(cell);
            level.playSound(null, pos, com.realcraft.registry.ModSounds.get("take"), SoundSource.BLOCKS, 0.6f, 1.1f);
            if (!p.addItem(got)) p.drop(got, false);
            be.removeIfEmptyGroundSpot();
            return;
        }

        // vanilla crafting table no longer crafts
        if (RCConfig.DISABLE_VANILLA_CRAFTING.get() && state.is(Blocks.CRAFTING_TABLE) && !p.isSecondaryUseActive()) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            if (!level.isClientSide) p.displayClientMessage(Component.translatable("message.realcraft.crafting_disabled"), true);
            return;
        }

        if (!p.isSecondaryUseActive() || face != Direction.UP) return;

        // Sneak + RMB a log with an axe: carve a chopping stump
        if (held.is(ItemTags.AXES) && state.is(BlockTags.LOGS) && level.getBlockState(pos.above()).isAir()) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            if (level.isClientSide) return;
            level.setBlock(pos, ModBlocks.station(StationType.CHOPPING_STUMP).defaultBlockState()
                    .setValue(StationBlock.FACING, p.getDirection().getOpposite()), 3);
            level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1f, 0.8f);
            if (level instanceof ServerLevel sl) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 20, 0.3, 0.1, 0.3, 0.1);
            held.hurtAndBreak(2, p, e.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            p.displayClientMessage(Component.translatable("message.realcraft.stump_made"), true);
            return;
        }

        // Sneak + RMB on the ground with flint / sticks / fibre: start a ground work spot
        if (held.is(ModTags.GROUND_WORKABLE) && !(state.getBlock() instanceof StationBlock)
                && state.isFaceSturdy(level, pos, Direction.UP) && level.getBlockState(pos.above()).canBeReplaced()
                && level.getFluidState(pos.above()).isEmpty()) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            if (level.isClientSide) return;
            BlockPos at = pos.above();
            level.setBlock(at, ModBlocks.station(StationType.GROUND_SPOT).defaultBlockState()
                    .setValue(StationBlock.FACING, p.getDirection().getOpposite()), 3);
            if (level.getBlockEntity(at) instanceof StationBlockEntity spot) {
                int placed = spot.place(held, 1, -1, false);
                if (!p.getAbilities().instabuild) held.shrink(placed);
            }
            level.playSound(null, at, SoundEvents.GRAVEL_PLACE, SoundSource.BLOCKS, 0.6f, 1.2f);
        }
    }

    public static boolean holdsTongs(Player p) {
        return p.getMainHandItem().is(ModTags.TONGS) || p.getOffhandItem().is(ModTags.TONGS)
                || p.getMainHandItem().getItem() instanceof TongsItem || p.getOffhandItem().getItem() instanceof TongsItem;
    }

    // ---------------------------------------------------------------- hot items cool down & burn
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (p.level().isClientSide || p.tickCount % 10 != 0) return;
        boolean tongs = holdsTongs(p);
        boolean burn = false;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            if (s.getItem() instanceof TongsItem) {
                ItemStack h = TongsItem.getHeld(s);
                if (!h.isEmpty() && h.has(ModComponents.HEAT.get())) {
                    Heat.approach(h, Heat.AMBIENT, 8);
                    TongsItem.setHeld(s, h);
                }
                continue;
            }
            if (!s.has(ModComponents.HEAT.get())) continue;
            if (Heat.isHot(s)) burn = true;
            Heat.approach(s, Heat.AMBIENT, 15);
        }
        if (burn && !tongs && RCConfig.HOT_ITEMS_BURN.get() && !p.isCreative() && !p.isInWater()) {
            p.hurt(p.level().damageSources().hotFloor(), 1.0f);
            p.displayClientMessage(Component.translatable("message.realcraft.burning"), true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        Player p = e.getEntity();
        var root = p.getPersistentData();
        var data = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!data.getBoolean("realcraft_book")) {
            data.putBoolean("realcraft_book", true);
            root.put(Player.PERSISTED_NBT_TAG, data);
            ItemStack book = new ItemStack(com.realcraft.registry.ModItems.CRAFTSMANS_BOOK.get());
            if (!p.addItem(book)) p.drop(book, false);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        StationBlockEntity.forgetPlayer(e.getEntity().getUUID());
        LAST_CYCLE.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        AuditCommand.register(e.getDispatcher());
    }
}
