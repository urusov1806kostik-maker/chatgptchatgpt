package com.realcraft.station;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * Every physical work station. One generic block entity drives all of them;
 * the type decides slot count, layout, behaviour and rendering.
 */
public enum StationType implements StringRepresentable {
    GROUND_SPOT(4, Kind.MANUAL, 0.0f, 4),
    CHOPPING_STUMP(2, Kind.MANUAL, 0.75f, 4),
    CARPENTER_TABLE(6, Kind.MANUAL, 0.875f, 2),
    SAWMILL(1, Kind.MANUAL, 0.875f, 8),
    FORGE(4, Kind.FORGE, 0.625f, 1),
    SMITHING_ANVIL(4, Kind.MANUAL, 1.0f, 1),
    QUENCH_TUB(1, Kind.TUB, 0.375f, 1),
    STONEMASON_TABLE(4, Kind.MANUAL, 0.875f, 8),
    KITCHEN_TABLE(6, Kind.MANUAL, 0.875f, 4),
    KITCHEN_STOVE(6, Kind.STOVE, 0.9375f, 1),
    MILLSTONE(1, Kind.MANUAL, 0.75f, 16),
    WEAVING_LOOM(4, Kind.MANUAL, 0.5f, 4),
    SEWING_TABLE(6, Kind.MANUAL, 0.875f, 2),
    POTTERY_WHEEL(1, Kind.MANUAL, 0.625f, 4),
    ALCHEMY_TABLE(4, Kind.BREWER, 0.875f, 1),
    MECHANISM_TABLE(9, Kind.GRID, 0.875f, 1),
    ASSEMBLY_WORKBENCH(9, Kind.GRID, 0.875f, 1),
    MORTAR(2, Kind.MANUAL, 0.1875f, 16),
    CASTING_TABLE(3, Kind.CASTING, 0.75f, 1),
    DRYING_RACK(4, Kind.DRYER, 0.55f, 1),
    PAINTER_TABLE(2, Kind.MANUAL, 0.875f, 1),
    JEWELER_TABLE(4, Kind.MANUAL, 0.875f, 1),
    WOOD_VISE(1, Kind.MANUAL, 0.8125f, 1),
    SMITH_VISE(1, Kind.MANUAL, 0.875f, 1);

    public static final Codec<StationType> CODEC = StringRepresentable.fromEnum(StationType::values);

    public enum Kind { MANUAL, GRID, FORGE, STOVE, BREWER, TUB, CASTING, DRYER }

    public final int slots;
    public final Kind kind;
    /** Height of the work surface in block units. */
    public final float surface;
    /** Max number of recipe repetitions done in one go (bulk processing). */
    public final int maxBatch;

    StationType(int slots, Kind kind, float surface, int maxBatch) {
        this.slots = slots;
        this.kind = kind;
        this.surface = surface;
        this.maxBatch = maxBatch;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    @Override
    public String getSerializedName() { return id(); }

    public boolean isGrid() { return kind == Kind.GRID; }

    /** Needs a block entity ticker (heat, cooking, brewing, cooling). */
    public boolean ticks() {
        return kind == Kind.FORGE || kind == Kind.STOVE || kind == Kind.BREWER || kind == Kind.TUB
                || kind == Kind.CASTING || kind == Kind.DRYER || this == SMITHING_ANVIL || this == SMITH_VISE;
    }

    /** Stations that may hold hot metal / molten material. */
    public boolean acceptsHot() {
        return this == FORGE || this == SMITHING_ANVIL || this == QUENCH_TUB || this == CASTING_TABLE || this == SMITH_VISE;
    }

    public boolean usesFuel() { return kind == Kind.FORGE || kind == Kind.STOVE || kind == Kind.BREWER; }

    /** Slot position relative to block centre, in local (facing = north) space: {x, z}. */
    public float[] slotOffset(int i) {
        if (isGrid()) {
            int cx = i % 3, cz = i / 3;
            return new float[]{(cx - 1) * 0.26f, (cz - 1) * 0.26f};
        }
        if (this == ALCHEMY_TABLE) {
            // three flasks in a row at the back, ingredient bowl in front
            if (i < 3) return new float[]{(i - 1) * 0.27f, -0.12f};
            return new float[]{0.0f, 0.22f};
        }
        if (this == DRYING_RACK) return new float[]{(i - 1.5f) * 0.22f, 0f};
        if (isVise()) return new float[]{0f, 0f};
        if (this == CASTING_TABLE) {
            return new float[]{(i - 1) * 0.25f, 0f};
        }
        switch (slots) {
            case 1: return new float[]{0f, 0f};
            case 2: return new float[]{(i == 0 ? -0.17f : 0.17f), 0f};
            case 4: return new float[]{(i % 2 == 0 ? -0.2f : 0.2f), (i < 2 ? -0.18f : 0.18f)};
            case 6: return new float[]{((i % 3) - 1) * 0.27f, (i < 3 ? -0.17f : 0.17f)};
            default: return new float[]{0f, 0f};
        }
    }

    /** Half extents {x, z} of the area where items may be laid out freely. */
    public float[] bounds() {
        return switch (this) {
            case MORTAR, POTTERY_WHEEL, MILLSTONE -> new float[]{0.12f, 0.12f};
            case SMITHING_ANVIL -> new float[]{0.36f, 0.17f};
            case CHOPPING_STUMP, QUENCH_TUB, FORGE -> new float[]{0.3f, 0.3f};
            case SAWMILL -> new float[]{0.36f, 0.3f};
            case WEAVING_LOOM -> new float[]{0.34f, 0.1f};
            case GROUND_SPOT -> new float[]{0.4f, 0.4f};
            default -> new float[]{0.37f, 0.34f};
        };
    }

    /** Items can be laid freely where the player aims (not grid / fixed flask racks). */
    public boolean freeLayout() { return !isGrid() && this != ALCHEMY_TABLE && this != DRYING_RACK && !isVise(); }

    public boolean isVise() { return this == WOOD_VISE || this == SMITH_VISE; }

    /** Wooden stations are maintained with planks-based kits, all others the same way — kept for display. */
    public boolean wooden() {
        return switch (this) {
            case FORGE, SMITHING_ANVIL, STONEMASON_TABLE, KITCHEN_STOVE, MILLSTONE, MORTAR, CASTING_TABLE, SMITH_VISE -> false;
            default -> true;
        };
    }

    public static StationType byId(String id) {
        for (StationType t : values()) if (t.id().equals(id)) return t;
        return null;
    }
}
