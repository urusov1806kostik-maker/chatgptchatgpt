package com.realcraft;

import com.realcraft.registry.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/**
 * RealCraft — Physical Crafting.
 * Replaces grid crafting with physical, in-world crafting on work stations.
 */
@Mod(RealCraft.MODID)
public class RealCraft {
    public static final String MODID = "realcraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RealCraft(IEventBus modBus, ModContainer container) {
        ModComponents.REGISTER.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.REGISTER.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModSounds.REGISTER.register(modBus);
        ModParticles.REGISTER.register(modBus);
        ModCreativeTabs.REGISTER.register(modBus);
        ModLoot.REGISTER.register(modBus);
        ModMenus.REGISTER.register(modBus);
        ModAttachments.REGISTER.register(modBus);
        modBus.addListener(ModCapabilities::register);
        modBus.addListener(com.realcraft.network.ModNetwork::register);
        container.registerConfig(ModConfig.Type.COMMON, RCConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
