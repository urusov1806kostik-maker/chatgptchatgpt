package com.realcraft.registry;

import com.realcraft.RealCraft;
import com.realcraft.station.StationType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RealCraft.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTER.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.realcraft"))
            .icon(() -> new ItemStack(ModItems.STATIONS.get(StationType.SMITHING_ANVIL).get()))
            .displayItems((params, out) -> ModItems.ALL.forEach(i -> out.accept(i.get())))
            .build());

    private ModCreativeTabs() {}
}
