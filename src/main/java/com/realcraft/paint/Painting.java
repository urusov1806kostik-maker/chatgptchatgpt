package com.realcraft.paint;

import com.realcraft.RCConfig;
import com.realcraft.item.PaintPotItem;
import com.realcraft.registry.ModBlocks;
import com.realcraft.station.VaseBlock;
import com.realcraft.storage.StorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Brushing paint onto wood blocks, doors, furniture and vases in the world, coat by coat. */
public final class Painting {
    private static final Map<BlockPos, Integer> STROKES = new HashMap<>();
    public static final int STROKES_PER_COAT = 3;

    private Painting() {}

    public static boolean paintable(BlockState st, ServerLevel level, BlockPos pos) {
        return st.is(BlockTags.PLANKS) || st.getBlock() instanceof PaintBlocks.Planks || (st.is(BlockTags.WOODEN_DOORS))
                || st.getBlock() instanceof PaintBlocks.Door || st.getBlock() instanceof VaseBlock || level.getBlockEntity(pos) instanceof StorageBlockEntity;
    }

    /** One brush stroke. Returns false when the brush should stop (nothing left to paint / no paint). */
    public static boolean stroke(ServerLevel level, BlockPos pos, Player player) {
        if (!RCConfig.PAINTING.get()) return false;
        ItemStack pot = player.getOffhandItem();
        if (!(pot.getItem() instanceof PaintPotItem)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.realcraft.need_paint"), true);
            return false;
        }
        DyeColor c = PaintPotItem.color(pot);
        BlockState st = level.getBlockState(pos);
        if (!paintable(st, level, pos)) return false;
        if (isFullyPainted(st, level, pos, c)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.realcraft.painted"), true);
            return false;
        }
        int col = c.getTextureDiffuseColor();
        level.sendParticles(new DustParticleOptions(new Vector3f(((col >> 16) & 255) / 255f, ((col >> 8) & 255) / 255f, (col & 255) / 255f), 0.8f),
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.35, 0.35, 0.35, 0);
        level.playSound(null, pos, com.realcraft.registry.ModSounds.get("paint"), SoundSource.BLOCKS, 0.5f, 1f + level.random.nextFloat() * 0.2f);
        int n = STROKES.merge(pos.immutable(), 1, Integer::sum);
        if (n < STROKES_PER_COAT) return true;
        STROKES.remove(pos);
        coat(level, pos, st, c);
        player.setItemInHand(InteractionHand.OFF_HAND, PaintPotItem.use(pot));
        return true;
    }

    static boolean isFullyPainted(BlockState st, ServerLevel level, BlockPos pos, DyeColor c) {
        if (st.hasProperty(PaintBlocks.COLOR) && st.hasProperty(PaintBlocks.COVERAGE) && !(st.getBlock() instanceof VaseBlock && !st.getValue(BlockStateProperties.ATTACHED)))
            return st.getValue(PaintBlocks.COLOR) == c && st.getValue(PaintBlocks.COVERAGE) >= 3;
        if (level.getBlockEntity(pos) instanceof StorageBlockEntity s) return s.paintColor() == c.getId() && s.paintCoverage() >= 3;
        return false;
    }

    static void coat(ServerLevel level, BlockPos pos, BlockState st, DyeColor c) {
        if (level.getBlockEntity(pos) instanceof StorageBlockEntity s) { s.paint(c); return; }
        if (st.getBlock() instanceof VaseBlock) {
            boolean painted = st.getValue(BlockStateProperties.ATTACHED);
            int cov = painted && st.getValue(PaintBlocks.COLOR) == c ? Math.min(3, st.getValue(PaintBlocks.COVERAGE) + 1) : 1;
            level.setBlock(pos, st.setValue(BlockStateProperties.ATTACHED, true).setValue(PaintBlocks.COLOR, c).setValue(PaintBlocks.COVERAGE, cov), Block.UPDATE_ALL);
            return;
        }
        if (st.is(BlockTags.PLANKS) && !(st.getBlock() instanceof PaintBlocks.Planks)) {
            level.setBlock(pos, ModBlocks.PAINTED_PLANKS.get().defaultBlockState().setValue(PaintBlocks.COLOR, c).setValue(PaintBlocks.COVERAGE, 1), Block.UPDATE_ALL);
            return;
        }
        if (st.getBlock() instanceof PaintBlocks.Planks) {
            int cov = st.getValue(PaintBlocks.COLOR) == c ? Math.min(3, st.getValue(PaintBlocks.COVERAGE) + 1) : 1;
            level.setBlock(pos, st.setValue(PaintBlocks.COLOR, c).setValue(PaintBlocks.COVERAGE, cov), Block.UPDATE_ALL);
            return;
        }
        if (st.getBlock() instanceof DoorBlock) {
            BlockPos lower = st.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
            BlockState lo = level.getBlockState(lower), up = level.getBlockState(lower.above());
            int cov = 1;
            if (lo.getBlock() instanceof PaintBlocks.Door && lo.getValue(PaintBlocks.COLOR) == c) cov = Math.min(3, lo.getValue(PaintBlocks.COVERAGE) + 1);
            BlockState base = ModBlocks.PAINTED_DOOR.get().defaultBlockState().setValue(PaintBlocks.COLOR, c).setValue(PaintBlocks.COVERAGE, cov)
                    .setValue(DoorBlock.FACING, lo.getValue(DoorBlock.FACING)).setValue(DoorBlock.HINGE, lo.getValue(DoorBlock.HINGE))
                    .setValue(DoorBlock.OPEN, lo.getValue(DoorBlock.OPEN)).setValue(DoorBlock.POWERED, lo.getValue(DoorBlock.POWERED));
            level.setBlock(lower.above(), base.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(lower, base.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
