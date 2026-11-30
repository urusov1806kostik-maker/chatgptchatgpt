package com.realcraft.registry;

import com.realcraft.RealCraft;
import com.realcraft.accessory.Accessories;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTER = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RealCraft.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Accessories>> ACCESSORIES = REGISTER.register("accessories",
            () -> AttachmentType.builder((java.util.function.Supplier<Accessories>) Accessories::new).serialize(Accessories.CODEC).copyOnDeath().build());

    private ModAttachments() {}
}
