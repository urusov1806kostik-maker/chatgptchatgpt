package com.realcraft.client;

import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/** Client-only entry points called from common code behind isClientSide checks. */
public final class ClientAccess {
    private ClientAccess() {}

    public static void openBook(@Nullable String search) {
        Minecraft.getInstance().setScreen(new CraftsmansBookScreen(search));
    }
}
