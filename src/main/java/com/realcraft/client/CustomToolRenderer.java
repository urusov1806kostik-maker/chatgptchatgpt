package com.realcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.realcraft.data.Engraving;
import com.realcraft.data.ToolParts;
import com.realcraft.registry.ModComponents;
import com.realcraft.tools.CustomToolItems;
import com.realcraft.tools.CustomTools;
import com.realcraft.tools.ToolMaterial;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Builds custom tools from their parts in 3D: handle of the chosen wood and colour, the head in its metal and shape,
 * binding, metal fittings, a gem inlay and the engraved picture on the head. Same model in hand, inventory and world.
 */
public class CustomToolRenderer extends BlockEntityWithoutLevelRenderer {
    public static final CustomToolRenderer INSTANCE = new CustomToolRenderer();

    public CustomToolRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

    static TextureAtlasSprite sp(net.minecraft.resources.ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    static TextureAtlasSprite mc(String p) { return KineticRenderer.sprite("minecraft", p); }

    static TextureAtlasSprite wood(String id) {
        return switch (id) {
            case "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "crimson", "warped" ->
                    mc("block/stripped_" + id + (id.equals("crimson") || id.equals("warped") ? "_stem" : "_log"));
            case "bamboo" -> mc("block/stripped_bamboo_block");
            case "seasoned" -> mc("block/stripped_dark_oak_log");
            default -> mc("block/stripped_oak_log");
        };
    }

    static float px(float v) { return v / 16f; }

    static void box(VertexConsumer vc, PoseStack ps, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite s, int rgb, int light) {
        RenderUtil.box(vc, ps.last(), px(x0), px(y0), px(z0), px(x1), px(y1), px(z1), s, rgb, 255, light, 7);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        CustomTools.Type type = CustomToolItems.typeOf(stack.getItem());
        if (type == null) return;
        ToolParts p = CustomTools.parts(stack);
        VertexConsumer vc = ItemRenderer.getFoilBufferDirect(buf, net.minecraft.client.renderer.Sheets.cutoutBlockSheet(), true, stack.hasFoil());
        TextureAtlasSprite head = sp(ToolMaterial.get(p.head()).sprite());
        int hc = p.handleColor() < 0 ? 0xFFFFFF : p.handleColor();
        boolean sword = type == CustomTools.Type.SWORD;
        float handleTop = sword ? 5f : 12.5f;
        box(vc, ps, 7.2f, 0, 7.2f, 8.8f, handleTop, 8.8f, wood(p.handle()), hc, light);
        if (!p.fitting().isEmpty()) {
            TextureAtlasSprite f = fitting(p.fitting());
            box(vc, ps, 6.9f, 0, 6.9f, 9.1f, 1.4f, 9.1f, f, 0xFFFFFF, light);
        }
        if (!p.binding().isEmpty()) box(vc, ps, 6.95f, handleTop - 3f, 6.95f, 9.05f, handleTop - 0.8f, 9.05f, binding(p.binding()), bindingColor(p.binding()), light);
        float[] face = headGeometry(vc, ps, type, p.shape(), head, light);
        if (!p.inlay().isEmpty()) box(vc, ps, face[0] - 0.8f, face[1] - 0.8f, 6.6f, face[0] + 0.8f, face[1] + 0.8f, 7.0f, gem(p.inlay()), 0xFFFFFF, light);
        Engraving e = stack.get(ModComponents.ENGRAVING.get());
        if (e != null) {
            var black = mc("block/black_concrete");
            float size = face[2] / 16f;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                if (!e.pixel(x, y)) continue;
                float gx = face[0] - face[2] / 2 + x * size, gy = face[1] + face[3] / 2 - y * size * face[3] / face[2];
                box(vc, ps, gx, gy - size, 6.95f, gx + size, gy, 7.0f, black, 0x553322, light);
            }
        }
    }

    /** Draws the head; returns {centreX, centreY, faceWidth, faceHeight} of its front face in pixels. */
    static float[] headGeometry(VertexConsumer vc, PoseStack ps, CustomTools.Type t, int shape, TextureAtlasSprite s, int light) {
        switch (t) {
            case PICKAXE -> {
                float th = shape == 2 ? 2.6f : shape == 1 ? 1.2f : 1.8f;
                float half = shape == 1 ? 7.5f : 6.5f;
                box(vc, ps, 8 - half, 12.5f, 7f, 8 + half, 12.5f + th, 9f, s, 0xFFFFFF, light);
                box(vc, ps, 8 - half, 11f, 7.3f, 8 - half + 1.6f, 12.5f, 8.7f, s, 0xFFFFFF, light);
                box(vc, ps, 8 + half - 1.6f, 11f, 7.3f, 8 + half, 12.5f, 8.7f, s, 0xFFFFFF, light);
                box(vc, ps, 6.8f, 11.8f, 6.8f, 9.2f, 13.5f + th, 9.2f, s, 0xFFFFFF, light);
                return new float[]{8f, 13.4f, 6f, 2f};
            }
            case AXE -> {
                float h = shape == 2 ? 7f : 6f;
                box(vc, ps, 8.8f, 15.5f - h, 7.4f, 13.5f, 15.5f, 8.6f, s, 0xFFFFFF, light);
                if (shape == 1) box(vc, ps, 12f, 15.5f - h - 2f, 7.5f, 13.5f, 15.5f - h, 8.5f, s, 0xFFFFFF, light);
                if (shape == 2) box(vc, ps, 2.5f, 15.5f - h + 1, 7.4f, 7.2f, 15.5f, 8.6f, s, 0xFFFFFF, light);
                box(vc, ps, 6.8f, 11.5f, 6.8f, 9.2f, 15.5f, 9.2f, s, 0xFFFFFF, light);
                return new float[]{11f, 12.5f, 4f, 4f};
            }
            case SHOVEL -> {
                float w = shape == 2 ? 3.5f : shape == 1 ? 2.2f : 3f;
                box(vc, ps, 8 - w, 12f, 7.5f, 8 + w, 17.5f, 8.5f, s, 0xFFFFFF, light);
                if (shape == 1) box(vc, ps, 7f, 17.5f, 7.5f, 9f, 18.5f, 8.5f, s, 0xFFFFFF, light);
                return new float[]{8f, 14.8f, w * 2 - 1, 4f};
            }
            case HOE -> {
                box(vc, ps, 4f, 12.5f, 7.3f, 10.5f, 14f, 8.7f, s, 0xFFFFFF, light);
                float d = shape == 2 ? 5f : shape == 1 ? 3f : 4f;
                box(vc, ps, 4f, 12.5f - d, 7.4f, 5.8f, 12.5f, 8.6f, s, 0xFFFFFF, light);
                return new float[]{7.5f, 13.2f, 5f, 1.4f};
            }
            default -> {
                float w = shape == 2 ? 1.6f : shape == 1 ? 0.9f : 1.2f;
                box(vc, ps, 4f, 5f, 7f, 12f, 6.2f, 9f, s, 0xFFFFFF, light);
                box(vc, ps, 8 - w, 6.2f, 7.5f, 8 + w, 17.5f, 8.5f, s, 0xFFFFFF, light);
                box(vc, ps, 8 - w * 0.6f, 17.5f, 7.6f, 8 + w * 0.6f, 18.6f, 8.4f, s, 0xFFFFFF, light);
                return new float[]{8f, 11.5f, w * 2, 8f};
            }
        }
    }

    static TextureAtlasSprite fitting(String f) {
        return switch (f) {
            case "gold" -> mc("block/gold_block");
            case "copper" -> mc("block/copper_block");
            case "brass" -> sp(com.realcraft.RealCraft.id("block/brass_block"));
            default -> mc("block/iron_block");
        };
    }

    static TextureAtlasSprite binding(String b) { return b.equals("gold") ? mc("block/gold_block") : mc("block/white_wool"); }

    static int bindingColor(String b) {
        return switch (b) {
            case "leather" -> 0x8A5228;
            case "cordage" -> 0xC4A870;
            case "gold" -> 0xFFFFFF;
            default -> 0xEDEDED;
        };
    }

    static TextureAtlasSprite gem(String g) {
        return switch (g) {
            case "diamond" -> mc("block/diamond_block");
            case "emerald" -> mc("block/emerald_block");
            case "amethyst" -> mc("block/amethyst_block");
            case "lapis" -> mc("block/lapis_block");
            default -> mc("block/quartz_block_side");
        };
    }
}
