package com.realcraft.packaging;

import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.registry.ModAttachments;
import com.realcraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Package interaction routing, heavy loads carried with both hands, and cargo on boats and minecarts. */
@EventBusSubscriber(modid = RealCraft.MODID)
public final class PackageEvents {
    private PackageEvents() {}

    /** Packages are handled here rather than in Block#useItemOn so that sneak + item (tie, nail, wrap) also reaches them. */
    @SubscribeEvent
    public static void rightClick(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel().getBlockState(e.getPos()).getBlock() instanceof PackageBlock)) return;
        InteractionResult r = PackageBlock.interact(e.getLevel(), e.getPos(), e.getEntity(), e.getHand(), e.getHitVec());
        if (r != InteractionResult.PASS) {
            e.setCanceled(true);
            e.setCancellationResult(r);
        }
    }

    // ---------------------------------------------------------------- heavy loads

    private static final net.minecraft.resources.ResourceLocation HEAVY = RealCraft.id("heavy_load");

    @SubscribeEvent
    public static void heavyModifiers(ItemAttributeModifierEvent e) {
        if (!RCConfig.HEAVY_CARRY.get() || !PackageRules.isHeavyLoad(e.getItemStack())) return;
        e.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(HEAVY, -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.HAND);
        e.addModifier(Attributes.JUMP_STRENGTH, new AttributeModifier(HEAVY, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.HAND);
    }

    /** Can't sprint with a full crate in your arms. */
    @SubscribeEvent
    public static void noSprint(PlayerTickEvent.Pre e) {
        Player p = e.getEntity();
        if (RCConfig.HEAVY_CARRY.get() && p.isSprinting() && (PackageRules.isHeavyLoad(p.getMainHandItem()) || PackageRules.isHeavyLoad(p.getOffhandItem())))
            p.setSprinting(false);
    }

    // ---------------------------------------------------------------- labels

    public static void onLabel(PackagePayloads.Label msg, IPayloadContext c) {
        c.enqueueWork(() -> {
            ServerPlayer p = (ServerPlayer) c.player();
            BlockPos pos = msg.pos();
            if (p.distanceToSqr(pos.getCenter()) > 64 || !(p.level().getBlockEntity(pos) instanceof PackageBlockEntity be) || !be.isClosed()) return;
            InteractionHand hand = p.getMainHandItem().is(ModItems.SHIPPING_LABEL.get()) ? InteractionHand.MAIN_HAND
                    : p.getOffhandItem().is(ModItems.SHIPPING_LABEL.get()) ? InteractionHand.OFF_HAND : null;
            if (hand == null) return;
            if (!p.getAbilities().instabuild) p.getItemInHand(hand).shrink(1);
            be.setLabel(msg.label(), p.getGameProfile().getName(), msg.recipient());
            p.level().playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1f, 1.2f);
            p.level().blockEvent(pos, be.getBlockState().getBlock(), 1, 4);
        });
    }

    // ---------------------------------------------------------------- cargo on boats & minecarts

    public static boolean canCarry(Entity e) { return e instanceof Boat || e instanceof AbstractMinecart; }

    public static ItemStack cargo(Entity e) { return e.getData(ModAttachments.CARGO.get()); }

    public static void setCargo(Entity e, ItemStack s) {
        e.setData(ModAttachments.CARGO.get(), s);
        if (!e.level().isClientSide) PacketDistributor.sendToPlayersTrackingEntity(e, new PackagePayloads.Cargo(e.getId(), s));
    }

    /** Sneak + RMB a boat or minecart with a package to load it; with an empty hand to unload. */
    @SubscribeEvent
    public static void loadCargo(PlayerInteractEvent.EntityInteract e) {
        Entity t = e.getTarget();
        Player p = e.getEntity();
        if (!RCConfig.CARGO.get() || !canCarry(t) || !p.isSecondaryUseActive() || e.getHand() != InteractionHand.MAIN_HAND) return;
        ItemStack held = p.getMainHandItem();
        ItemStack have = cargo(t);
        if (held.getItem() instanceof PackageItem && have.isEmpty()) {
            if (!e.getLevel().isClientSide) {
                setCargo(t, held.copyWithCount(1));
                if (!p.getAbilities().instabuild) held.shrink(1);
                e.getLevel().playSound(null, t.blockPosition(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.NEUTRAL, 0.9f, 0.7f);
                p.displayClientMessage(Component.translatable("message.realcraft.cargo_loaded"), true);
            }
        } else if (held.isEmpty() && !have.isEmpty()) {
            if (!e.getLevel().isClientSide) {
                ItemStack out = have.copy();
                setCargo(t, ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.MAIN_HAND, out);
                e.getLevel().playSound(null, t.blockPosition(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.NEUTRAL, 0.9f, 1.0f);
            }
        } else return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
    }

    /** The cargo falls off when the vehicle is destroyed. */
    @SubscribeEvent
    public static void vehicleGone(EntityLeaveLevelEvent e) {
        Entity t = e.getEntity();
        if (e.getLevel().isClientSide || !canCarry(t) || t.getRemovalReason() == null || !t.getRemovalReason().shouldDestroy()) return;
        if (!t.hasData(ModAttachments.CARGO.get())) return;
        ItemStack s = cargo(t);
        if (s.isEmpty()) return;
        t.setData(ModAttachments.CARGO.get(), ItemStack.EMPTY);
        t.spawnAtLocation(s, 0.5f);
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking e) {
        Entity t = e.getTarget();
        if (canCarry(t) && t.hasData(ModAttachments.CARGO.get()) && !cargo(t).isEmpty() && e.getEntity() instanceof ServerPlayer sp)
            PacketDistributor.sendToPlayer(sp, new PackagePayloads.Cargo(t.getId(), cargo(t)));
    }
}
