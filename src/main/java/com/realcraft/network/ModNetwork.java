package com.realcraft.network;

import com.realcraft.RCConfig;
import com.realcraft.accessory.Accessories;
import com.realcraft.accessory.AccessoriesMenu;
import com.realcraft.data.Blueprint;
import com.realcraft.registry.ModAttachments;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModItems;
import com.realcraft.station.StationBlockEntity;
import com.realcraft.station.StationType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(SyncAccessoriesPayload.TYPE, SyncAccessoriesPayload.CODEC, ModNetwork::onSync);
        r.playToServer(Payloads.OpenAccessories.TYPE, Payloads.OpenAccessories.CODEC, (p, c) -> c.enqueueWork(() -> openAccessories(c)));
        r.playToServer(Payloads.SelectBeltTool.TYPE, Payloads.SelectBeltTool.CODEC, (p, c) -> c.enqueueWork(() -> selectTool((ServerPlayer) c.player(), p.slot())));
        r.playToServer(Payloads.HoldStation.TYPE, Payloads.HoldStation.CODEC, (p, c) -> c.enqueueWork(() -> hold((ServerPlayer) c.player(), p)));
        r.playToServer(Payloads.Engrave.TYPE, Payloads.Engrave.CODEC, (p, c) -> c.enqueueWork(() -> engrave((ServerPlayer) c.player(), p)));
        r.playToServer(com.realcraft.packaging.PackagePayloads.Label.TYPE, com.realcraft.packaging.PackagePayloads.Label.CODEC, com.realcraft.packaging.PackageEvents::onLabel);
        r.playToClient(com.realcraft.packaging.PackagePayloads.Cargo.TYPE, com.realcraft.packaging.PackagePayloads.Cargo.CODEC,
                (p, c) -> c.enqueueWork(() -> com.realcraft.client.CargoClient.set(p.entityId(), p.stack())));
        r.playToServer(Payloads.MinigameStroke.TYPE, Payloads.MinigameStroke.CODEC, (p, c) -> c.enqueueWork(() -> minigame((ServerPlayer) c.player(), p)));
        r.playToServer(Payloads.SignBlueprint.TYPE, Payloads.SignBlueprint.CODEC, (p, c) -> c.enqueueWork(() -> sign((ServerPlayer) c.player(), p)));
    }

    static void onSync(SyncAccessoriesPayload p, IPayloadContext c) {
        c.enqueueWork(() -> {
            Entity e = c.player().level().getEntity(p.entityId());
            if (e instanceof Player pl) pl.setData(ModAttachments.ACCESSORIES.get(), new Accessories(p.items()));
        });
    }

    static void openAccessories(IPayloadContext c) {
        if (!RCConfig.BELT.get() && !RCConfig.JEWELRY.get()) return;
        ServerPlayer p = (ServerPlayer) c.player();
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new AccessoriesMenu(id, inv), Component.translatable("gui.realcraft.accessories")));
    }

    /** Swap the main-hand item with a tool hanging on the belt. */
    public static void selectTool(ServerPlayer p, int slot) {
        if (!RCConfig.BELT.get() || slot < 0 || slot >= Accessories.TOOLS) return;
        Accessories a = Accessories.get(p);
        if (!a.hasBelt()) return;
        int idx = Accessories.TOOL0 + slot;
        ItemStack hand = p.getMainHandItem();
        if (!Accessories.allowed(idx, hand)) {
            p.displayClientMessage(Component.translatable("message.realcraft.belt_not_tool"), true);
            return;
        }
        ItemStack fromBelt = a.get(idx);
        a.set(idx, hand.copy());
        p.setItemInHand(InteractionHand.MAIN_HAND, fromBelt.copy());
        p.playNotifySound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.3f);
        Accessories.changed(p);
    }

    static void hold(ServerPlayer p, Payloads.HoldStation h) {
        if (p.distanceToSqr(h.pos().getCenter()) > 36) return;
        if (p.level().getBlockEntity(h.pos()) instanceof StationBlockEntity be && !be.nonEmptyStacks().isEmpty()) be.addHelper(p);
    }

    static void engrave(ServerPlayer p, Payloads.Engrave e) {
        if (!RCConfig.ENGRAVING.get() || p.distanceToSqr(e.pos().getCenter()) > 36) return;
        if (!p.getMainHandItem().is(ModItems.ENGRAVER.get())) return;
        if (p.level().getBlockEntity(e.pos()) instanceof StationBlockEntity be && be.type == StationType.JEWELER_TABLE && be.nonEmptyStacks().size() == 1) {
            var d = e.design().sanitized();
            if (!d.isBlank()) be.setPendingEngraving(d);
        }
    }

    static void minigame(ServerPlayer p, Payloads.MinigameStroke m) {
        if (!RCConfig.MINIGAMES.get() || p.distanceToSqr(m.pos().getCenter()) > 36) return;
        if (!(p.level().getBlockEntity(m.pos()) instanceof com.realcraft.station.StationBlockEntity be)) return;
        float acc = Float.isFinite(m.accuracy()) ? m.accuracy() : 0f;
        be.applyMinigameStroke(p, p.getMainHandItem(), acc);
    }

    static void sign(ServerPlayer p, Payloads.SignBlueprint s) {
        ItemStack st = p.getItemInHand(s.hand());
        Blueprint bp = st.get(ModComponents.BLUEPRINT.get());
        if (bp == null || !bp.author().isEmpty()) return;
        String title = s.title().replaceAll("[\\p{Cntrl}§]", "").trim();
        if (title.length() > 32) title = title.substring(0, 32);
        st.set(ModComponents.BLUEPRINT.get(), new Blueprint(bp.recipe(), bp.station(), title.isEmpty() ? bp.title() : title, p.getGameProfile().getName()));
    }
}
