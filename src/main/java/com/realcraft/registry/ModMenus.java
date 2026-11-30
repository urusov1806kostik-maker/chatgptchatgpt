package com.realcraft.registry;

import com.realcraft.RealCraft;
import com.realcraft.accessory.AccessoriesMenu;
import com.realcraft.accessory.PouchMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> REGISTER = DeferredRegister.create(Registries.MENU, RealCraft.MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<PouchMenu>> POUCH = REGISTER.register("pouch", () -> IMenuTypeExtension.create(PouchMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<AccessoriesMenu>> ACCESSORIES = REGISTER.register("accessories", () -> IMenuTypeExtension.create(AccessoriesMenu::new));

    private ModMenus() {}
}
