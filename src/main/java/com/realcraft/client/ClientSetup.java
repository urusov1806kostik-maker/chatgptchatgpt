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
        e.registerBlockEntityRenderer(ModBlockEntities.TRIP_HAMMER.get(), TripHammerRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.SMELTER.get(), SmelterRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.FAUCET.get(), FaucetRenderer::new);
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
                return Heat.get(held) >= 400 ? 1f : 0.5f;
            });
            Item[] glowing = {Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, ModItems.IRON_PLATE.get(), ModItems.GOLD_PLATE.get(),
                    ModItems.IRON_SHEARS_BLADE.get(), ModItems.MOLTEN_GLASS.get()};
            for (Item i : glowing) registerHot(i);
            for (String m : new String[]{"iron", "gold"}) for (String p : ModItems.PARTS) {
                ModItems.ITEMS.getEntries().stream().filter(h -> h.getId().getPath().equals(m + "_" + p)).findFirst().ifPresent(h -> registerHot(h.get()));
            }
        });
    }

    private static void registerHot(Item item) {
        ItemProperties.register(item, RealCraft.id("hot"), (stack, level, entity, seed) -> Heat.get(stack) >= 400 ? 1f : 0f);
    }
}
