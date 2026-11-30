package com.realcraft.heat;

import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.item.TongsItem;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModParticles;
import com.realcraft.registry.ModSounds;
import com.realcraft.station.Heat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Server side of the temperature system. Temperatures are evaluated lazily from the game clock; these handlers only
 * tell items what surroundings they are in (a few times a second, and only for items that are actually hot), burn
 * bare hands and make hot items in the world smoke, spark and hiss in water.
 */
@EventBusSubscriber(modid = RealCraft.MODID)
public final class HeatEvents {
    private HeatEvents() {}

    @SubscribeEvent
    public static void clock(ServerTickEvent.Pre e) {
        Heat.serverClock(e.getServer().overworld().getGameTime());
    }

    // ---------------------------------------------------------------- players: surroundings + burns

    @SubscribeEvent
    public static void player(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (p.level().isClientSide || p.tickCount % 10 != 0) return;
        boolean tongs = com.realcraft.event.CommonEvents.holdsTongs(p);
        boolean refresh = p.tickCount % 20 == 0;
        float rate = -1;
        int hottest = Heat.AMBIENT;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            if (s.getItem() instanceof TongsItem) {
                ItemStack h = TongsItem.getHeld(s);
                if (!h.isEmpty() && h.has(ModComponents.HEAT.get()) && refresh) {
                    if (rate < 0) rate = Heat.envRate(p.level(), p.blockPosition(), p.isInWater());
                    if (Heat.setRate(h, rate)) TongsItem.setHeld(s, h);
                }
                continue;
            }
            if (!s.has(ModComponents.HEAT.get())) continue;
            if (refresh) {
                if (rate < 0) rate = Heat.envRate(p.level(), p.blockPosition(), p.isInWater());
                Heat.setRate(s, rate);
                if (!s.has(ModComponents.HEAT.get())) continue;
            }
            hottest = Math.max(hottest, Heat.get(s));
        }
        if (hottest >= Heat.HOT && !tongs && RCConfig.HOT_ITEMS_BURN.get() && !p.isCreative() && !p.isInWater()) {
            float dmg = hottest >= Heat.WHITE_HOT ? 3f : hottest >= 800 ? 2f : 1f;
            p.hurt(p.level().damageSources().hotFloor(), dmg);
            p.displayClientMessage(Component.translatable("message.realcraft.burning"), true);
        }
    }

    // ---------------------------------------------------------------- dipping hot metal into a water cauldron

    @SubscribeEvent
    public static void dip(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        var level = e.getLevel();
        var st = level.getBlockState(e.getPos());
        if (!st.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)) return;
        ItemStack held = e.getItemStack();
        boolean tongs = held.getItem() instanceof TongsItem;
        ItemStack hot = tongs ? TongsItem.getHeld(held) : held;
        if (hot.isEmpty() || Heat.get(hot) < 100) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        int h = Heat.get(hot);
        Heat.set(hot, Math.max(Heat.AMBIENT, h - 700));
        Heat.setRate(hot, Heat.RATE_WATER);
        Heat.normalize(hot);
        if (tongs) TongsItem.setHeld(held, hot);
        ServerLevel l = (ServerLevel) level;
        var c = e.getPos().getCenter();
        l.sendParticles(ModParticles.STEAM.get(), c.x, c.y + 0.5, c.z, 14, 0.2, 0.1, 0.2, 0.04);
        l.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 0.45, c.z, 8, 0.2, 0.02, 0.2, 0.1);
        l.playSound(null, e.getPos(), ModSounds.get("quench"), SoundSource.BLOCKS, 0.9f, 0.9f + l.random.nextFloat() * 0.2f);
        if (h > 600 && l.random.nextInt(3) == 0) net.minecraft.world.level.block.LayeredCauldronBlock.lowerFillLevel(st, l, e.getPos());
    }

    // ---------------------------------------------------------------- dropped items: water quench, smoke, sparks

    @SubscribeEvent
    public static void itemEntity(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof ItemEntity ie) || ie.level().isClientSide || (ie.tickCount + ie.getId()) % 10 != 0) return;
        ItemStack s = ie.getItem();
        if (!s.has(ModComponents.HEAT.get())) return;
        ServerLevel l = (ServerLevel) ie.level();
        boolean wet = ie.isInWater();
        int before = Heat.get(s);
        ItemStack copy = s.copy();
        if (Heat.setRate(copy, Heat.envRate(l, ie.blockPosition(), wet))) ie.setItem(copy);
        if (!RCConfig.HEAT_PARTICLES.get()) return;
        double x = ie.getX(), y = ie.getY() + 0.15, z = ie.getZ();
        if (wet && before > 100) {
            l.sendParticles(ModParticles.STEAM.get(), x, y + 0.3, z, 4, 0.12, 0.05, 0.12, 0.03);
            l.sendParticles(ParticleTypes.BUBBLE, x, y, z, 3, 0.1, 0.05, 0.1, 0.05);
            if ((ie.tickCount / 10) % 2 == 0) l.playSound(null, ie.blockPosition(), ModSounds.get("quench"), SoundSource.BLOCKS, 0.5f, 1.1f + l.random.nextFloat() * 0.2f);
        } else if (before >= Heat.HOT) {
            l.sendParticles(ParticleTypes.SMOKE, x, y + 0.1, z, 1 + before / 500, 0.06, 0.02, 0.06, 0.01);
            if (before >= Heat.GLOWING && l.random.nextInt(3) == 0)
                l.sendParticles(ModParticles.SPARK.get(), x, y, z, 2, 0.05, 0.02, 0.05, 0.08);
            if (before >= 600 && l.isRainingAt(ie.blockPosition().above()))
                l.sendParticles(ModParticles.STEAM.get(), x, y + 0.2, z, 2, 0.1, 0.05, 0.1, 0.02);
        }
        if (before >= Heat.GLOWING && l.getBlockState(ie.blockPosition()).is(net.minecraft.world.level.block.Blocks.SNOW))
            l.removeBlock(ie.blockPosition(), false);   // glowing metal melts the snow it lies in
        if (wet && before > 100 && Heat.get(ie.getItem()) <= Heat.AMBIENT + 1)
            l.playSound(null, ie.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.4f);
    }
}
