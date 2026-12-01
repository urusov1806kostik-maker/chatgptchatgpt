package com.realcraft.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realcraft.RealCraft;
import com.realcraft.recipe.WorkingRecipe;
import com.realcraft.registry.ModItems;
import com.realcraft.registry.ModRecipes;
import com.realcraft.station.StationType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * The Craftsman's Book: an in-game, searchable guide to every physical recipe with a rotating 3D model,
 * materials, tools, station, step-by-step instructions and an animated preview of the crafting process.
 */
public class CraftsmansBookScreen extends Screen {
    private static final ResourceLocation TEX = RealCraft.id("textures/gui/craftsmans_book.png");
    private static final int W = 300, H = 190;
    private static final int ROWS = 8;

    /** A displayable recipe: one station, a list of input slots, a tool, a result and steps. */
    record Entry(StationType station, List<List<ItemStack>> inputs, List<Integer> counts, List<ItemStack> tools, ItemStack result,
                 List<Component> steps, boolean grid, int heat, String search) {}

    private final List<Entry> all = new ArrayList<>();
    private List<Entry> shown = new ArrayList<>();
    @Nullable private StationType category;
    private int scroll;
    @Nullable private Entry selected;
    private EditBox search;
    private int left, top;
    private final String initialSearch;
    private float time;

    public CraftsmansBookScreen(@Nullable String search) {
        super(Component.translatable("item.realcraft.craftsmans_book"));
        this.initialSearch = search == null ? "" : search;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        if (all.isEmpty()) build();
        search = new EditBox(font, left + 18, top + 14, 120, 12, Component.translatable("book.realcraft.search"));
        search.setBordered(true);
        search.setHint(Component.translatable("book.realcraft.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(initialSearch);
        search.setResponder(s -> { scroll = 0; filter(); });
        addRenderableWidget(search);
        filter();
    }

    // ------------------------------------------------------------------ data

    private void build() {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        RecipeManager rm = mc.level.getRecipeManager();
        var reg = mc.level.registryAccess();
        for (RecipeHolder<WorkingRecipe> h : rm.getAllRecipesFor(ModRecipes.WORKING.get())) {
            WorkingRecipe r = h.value();
            List<List<ItemStack>> in = new ArrayList<>();
            List<Integer> counts = new ArrayList<>();
            for (SizedIngredient s : r.ingredients()) { in.add(Arrays.asList(s.ingredient().getItems())); counts.add(s.count()); }
            List<ItemStack> tools = r.tool().map(t -> Arrays.asList(t.getItems())).orElse(List.of());
            all.add(new Entry(r.station(), in, counts, tools, r.result(), steps(r), false, r.heat(), key(r.result())));
        }
        for (RecipeHolder<CraftingRecipe> h : rm.getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe r = h.value();
            ItemStack res = r.getResultItem(reg);
            if (res.isEmpty() || r.isSpecial()) continue;
            List<List<ItemStack>> in = new ArrayList<>();
            List<Integer> counts = new ArrayList<>();
            List<Ingredient> ings = r.getIngredients();
            if (r instanceof ShapedRecipe sr) {
                for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) {
                    Ingredient ing = x < sr.getWidth() && y < sr.getHeight() ? ings.get(y * sr.getWidth() + x) : Ingredient.EMPTY;
                    in.add(Arrays.asList(ing.getItems()));
                    counts.add(1);
                }
            } else {
                for (int i = 0; i < 9; i++) { in.add(i < ings.size() ? Arrays.asList(ings.get(i).getItems()) : List.of()); counts.add(1); }
            }
            boolean mech = r.category() == CraftingBookCategory.REDSTONE;
            StationType st = mech ? StationType.MECHANISM_TABLE : StationType.ASSEMBLY_WORKBENCH;
            List<ItemStack> tools = List.of(new ItemStack(ModItems.STONE_HAMMER.get()), new ItemStack(ModItems.IRON_HAMMER.get()));
            if (mech) tools = List.of(new ItemStack(ModItems.IRON_PINCERS.get()), new ItemStack(ModItems.IRON_HAMMER.get()));
            List<Component> steps = new ArrayList<>();
            steps.add(Component.translatable("book.realcraft.step.station", stationName(st)));
            steps.add(Component.translatable("book.realcraft.step.grid"));
            steps.add(Component.translatable("book.realcraft.step.tool", tools.get(0).getHoverName(), 3));
            steps.add(Component.translatable("book.realcraft.step.take", res.getHoverName()));
            all.add(new Entry(st, in, counts, tools, res, steps, true, 0, key(res)));
        }
        for (RecipeHolder<StonecutterRecipe> h : rm.getAllRecipesFor(RecipeType.STONECUTTING)) {
            ItemStack res = h.value().getResultItem(reg);
            List<ItemStack> tools = List.of(new ItemStack(ModItems.FLINT_CHISEL.get()), new ItemStack(ModItems.IRON_CHISEL.get()), new ItemStack(ModItems.DIAMOND_CHISEL.get()));
            List<Component> steps = List.of(
                    Component.translatable("book.realcraft.step.station", stationName(StationType.STONEMASON_TABLE)),
                    Component.translatable("book.realcraft.step.place_one", h.value().getIngredients().get(0).getItems().length > 0 ? h.value().getIngredients().get(0).getItems()[0].getHoverName() : Component.literal("?")),
                    Component.translatable("book.realcraft.step.cycle"),
                    Component.translatable("book.realcraft.step.tool", tools.get(0).getHoverName(), 3),
                    Component.translatable("book.realcraft.step.take", res.getHoverName()));
            all.add(new Entry(StationType.STONEMASON_TABLE, List.of(Arrays.asList(h.value().getIngredients().get(0).getItems())), List.of(1),
                    tools, res, steps, false, 0, key(res)));
        }
        for (RecipeHolder<SmokingRecipe> h : rm.getAllRecipesFor(RecipeType.SMOKING)) {
            ItemStack res = h.value().getResultItem(reg);
            List<Component> steps = List.of(
                    Component.translatable("book.realcraft.step.station", stationName(StationType.KITCHEN_STOVE)),
                    Component.translatable("book.realcraft.step.fuel"),
                    Component.translatable("book.realcraft.step.place_one", h.value().getIngredients().get(0).getItems().length > 0 ? h.value().getIngredients().get(0).getItems()[0].getHoverName() : Component.literal("?")),
                    Component.translatable("book.realcraft.step.wait", Math.max(1, h.value().getCookingTime() / 20)),
                    Component.translatable("book.realcraft.step.take", res.getHoverName()));
            all.add(new Entry(StationType.KITCHEN_STOVE, List.of(Arrays.asList(h.value().getIngredients().get(0).getItems())), List.of(1),
                    List.of(), res, steps, false, 0, key(res)));
        }
        for (RecipeHolder<com.realcraft.casting.CastingRecipe> h : rm.getAllRecipesFor(ModRecipes.CASTING.get())) {
            var r = h.value();
            ItemStack[] molds = r.mold().getItems();
            Component metal = Component.translatable("metal.realcraft." + r.metal());
            List<Component> steps = List.of(
                    Component.translatable("book.realcraft.step.smelt", metal),
                    Component.translatable("book.realcraft.step.mold", molds.length > 0 ? molds[0].getHoverName() : Component.literal("?")),
                    Component.translatable("book.realcraft.step.pour", r.amount()),
                    Component.translatable("book.realcraft.step.take", r.result().getHoverName()),
                    Component.translatable("book.realcraft.step.quench"));
            all.add(new Entry(StationType.CASTING_TABLE, List.of(Arrays.asList(molds), List.of(new ItemStack(ModItems.SMELTER.get())), List.of(new ItemStack(ModItems.FAUCET.get()))),
                    List.of(1, 1, 1), List.of(), r.result(), steps, false, 0, key(r.result()) + " литьё casting " + r.metal()));
        }
        // alchemy summary entry
        all.add(new Entry(StationType.ALCHEMY_TABLE, List.of(List.of(new ItemStack(Items.GLASS_BOTTLE)), List.of(new ItemStack(Items.NETHER_WART)), List.of(new ItemStack(Items.BLAZE_POWDER))),
                List.of(3, 1, 1), List.of(new ItemStack(ModItems.STONE_PESTLE.get())), new ItemStack(Items.POTION),
                List.of(Component.translatable("book.realcraft.alchemy.1"), Component.translatable("book.realcraft.alchemy.2"),
                        Component.translatable("book.realcraft.alchemy.3"), Component.translatable("book.realcraft.alchemy.4"),
                        Component.translatable("book.realcraft.alchemy.5")), false, 0, "potion зелье alchemy алхимия"));
        all.sort(Comparator.comparing((Entry e) -> e.station.ordinal()).thenComparing(e -> e.result.getHoverName().getString()));
    }

    private static String key(ItemStack s) { return s.getHoverName().getString().toLowerCase(Locale.ROOT) + " " + s.getItem().toString(); }

    static Component stationName(StationType t) {
        return t == StationType.GROUND_SPOT ? Component.translatable("block.realcraft.ground_spot")
                : Component.translatable("block.realcraft." + t.id());
    }

    private List<Component> steps(WorkingRecipe r) {
        List<Component> out = new ArrayList<>();
        if (r.station() == StationType.GROUND_SPOT) out.add(Component.translatable("book.realcraft.step.ground"));
        else out.add(Component.translatable("book.realcraft.step.station", stationName(r.station())));
        if (r.station().usesFuel()) out.add(Component.translatable("book.realcraft.step.fuel"));
        StringBuilder sb = new StringBuilder();
        for (SizedIngredient s : r.ingredients()) {
            ItemStack[] it = s.ingredient().getItems();
            if (sb.length() > 0) sb.append(", ");
            sb.append(s.count()).append("× ").append(it.length > 0 ? it[0].getHoverName().getString() : "?");
        }
        out.add(Component.translatable("book.realcraft.step.place", sb.toString()));
        if (r.heat() > 0 && r.station() != StationType.FORGE)
            out.add(Component.translatable("book.realcraft.step.heat", r.heat()));
        if (r.time() > 0) {
            out.add(Component.translatable("book.realcraft.step.wait", Math.max(1, r.time() / 20)));
        } else if (r.tool().isPresent()) {
            ItemStack[] t = r.tool().get().getItems();
            out.add(Component.translatable("book.realcraft.step.tool", t.length > 0 ? t[0].getHoverName() : Component.literal("?"), Mth.ceil(r.work())));
        } else {
            out.add(Component.translatable("book.realcraft.step.hands", Mth.ceil(r.work())));
        }
        out.add(Component.translatable("book.realcraft.step.take", r.result().getHoverName()));
        if (r.heat() > 0 && r.station() == StationType.SMITHING_ANVIL)
            out.add(Component.translatable("book.realcraft.step.quench"));
        return out;
    }

    private void filter() {
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        shown = new ArrayList<>();
        for (Entry e : all) {
            if (category != null && e.station != category) continue;
            if (!q.isEmpty() && !e.search.contains(q)) continue;
            shown.add(e);
        }
        if (selected == null || !shown.contains(selected)) selected = shown.isEmpty() ? null : shown.get(0);
        scroll = Mth.clamp(scroll, 0, Math.max(0, shown.size() - ROWS));
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        time += partial;
        super.render(g, mx, my, partial);   // background (blur) + book page + widgets, in that order
        drawList(g, mx, my);
        if (selected != null) drawRecipe(g, selected, mx, my);
        else g.drawString(font, Component.translatable("book.realcraft.nothing"), left + 165, top + 20, 0x5a4632, false);
    }

    /** Vanilla blurs the world here; the book must be drawn after the blur, never under it. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        g.blit(TEX, left, top, 0, 0, W, H, 512, 256);
        drawTabs(g, mx, my);
    }

    private void drawTabs(GuiGraphics g, int mx, int my) {
        StationType[] types = StationType.values();
        int x = left - 22;
        for (int i = -1; i < types.length; i++) {
            int y = top + 4 + (i + 1) * 9;
            boolean sel = (i < 0 && category == null) || (i >= 0 && types[i] == category);
            g.fill(x + (sel ? 0 : 4), y, x + 22, y + 9, sel ? 0xFFC9A66B : 0xFF8B6B43);
            g.fill(x + (sel ? 1 : 5), y + 1, x + 22, y + 8, sel ? 0xFFF1DDB3 : 0xFFB58F5C);
            ItemStack icon = i < 0 ? new ItemStack(ModItems.CRAFTSMANS_BOOK.get())
                    : types[i] == StationType.GROUND_SPOT ? new ItemStack(Items.FLINT) : new ItemStack(ModItems.STATIONS.get(types[i]).get());
            PoseStack ps = g.pose();
            ps.pushPose();
            ps.translate(x + (sel ? 6 : 9), y + 0.5, 0);
            ps.scale(0.5f, 0.5f, 1);
            g.renderItem(icon, 0, 0);
            ps.popPose();
            if (mx >= x && mx < x + 22 && my >= y && my < y + 9) {
                g.renderTooltip(font, i < 0 ? Component.translatable("book.realcraft.all") : stationName(types[i]), mx, my);
            }
        }
    }

    private void drawList(GuiGraphics g, int mx, int my) {
        int x = left + 16, y = top + 32;
        g.drawString(font, Component.translatable("book.realcraft.count", shown.size()), x, top + 178 - 2, 0x7a6448, false);
        for (int i = 0; i < ROWS; i++) {
            int idx = scroll + i;
            if (idx >= shown.size()) break;
            Entry e = shown.get(idx);
            int ry = y + i * 18;
            boolean hover = mx >= x && mx < x + 124 && my >= ry && my < ry + 18;
            if (e == selected) g.fill(x - 1, ry, x + 124, ry + 18, 0x40A07040);
            else if (hover) g.fill(x - 1, ry, x + 124, ry + 18, 0x20A07040);
            g.renderItem(e.result, x, ry + 1);
            String name = font.plainSubstrByWidth(e.result.getHoverName().getString(), 100);
            g.drawString(font, name, x + 19, ry + 5, 0x3b2a1a, false);
        }
        if (shown.size() > ROWS) {
            float f = scroll / (float) Math.max(1, shown.size() - ROWS);
            int bx = left + 142, by = top + 32 + (int) (f * (ROWS * 18 - 14));
            g.fill(bx, top + 32, bx + 3, top + 32 + ROWS * 18, 0x30402010);
            g.fill(bx, by, bx + 3, by + 14, 0xFF8B6B43);
        }
    }

    private int stepScroll;

    private void drawRecipe(GuiGraphics g, Entry e, int mx, int my) {
        int px = left + 160, py = top + 12;
        int cycle = (int) (time / 25);
        g.drawString(font, font.plainSubstrByWidth(e.result.getHoverName().getString(), 126), px, py, 0x2b1d10, false);
        g.drawString(font, font.plainSubstrByWidth(stationName(e.station).getString(), 126), px, py + 10, 0x7a5a32, false);

        draw3D(g, e.result, px + 20, py + 44, 30f);
        if (e.result.getCount() > 1) g.drawString(font, "×" + e.result.getCount(), px + 30, py + 58, 0x2b1d10, false);
        drawPreview(g, e, px + 52, py + 22, cycle);

        // materials (left) and tool (right column)
        int my0 = py + 74;
        small(g, Component.translatable("book.realcraft.materials"), px, my0, 0x5a3d1e);
        small(g, Component.translatable("book.realcraft.tool"), px + 82, my0, 0x5a3d1e);
        int rowsUsed;
        if (e.grid) {
            for (int i = 0; i < 9; i++) {
                int gx = px + (i % 3) * 17, gy = my0 + 8 + (i / 3) * 17;
                g.fill(gx, gy, gx + 16, gy + 16, 0x30402010);
                List<ItemStack> opts = e.inputs.get(i);
                if (!opts.isEmpty()) {
                    ItemStack it = opts.get(cycle % opts.size());
                    g.renderItem(it, gx, gy);
                    if (mx >= gx && mx < gx + 16 && my >= gy && my < gy + 16) g.renderTooltip(font, it, mx, my);
                }
            }
            rowsUsed = 51;
        } else {
            int shown = 0;
            for (int i = 0; i < e.inputs.size(); i++) {
                List<ItemStack> opts = e.inputs.get(i);
                if (opts.isEmpty()) continue;
                int gx = px + (shown % 4) * 18, gy = my0 + 8 + (shown / 4) * 18;
                ItemStack it = opts.get(cycle % opts.size()).copyWithCount(e.counts.get(i));
                g.renderItem(it, gx, gy);
                g.renderItemDecorations(font, it, gx, gy);
                if (mx >= gx && mx < gx + 16 && my >= gy && my < gy + 16) g.renderTooltip(font, it, mx, my);
                shown++;
            }
            rowsUsed = 18 * Math.max(1, (shown + 3) / 4);
        }
        int toolX = px + 90, toolY = my0 + 9;
        if (e.tools.isEmpty()) {
            g.renderItem(new ItemStack(Items.LEATHER), toolX, toolY);
            if (mx >= toolX && mx < toolX + 16 && my >= toolY && my < toolY + 16)
                g.renderTooltip(font, Component.translatable("message.realcraft.bare_hands"), mx, my);
        } else {
            ItemStack tool = e.tools.get(cycle % e.tools.size());
            g.renderItem(tool, toolX, toolY);
            if (mx >= toolX && mx < toolX + 16 && my >= toolY && my < toolY + 16) g.renderTooltip(font, tool, mx, my);
        }
        if (e.heat > 0) small(g, Component.literal(e.heat + "°C"), px + 88, my0 + 28, 0xa03010);

        // steps, small font, scrollable with the mouse wheel over the right page
        int sy0 = my0 + 10 + rowsUsed;
        int bottom = top + H - 10;
        List<FormattedCharSequence> lines = new ArrayList<>();
        int n = 1;
        for (Component c : e.steps) {
            lines.addAll(font.split(FormattedText.composite(Component.literal(n + ". "), c), 168));
            n++;
        }
        int visible = Math.max(1, (bottom - sy0) / 7);
        stepScroll = Mth.clamp(stepScroll, 0, Math.max(0, lines.size() - visible));
        PoseStack ps = g.pose();
        for (int i = 0; i < visible && i + stepScroll < lines.size(); i++) {
            ps.pushPose();
            ps.translate(px, sy0 + i * 7, 0);
            ps.scale(0.75f, 0.75f, 1f);
            g.drawString(font, lines.get(i + stepScroll), 0, 0, 0x3b2a1a, false);
            ps.popPose();
        }
        if (lines.size() > visible) small(g, Component.literal(stepScroll + visible < lines.size() ? "▼" : "▲"), px + 122, bottom - 6, 0x8b6b43);
    }

    private void small(GuiGraphics g, Component c, int x, int y, int color) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, 0);
        ps.scale(0.75f, 0.75f, 1f);
        g.drawString(font, c, 0, 0, color, false);
        ps.popPose();
    }

    private void drawPreview(GuiGraphics g, Entry e, int x, int y, int cycle) {
        float loop = (time % 80f) / 80f;
        g.fill(x - 2, y - 2, x + 72, y + 46, 0x18402010);
        ItemStack stationIcon = e.station == StationType.GROUND_SPOT ? new ItemStack(Items.COARSE_DIRT) : new ItemStack(ModItems.STATIONS.get(e.station).get());
        draw3D(g, stationIcon, x + 35, y + 34, 22f);
        float conv = Mth.clamp(loop / 0.35f, 0f, 1f);
        int count = 0;
        for (List<ItemStack> opts : e.inputs) if (!opts.isEmpty()) count++;
        int k = 0;
        if (loop < 0.8f) {
            for (List<ItemStack> opts : e.inputs) {
                if (opts.isEmpty()) continue;
                double ang = Math.PI * 2 * k / Math.max(1, count);
                float r = 26f * (1f - conv * 0.75f);
                int ix = (int) (x + 28 + Math.cos(ang) * r), iy = (int) (y + 12 + Math.sin(ang) * r * 0.45f);
                PoseStack ps = g.pose();
                ps.pushPose();
                ps.translate(ix, iy, 100);
                ps.scale(0.7f, 0.7f, 1);
                g.renderItem(opts.get(cycle % opts.size()), 0, 0);
                ps.popPose();
                k++;
            }
        }
        if (!e.tools.isEmpty() && loop >= 0.35f && loop < 0.8f) {
            float strike = (float) Math.abs(Math.sin((loop - 0.35f) * Math.PI * 10));
            PoseStack ps = g.pose();
            ps.pushPose();
            ps.translate(x + 44, y - 2 + strike * 8, 200);
            ps.mulPose(Axis.ZP.rotationDegrees(-30 - strike * 50));
            g.renderItem(e.tools.get(cycle % e.tools.size()), -8, -8);
            ps.popPose();
        }
        float prog = Mth.clamp((loop - 0.35f) / 0.45f, 0f, 1f);
        g.fill(x, y + 42, x + 70, y + 45, 0xFF5a4632);
        g.fill(x, y + 42, x + (int) (70 * prog), y + 45, 0xFF6fb04a);
        if (loop >= 0.8f) {
            float pop = (loop - 0.8f) / 0.2f;
            PoseStack ps = g.pose();
            ps.pushPose();
            ps.translate(x + 28, y + 8 - pop * 4, 220);
            float s = 0.8f + (float) Math.sin(pop * Math.PI) * 0.4f;
            ps.scale(s, s, 1);
            g.renderItem(e.result, 0, 0);
            ps.popPose();
        }
    }

    private void draw3D(GuiGraphics g, ItemStack stack, int cx, int cy, float scale) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 150);
        ps.scale(scale, -scale, scale);
        ps.mulPose(Axis.XP.rotationDegrees(20));
        ps.mulPose(Axis.YP.rotationDegrees((time * 2f) % 360));
        Lighting.setupFor3DItems();
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, ps, g.bufferSource(), null, 0);
        g.flush();
        Lighting.setupForFlatItems();
        ps.popPose();
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        StationType[] types = StationType.values();
        int tx = left - 22;
        for (int i = -1; i < types.length; i++) {
            int y = top + 4 + (i + 1) * 9;
            if (mx >= tx && mx < tx + 22 && my >= y && my < y + 9) {
                category = i < 0 ? null : types[i];
                scroll = 0;
                filter();
                click();
                return true;
            }
        }
        int x = left + 16, y = top + 32;
        for (int i = 0; i < ROWS; i++) {
            int idx = scroll + i;
            if (idx >= shown.size()) break;
            int ry = y + i * 18;
            if (mx >= x && mx < x + 124 && my >= ry && my < ry + 18) {
                selected = shown.get(idx);
                stepScroll = 0;
                click();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx > left + 150) {
            stepScroll = Math.max(0, stepScroll - (int) Math.signum(sy));
            return true;
        }
        scroll = Mth.clamp(scroll - (int) Math.signum(sy) * 2, 0, Math.max(0, shown.size() - ROWS));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search.isFocused() && key != 256) return search.keyPressed(key, scan, mods) || true;
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
