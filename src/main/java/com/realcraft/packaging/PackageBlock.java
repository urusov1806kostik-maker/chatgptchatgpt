package com.realcraft.packaging;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realcraft.RCConfig;
import com.realcraft.registry.ModBlockEntities;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import com.realcraft.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A physical package. Controls (all checked on the server):
 * <ul>
 * <li>RMB with an item — put it in (open package); RMB with empty hand — take the last stack out.</li>
 * <li>Sneak + RMB with string/cordage/strap, paper or cloth — start tying, wrapping or covering; Sneak + RMB with a hammer — nail the lid;
 *     Sneak + RMB empty hand — next fold/knot/buckle step, or pick the package up once it is closed (or empty).</li>
 * <li>On a closed package: RMB with a knife/shears cuts ties, RMB with a hammer pries the lid, RMB empty hand unfolds/unbuckles;
 *     RMB with a shipping label, wax seal or gift paper labels, seals or wraps it.</li>
 * </ul>
 */
public class PackageBlock extends BaseEntityBlock {
    public static final MapCodec<PackageBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            net.minecraft.util.StringRepresentable.fromEnum(PackageType::values).fieldOf("package").forGetter(b -> b.type), propertiesCodec()).apply(i, PackageBlock::new));
    public final PackageType type;

    public PackageBlock(PackageType type, Properties p) {
        super(p);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HorizontalDirectionalBlock.FACING); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new PackageBlockEntity(p, s); }

    @Nullable @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? createTickerHelper(t, ModBlockEntities.PACKAGE.get(), PackageBlockEntity::clientTick) : null;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(HorizontalDirectionalBlock.FACING, r.rotate(s.getValue(HorizontalDirectionalBlock.FACING))); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        AABB b = type.shape.bounds();
        Direction f = s.getValue(HorizontalDirectionalBlock.FACING);
        if (f.getAxis() == Direction.Axis.X) return Block.box(b.minZ * 16, b.minY * 16, b.minX * 16, b.maxZ * 16, b.maxY * 16, b.maxX * 16);
        return type.shape;
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
        return l.getBlockEntity(p) instanceof PackageBlockEntity be ? Math.round(be.fill() * 15) : 0;
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP) || l.getBlockState(p.below()).getBlock() instanceof PackageBlock
                || !l.getBlockState(p.below()).isAir();
    }

    @Override
    public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player player) {
        if (player.isCreative() && l.getBlockEntity(p) instanceof PackageBlockEntity be && be.isEmpty() && !be.isClosed()) be.skipDrops = true;
        return super.playerWillDestroy(l, p, s, player);
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean moved) {
        if (!s.is(n.getBlock()) && !l.isClientSide && l.getBlockEntity(p) instanceof PackageBlockEntity be) be.dropOnRemoval(l, p);
        super.onRemove(s, l, p, n, moved);
    }

    // ================================================================================================ interaction

    /** Entry point from the right-click event (so sneak + item works too). Returns PASS if nothing happened. */
    public static InteractionResult interact(Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PackageBlockEntity be) || !RCConfig.PACKAGING.get()) return InteractionResult.PASS;
        boolean client = level.isClientSide;
        ItemStack held = player.getItemInHand(hand);
        boolean sneak = player.isSecondaryUseActive();
        PackageType t = be.type;
        if (hand == InteractionHand.OFF_HAND && held.isEmpty()) return InteractionResult.PASS;

        if (!be.isClosed()) {
            // ---------------- open (or being closed)
            if (sneak) {
                var mat = t.close.material();
                if (be.closeProgress() == 0 && !held.isEmpty() && mat != null && mat.test(held)) {
                    if (be.isEmpty()) return fail(player, client, "message.realcraft.package_empty");
                    if (!client) { if (!player.getAbilities().instabuild) held.shrink(1); closeStep(level, pos, be, player); }
                    return InteractionResult.sidedSuccess(client);
                }
                if (!held.isEmpty() && t.close.needsHammer() && held.is(ModTags.HAMMERS)) {
                    if (be.isEmpty()) return fail(player, client, "message.realcraft.package_empty");
                    if (!client) { closeStep(level, pos, be, player); held.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand)); }
                    return InteractionResult.sidedSuccess(client);
                }
                if (!held.isEmpty()) return InteractionResult.PASS;
                if (be.isEmpty() && be.closeProgress() == 0) return pickUp(level, pos, be, player, client);
                if (mat == null && !t.close.needsHammer() || (mat != null && be.closeProgress() > 0)) {
                    if (!client) closeStep(level, pos, be, player);
                    return InteractionResult.sidedSuccess(client);
                }
                return fail(player, client, t.close.needsHammer() ? "message.realcraft.package_need_hammer" : "message.realcraft.package_need_" + t.close.name().toLowerCase());
            }
            if (be.closeProgress() > 0) {
                // a half-tied package: RMB empty hand unties it again
                if (held.isEmpty()) { if (!client) { be.resetClosing(); sound(level, pos, SoundEvents.WOOL_BREAK, 0.8f); } return InteractionResult.sidedSuccess(client); }
                return InteractionResult.PASS;
            }
            if (!held.isEmpty()) {
                if (!be.canAccept(held)) {
                    String why = com.realcraft.station.Heat.isHot(held) ? "message.realcraft.package_hot"
                            : PackageRules.holdsSomething(held) ? "message.realcraft.package_nested" : "message.realcraft.package_refuses";
                    return fail(player, client, why);
                }
                if (!client) {
                    ItemStack rest = be.insert(held, false);
                    if (rest.getCount() == held.getCount()) return fail(player, false, "message.realcraft.package_full");
                    if (!player.getAbilities().instabuild) player.setItemInHand(hand, rest);
                    level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.8f, 0.8f + level.random.nextFloat() * 0.3f);
                }
                return InteractionResult.sidedSuccess(client);
            }
            if (be.isEmpty()) return InteractionResult.PASS;
            if (!client) {
                ItemStack got = be.takeLast(64);
                if (!player.addItem(got)) player.drop(got, false);
                level.playSound(null, pos, SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.BLOCKS, 0.8f, 1f);
            }
            return InteractionResult.sidedSuccess(client);
        }

        // ---------------- closed
        if (sneak && held.isEmpty()) return pickUp(level, pos, be, player, client);
        if (held.is(ModItems.SHIPPING_LABEL.get())) {
            if (client) com.realcraft.client.ClientAccess.openPackageLabel(pos);
            return InteractionResult.sidedSuccess(client);
        }
        if (held.is(ModItems.WAX_SEAL.get())) {
            if (be.hasSeal()) return fail(player, client, "message.realcraft.package_sealed_already");
            if (!client) {
                be.setSeal(player.getGameProfile().getName());
                if (!player.getAbilities().instabuild) held.shrink(1);
                sound(level, pos, SoundEvents.HONEYCOMB_WAX_ON, 1f);
                player.displayClientMessage(Component.translatable("message.realcraft.package_sealed"), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (held.is(ModItems.GIFT_PAPER.get())) {
            if (!t.wrappable()) return fail(player, client, "message.realcraft.package_no_gift");
            if (!client) {
                be.setGift(GiftPaperItem.color(held).getId());
                if (!player.getAbilities().instabuild) held.shrink(1);
                sound(level, pos, SoundEvents.BOOK_PAGE_TURN, 1f);
                level.blockEvent(pos, be.getBlockState().getBlock(), 1, 3);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (sneak) return InteractionResult.PASS;
        PackageType.Open how = t.close.opening();
        boolean ok = switch (how) {
            case HAND -> held.isEmpty();
            case CUT -> held.is(ModTags.KNIVES) || held.is(net.neoforged.neoforge.common.Tags.Items.TOOLS_SHEAR) || held.is(Items.SHEARS);
            case PRY -> held.is(ModTags.HAMMERS);
        };
        if (!ok) return held.isEmpty() ? fail(player, client, "message.realcraft.package_open_" + how.name().toLowerCase()) : InteractionResult.PASS;
        if (!client) {
            boolean wasSealed = be.hasSeal();
            boolean open = be.stepOpen();
            switch (how) {
                case CUT -> sound(level, pos, SoundEvents.SHEEP_SHEAR, 1f);
                case PRY -> sound(level, pos, open ? SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR : SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.4f);
                default -> sound(level, pos, t == PackageType.LEATHER_BAG ? SoundEvents.ARMOR_EQUIP_LEATHER.value() : SoundEvents.BOOK_PAGE_TURN, 1f);
            }
            if (!held.isEmpty() && held.isDamageableItem()) held.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
            if (open) {
                if (t.close == PackageType.Close.COVER && !player.addItem(new ItemStack(ModItems.CLOTH.get()))) player.drop(new ItemStack(ModItems.CLOTH.get()), false);
                if (wasSealed) player.displayClientMessage(Component.translatable("message.realcraft.package_seal_broken"), true);
                if (level instanceof ServerLevel sl) {
                    var c = pos.getCenter();
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, c.x, c.y, c.z, 6, 0.25, 0.2, 0.25, 0.02);
                }
                sound(level, pos, SoundEvents.BUNDLE_DROP_CONTENTS, 0.9f);
            }
        }
        return InteractionResult.sidedSuccess(client);
    }

    private static InteractionResult fail(Player p, boolean client, String key) {
        if (!client) p.displayClientMessage(Component.translatable(key), true);
        return InteractionResult.sidedSuccess(client);
    }

    private static void sound(Level l, BlockPos p, SoundEvent s, float vol) {
        l.playSound(null, p, s, SoundSource.BLOCKS, vol, 0.9f + l.random.nextFloat() * 0.2f);
    }

    private static void closeStep(Level level, BlockPos pos, PackageBlockEntity be, Player player) {
        boolean done = be.stepClose();
        switch (be.type.close) {
            case FOLD, WRAP -> sound(level, pos, SoundEvents.BOOK_PAGE_TURN, 1f);
            case TIE -> sound(level, pos, SoundEvents.WOOL_PLACE, 1f);
            case BUCKLE -> sound(level, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1f);
            case COVER -> sound(level, pos, SoundEvents.WOOL_PLACE, 0.8f);
            case NAIL -> sound(level, pos, com.realcraft.registry.ModSounds.get("join"), 1f);
        }
        if (done) {
            if (be.type == PackageType.WOODEN_CRATE || be.type == PackageType.PACKING_BARREL) sound(level, pos, SoundEvents.BARREL_CLOSE, 0.8f);
            player.displayClientMessage(Component.translatable("message.realcraft.package_closed"), true);
        }
    }

    /** Takes the whole package (with its contents) into the hands. */
    private static InteractionResult pickUp(Level level, BlockPos pos, PackageBlockEntity be, Player player, boolean client) {
        if (client) return InteractionResult.SUCCESS;
        ItemStack st = be.toItem();
        be.skipDrops = true;
        level.removeBlock(pos, false);
        if (player.getMainHandItem().isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, st);
        else if (!player.addItem(st)) player.drop(st, false);
        level.playSound(null, pos, be.type.heavy ? SoundEvents.ARMOR_EQUIP_GENERIC.value() : SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.8f, 0.8f);
        return InteractionResult.CONSUME;
    }
}
