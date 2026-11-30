package com.realcraft.paint;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Painted wood: colour + how thoroughly it is covered (the brush adds coats one by one). */
public final class PaintBlocks {
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    public static final IntegerProperty COVERAGE = IntegerProperty.create("coverage", 1, 3);

    private PaintBlocks() {}

    public static class Planks extends Block {
        public static final MapCodec<Planks> CODEC = simpleCodec(Planks::new);
        public Planks(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(COLOR, DyeColor.WHITE).setValue(COVERAGE, 3)); }
        @Override protected MapCodec<? extends Block> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(COLOR, COVERAGE); }
    }

    public static class Door extends DoorBlock {
        public Door(Properties p) {
            super(BlockSetType.OAK, p);
            registerDefaultState(defaultBlockState().setValue(COLOR, DyeColor.WHITE).setValue(COVERAGE, 3));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(COLOR, COVERAGE); }
    }

    /** Wood base colour blended toward the dye by coverage. */
    public static int tint(DyeColor c, int coverage) { return tint(0xC9A26B, c, coverage); }

    /** Base colour blended toward the dye by coverage (1..3 coats). */
    public static int tint(int base, DyeColor c, int coverage) {
        int dye = c.getTextureDiffuseColor() & 0xFFFFFF;
        float t = coverage / 3f * 0.85f + 0.15f;
        int r = (int) (((base >> 16) & 255) * (1 - t) + ((dye >> 16) & 255) * t);
        int g = (int) (((base >> 8) & 255) * (1 - t) + ((dye >> 8) & 255) * t);
        int b = (int) ((base & 255) * (1 - t) + (dye & 255) * t);
        return (r << 16) | (g << 8) | b;
    }
}
