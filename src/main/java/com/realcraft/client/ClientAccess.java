package com.realcraft.client;

import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/** Client-only entry points called from common code behind isClientSide checks. */
public final class ClientAccess {
    private ClientAccess() {}

    public static void openBlueprintSign(net.minecraft.world.InteractionHand hand) {
        Minecraft.getInstance().setScreen(new BlueprintSignScreen(hand));
    }

    public static void openEngraving(net.minecraft.core.BlockPos pos) {
        Minecraft.getInstance().setScreen(new EngravingScreen(pos));
    }

    public static void openPackageLabel(net.minecraft.core.BlockPos pos) {
        Minecraft.getInstance().setScreen(new PackageLabelScreen(pos));
    }

    public static void openBook(@Nullable String search) {
        Minecraft.getInstance().setScreen(new CraftsmansBookScreen(search));
    }
}
