package com.realcraft.client;

import com.realcraft.RealCraft;
import com.realcraft.item.RealToolItem;
import com.realcraft.item.TongsItem;
import com.realcraft.registry.*;
import com.realcraft.station.Heat;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = RealCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ModBlockEntities.STATION.get(), StationRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.PACKAGE.get(), PackageRenderer.Block::new);
        e.registerBlockEntityRenderer(ModBlockEntities.TRIP_HAMMER.get(), TripHammerRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.SMELTER.get(), SmelterRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.FAUCET.get(), FaucetRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.KINETIC.get(), KineticRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.CRANK.get(), KineticRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.WATER_WHEEL.get(), KineticRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.WINDMILL.get(), KineticRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.MACHINE.get(), ExpansionRenderers.Machine::new);
        e.registerBlockEntityRenderer(ModBlockEntities.CONVEYOR.get(), ExpansionRenderers.Conveyor::new);
        e.registerBlockEntityRenderer(ModBlockEntities.CRUCIBLE.get(), ExpansionRenderers.Crucible::new);
        e.registerBlockEntityRenderer(ModBlockEntities.JUG.get(), ExpansionRenderers.Jug::new);
        e.registerBlockEntityRenderer(ModBlockEntities.SHARPENING_WHEEL.get(), ExpansionRenderers.Wheel::new);
        e.registerBlockEntityRenderer(ModBlockEntities.STORAGE.get(), ExpansionRenderers.Storage::new);
        e.registerBlockEntityRenderer(ModBlockEntities.CONSTRUCTION.get(), ExpansionRenderers.Construction::new);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.SPARK.get(), RCParticles.SparkProvider::new);
        e.registerSpriteSet(ModParticles.EMBER.get(), RCParticles.EmberProvider::new);
        e.registerSpriteSet(ModParticles.STEAM.get(), RCParticles.SteamProvider::new);
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional e) {
        e.register(StationRenderer.WHEEL_HEAD);
        e.register(StationRenderer.MILL_RUNNER);
        e.register(StationRenderer.SAW_BLADE);
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent e) {
        for (var d : ModItems.ALL) {
            if (d.get() instanceof RealToolItem t) e.registerItem(new ToolAnimations(t.kind), t);
        }
        e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() { return CustomToolRenderer.INSTANCE; }
        }, ModItems.CUSTOM_PICKAXE.get(), ModItems.CUSTOM_AXE.get(), ModItems.CUSTOM_SHOVEL.get(), ModItems.CUSTOM_HOE.get(), ModItems.CUSTOM_SWORD.get());
        e.registerItem(new PourAnimation(), ModItems.CLAY_JUG.get(), ModItems.LADLE.get());
        e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            private PackageRenderer.Item renderer;
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new PackageRenderer.Item(net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                        net.minecraft.client.Minecraft.getInstance().getEntityModels());
                return renderer;
            }
            @Override public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(net.minecraft.world.entity.LivingEntity en, net.minecraft.world.InteractionHand hand, net.minecraft.world.item.ItemStack st) {
                return com.realcraft.packaging.PackageRules.isHeavyLoad(st) ? net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD : null;
            }
        }, ModItems.PACKAGES.values().stream().map(d -> (Item) d.get()).toArray(Item[]::new));
    }

    @SubscribeEvent
    public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) {
        e.register(ModMenus.POUCH.get(), PouchScreen::new);
        e.register(ModMenus.ACCESSORIES.get(), AccessoriesScreen::new);
    }

    @SubscribeEvent
    public static void keys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent e) {
        e.register(ClientKeys.ACCESSORIES);
        e.register(ClientKeys.RADIAL);
        e.register(ClientKeys.HOLD);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (var skin : e.getSkins()) {
            var r = e.getSkin(skin);
            if (r instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer pr) { pr.addLayer(new AccessoryLayer(pr)); pr.addLayer(new CarryLayer(pr)); }
        }
    }

    @SubscribeEvent
    public static void tooltips(net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent e) {
        e.register(EngravingTooltip.class, EngravingTooltip.Client::new);
    }

    @SubscribeEvent
    public static void blockColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block e) {
        e.register((st, level, pos, tint) -> com.realcraft.paint.PaintBlocks.tint(st.getValue(com.realcraft.paint.PaintBlocks.COLOR), st.getValue(com.realcraft.paint.PaintBlocks.COVERAGE)),
                ModBlocks.PAINTED_PLANKS.get(), ModBlocks.PAINTED_DOOR.get());
        e.register((st, level, pos, tint) -> !st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACHED) ? 0xFFFFFF
                : com.realcraft.paint.PaintBlocks.tint(0xE8DCCB, st.getValue(com.realcraft.paint.PaintBlocks.COLOR), st.getValue(com.realcraft.paint.PaintBlocks.COVERAGE)), ModBlocks.CERAMIC_VASE.get());
        e.register((st, level, pos, tint) -> {
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof com.realcraft.storage.StorageBlockEntity be && be.paintColor() >= 0)
                return com.realcraft.paint.PaintBlocks.tint(net.minecraft.world.item.DyeColor.byId(be.paintColor()), be.paintCoverage());
            return 0xFFFFFF;
        }, ModBlocks.STORAGE.values().stream().map(d -> (net.minecraft.world.level.block.Block) d.get()).toArray(net.minecraft.world.level.block.Block[]::new));
    }

    @SubscribeEvent
    public static void itemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item e) {
        e.register((s, tint) -> tint == 0 && s.has(com.realcraft.registry.ModComponents.HEAT.get()) ? 0xFF000000 | Heat.tint(Heat.get(s)) : -1,
                heatTinted().toArray(Item[]::new));
        e.register((s, tint) -> tint == 1 ? 0xFF000000 | com.realcraft.item.PaintPotItem.color(s).getTextureDiffuseColor() : -1, ModItems.PAINT_POT.get());
        e.register((s, tint) -> tint == 0 ? 0xFF000000 | com.realcraft.packaging.GiftPaperItem.color(s).getTextureDiffuseColor() : -1, ModItems.GIFT_PAPER.get());
        e.register((s, tint) -> tint == 1 ? 0xFF000000 | com.realcraft.liquid.Liquids.get(s).color() : -1, ModItems.CLAY_JUG.get());
        e.register((s, tint) -> tint == 1 ? 0xFF000000 | com.realcraft.liquid.LadleItem.color(s) : -1, ModItems.LADLE.get());
        e.register((s, tint) -> tint == 0 ? 0xFF000000 | s.getOrDefault(net.minecraft.core.component.DataComponents.DYED_COLOR,
                new net.minecraft.world.item.component.DyedItemColor(0xFFFFFF, false)).rgb() : -1, ModItems.TOOL_HANDLE.get(), ModItems.CLOTH.get(), ModItems.LEATHER_STRIP.get());
        e.register((s, tint) -> {
            var bs = s.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
            var c = bs == null ? null : bs.get(com.realcraft.paint.PaintBlocks.COLOR);
            return 0xFF000000 | (c == null ? 0xC9A26B : com.realcraft.paint.PaintBlocks.tint(c, 3));
        }, ModItems.PAINTED_PLANKS.get(), ModItems.PAINTED_DOOR.get());
        e.register((s, tint) -> tint == 1 ? 0xFF000000 | com.realcraft.jewelry.JewelryItem.gemColor(com.realcraft.jewelry.JewelryItem.gem(s)) : -1,
                ModItems.JEWELRY.values().stream().map(d -> (net.minecraft.world.level.ItemLike) d.get()).toArray(net.minecraft.world.level.ItemLike[]::new));
    }

    @SubscribeEvent
    public static void recipeBook(net.neoforged.neoforge.client.event.RegisterRecipeBookCategoriesEvent e) {
        e.registerRecipeCategoryFinder(ModRecipes.WORKING.get(), r -> net.minecraft.client.RecipeBookCategories.UNKNOWN);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            ItemProperties.register(ModItems.SMITHING_TONGS.get(), RealCraft.id("loaded"), (stack, level, entity, seed) -> {
                var held = TongsItem.getHeld(stack);
                if (held.isEmpty()) return 0f;
                return Heat.get(held) >= Heat.GLOWING ? 1f : 0.5f;
            });
            Item[] glowing = {Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, ModItems.IRON_PLATE.get(), ModItems.GOLD_PLATE.get(),
                    ModItems.IRON_SHEARS_BLADE.get(), ModItems.MOLTEN_GLASS.get()};
            for (Item i : glowing) registerHot(i);
            ItemProperties.register(ModItems.CLAY_JUG.get(), RealCraft.id("fill"), (st, l, en, sd) -> com.realcraft.liquid.Liquids.get(st).amount() / 1000f);
            ItemProperties.register(ModItems.LADLE.get(), RealCraft.id("fill"), (st, l, en, sd) -> com.realcraft.liquid.Liquids.get(st).amount() / 300f);
            for (String a : ModItems.ALLOYS) registerHot(ModItems.byName(a + "_ingot"));
            for (String m : new String[]{"iron", "gold", "bronze", "steel", "hardened_steel"}) for (String p : ModItems.PARTS) {
                ModItems.ITEMS.getEntries().stream().filter(h -> h.getId().getPath().equals(m + "_" + p)).findFirst().ifPresent(h -> registerHot(h.get()));
            }
        });
    }

    private static void registerHot(Item item) {
        ItemProperties.register(item, RealCraft.id("hot"), (stack, level, entity, seed) -> Heat.get(stack) >= Heat.GLOWING ? 1f : 0f);
    }

    /** Metals whose colour follows their temperature: warm reddish → dark red → bright orange → yellow-white. */
    public static java.util.List<Item> heatTinted() {
        java.util.List<Item> l = new java.util.ArrayList<>(java.util.List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.NETHERITE_INGOT,
                Items.IRON_NUGGET, Items.GOLD_NUGGET, ModItems.IRON_PLATE.get(), ModItems.GOLD_PLATE.get(), ModItems.IRON_SHEARS_BLADE.get()));
        for (String a : ModItems.ALLOYS) l.add(ModItems.byName(a + "_ingot"));
        for (String m : new String[]{"iron", "gold", "bronze", "steel", "hardened_steel"}) for (String p : ModItems.PARTS) l.add(ModItems.byName(m + "_" + p));
        return l;
    }
}
