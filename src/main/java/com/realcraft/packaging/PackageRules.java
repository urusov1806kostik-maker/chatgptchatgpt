package com.realcraft.packaging;

import com.realcraft.registry.ModComponents;
import com.realcraft.station.Heat;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

/** Global rules for what may go into any package: nothing hot, and no containers that hold something (no infinite nesting). */
public final class PackageRules {
    private PackageRules() {}

    public static boolean allowedInside(ItemStack s) {
        if (Heat.isHot(s)) return false;
        return !holdsSomething(s);
    }

    /** Any item that carries other items: a filled or closed package, shulker box, bundle, pouch… */
    public static boolean holdsSomething(ItemStack s) {
        ItemContainerContents c = s.get(DataComponents.CONTAINER);
        if (c != null && c.nonEmptyStream().findAny().isPresent()) return true;
        BundleContents b = s.get(DataComponents.BUNDLE_CONTENTS);
        if (b != null && !b.isEmpty()) return true;
        if (s.has(ModComponents.POUCH.get())) {
            var p = s.get(ModComponents.POUCH.get());
            if (p != null && p.nonEmptyStream().findAny().isPresent()) return true;
        }
        PackageInfo i = s.get(ModComponents.PACKAGE.get());
        return i != null && i.closed();
    }

    public static boolean isHeavyPackage(ItemStack s) {
        return s.getItem() instanceof PackageItem p && p.type.heavy;
    }

    /** Heavy packages with something inside are carried with both hands and slow you down. */
    public static boolean isHeavyLoad(ItemStack s) {
        if (!(s.getItem() instanceof PackageItem p) || !p.type.heavy) return false;
        ItemContainerContents c = s.get(DataComponents.CONTAINER);
        return c != null && c.nonEmptyStream().findAny().isPresent();
    }
}
