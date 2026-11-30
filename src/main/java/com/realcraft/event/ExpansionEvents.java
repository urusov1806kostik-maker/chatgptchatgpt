package com.realcraft.event;

import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.accessory.Accessories;
import com.realcraft.construction.ConstructionBlockEntity;
import com.realcraft.construction.ConstructionKind;
import com.realcraft.data.Sharpness;
import com.realcraft.jewelry.JewelryEffects;
import com.realcraft.network.SyncAccessoriesPayload;
import com.realcraft.quality.Quality;
import com.realcraft.registry.ModBlocks;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = RealCraft.MODID)
public final class ExpansionEvents {
    private ExpansionEvents() {}

    // ---------------------------------------------------------------- quality & sharpening effects

    @SubscribeEvent
    public static void breakSpeed(PlayerEvent.BreakSpeed e) {
        ItemStack s = e.getEntity().getMainHandItem();
        float f = Quality.of(s).speed;
        Sharpness sh = s.get(ModComponents.SHARPNESS.get());
        if (sh != null && sh.charges() > 0 && RCConfig.SHARPENING.get()) f *= 1.15f;
        if (f != 1f) e.setNewSpeed(e.getNewSpeed() * f);
    }

    @SubscribeEvent
    public static void attributes(ItemAttributeModifierEvent e) {
        ItemStack s = e.getItemStack();
        Quality q = Quality.of(s);
        boolean weapon = e.getDefaultModifiers().modifiers().stream().anyMatch(m -> m.attribute().is(Attributes.ATTACK_DAMAGE));
        if (q != Quality.NORMAL && weapon && q.damage != 0)
            e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(RealCraft.id("quality_damage"), q.damage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (q != Quality.NORMAL && s.getItem() instanceof ArmorItem a && q.damage != 0)
            e.addModifier(Attributes.ARMOR, new AttributeModifier(RealCraft.id("quality_armor_" + a.getType().getName()), q.damage, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.bySlot(a.getEquipmentSlot()));
        Sharpness sh = s.get(ModComponents.SHARPNESS.get());
        if (sh != null && sh.charges() > 0 && weapon && RCConfig.SHARPENING.get())
            e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(RealCraft.id("sharp_edge"), 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
    }

    static void useCharge(ItemStack s) {
        Sharpness sh = s.get(ModComponents.SHARPNESS.get());
        if (sh == null || sh.charges() <= 0) return;
        s.set(ModComponents.SHARPNESS.get(), new Sharpness(sh.charges() - 1, sh.repaired()));
    }

    @SubscribeEvent
    public static void blockBroken(BlockEvent.BreakEvent e) { useCharge(e.getPlayer().getMainHandItem()); }

    @SubscribeEvent
    public static void hit(LivingDamageEvent.Post e) {
        if (e.getSource().getEntity() instanceof Player p) useCharge(p.getMainHandItem());
    }

    // ---------------------------------------------------------------- physical repair replaces combining

    @SubscribeEvent
    public static void anvil(AnvilUpdateEvent e) {
        if (!RCConfig.PHYSICAL_REPAIR.get()) return;
        ItemStack l = e.getLeft(), r = e.getRight();
        if (l.isDamageableItem() && (l.is(r.getItem()) || l.getItem().isValidRepairItem(l, r))) e.setCanceled(true);
    }

    // ---------------------------------------------------------------- physical building

    @SubscribeEvent
    public static void placed(BlockEvent.EntityPlaceEvent e) {
        if (!RCConfig.PHYSICAL_BUILDING.get() || !(e.getEntity() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel level)) return;
        if (p.isCreative() || (RCConfig.SNEAK_INSTANT_BUILD.get() && p.isShiftKeyDown())) return;
        BlockPos pos = e.getPos();
        BlockState st = level.getBlockState(pos);
        ConstructionKind kind = ConstructionKind.of(st);
        if (kind == null) return;
        List<ConstructionBlockEntity.Part> parts = new ArrayList<>();
        BlockPos base = pos;
        if (st.getBlock() instanceof DoorBlock) {
            base = st.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
            parts.add(new ConstructionBlockEntity.Part(BlockPos.ZERO, level.getBlockState(base)));
            parts.add(new ConstructionBlockEntity.Part(BlockPos.ZERO.above(), level.getBlockState(base.above())));
        } else if (st.getBlock() instanceof BedBlock) {
            Direction f = st.getValue(BedBlock.FACING);
            base = st.getValue(BedBlock.PART) == BedPart.FOOT ? pos : pos.relative(f.getOpposite());
            parts.add(new ConstructionBlockEntity.Part(BlockPos.ZERO, level.getBlockState(base)));
            parts.add(new ConstructionBlockEntity.Part(BlockPos.ZERO.relative(f), level.getBlockState(base.relative(f))));
        } else {
            parts.add(new ConstructionBlockEntity.Part(BlockPos.ZERO, st));
        }
        ItemStack refund = new ItemStack(st.getBlock().asItem());
        for (var part : parts) if (!part.offset().equals(BlockPos.ZERO))
            level.setBlock(base.offset(part.offset()), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        level.setBlock(base, ModBlocks.CONSTRUCTION.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(base) instanceof ConstructionBlockEntity be) be.setup(kind, parts, refund);
    }

    // ---------------------------------------------------------------- accessories sync & effects

    static void syncTo(ServerPlayer target, ServerPlayer about) {
        PacketDistributor.sendToPlayer(target, new SyncAccessoriesPayload(about.getId(), new ArrayList<>(Accessories.get(about).all())));
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { syncTo(p, p); JewelryEffects.apply(p); }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { Accessories.changed(p); }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Accessories.changed(p);
    }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer other && e.getEntity() instanceof ServerPlayer me) syncTo(me, other);
    }

    // ---------------------------------------------------------------- alchemy with dried herbs

    @SubscribeEvent
    public static void brewing(RegisterBrewingRecipesEvent e) {
        e.getBuilder().addMix(Potions.AWKWARD, ModItems.DRIED_HERBS.get(), Potions.REGENERATION);
    }

    @SuppressWarnings("unused") private static final Object REF = Items.AIR;
}
