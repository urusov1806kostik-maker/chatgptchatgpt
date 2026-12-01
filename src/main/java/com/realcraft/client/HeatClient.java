package com.realcraft.client;

import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.casting.SmelterBlockEntity;
import com.realcraft.heat.ThermometerItem;
import com.realcraft.item.TongsItem;
import com.realcraft.liquid.CrucibleBlockEntity;
import com.realcraft.registry.ModComponents;
import com.realcraft.registry.ModParticles;
import com.realcraft.station.Heat;
import com.realcraft.station.StationBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

/** Client clock for lazy temperatures, smoke and sparks from hot metal held by players, and the thermometer readout. */
@EventBusSubscriber(modid = RealCraft.MODID, value = Dist.CLIENT)
public final class HeatClient {
    private HeatClient() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        Heat.clientClock(mc.level == null ? 0 : mc.level.getGameTime());
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (RCConfig.HEAT_PARTICLES.get() && RCConfig.EXTRA_RENDERING.get()) for (Player p : mc.level.players()) handParticles(mc, p);
        if (mc.level.getGameTime() % 4 == 0 && holdingThermometer(mc.player)) {
            Component c = reading(mc, false);
            if (c != null) mc.gui.setOverlayMessage(c, false);
        }
    }

    static boolean holdingThermometer(Player p) {
        return p.getMainHandItem().getItem() instanceof ThermometerItem || p.getOffhandItem().getItem() instanceof ThermometerItem;
    }

    /** Hot metal in a player's hands (or tongs) smokes, and sparks when it glows. */
    private static void handParticles(Minecraft mc, Player p) {
        if (p.tickCount % 3 != 0 || p.distanceToSqr(mc.player) > 48 * 48) return;
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            ItemStack s = p.getItemInHand(hand);
            if (s.getItem() instanceof TongsItem) s = TongsItem.getHeld(s);
            if (s.isEmpty() || !s.has(ModComponents.HEAT.get())) continue;
            int h = Heat.get(s);
            if (h < Heat.HOT) continue;
            boolean right = (hand == net.minecraft.world.InteractionHand.MAIN_HAND) == (p.getMainArm() == HumanoidArm.RIGHT);
            float yaw = p.yBodyRot * ((float) Math.PI / 180f);
            double side = right ? -0.38 : 0.38;
            Vec3 at = p.position().add(Math.cos(yaw) * side - Math.sin(yaw) * 0.45, p.getBbHeight() * 0.55, Math.sin(yaw) * side + Math.cos(yaw) * 0.45);
            var r = mc.level.random;
            mc.level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, (r.nextDouble() - 0.5) * 0.01, 0.03, (r.nextDouble() - 0.5) * 0.01);
            if (h >= Heat.GLOWING && r.nextInt(4) == 0)
                mc.level.addParticle(ModParticles.SPARK.get(), at.x, at.y, at.z, (r.nextDouble() - 0.5) * 0.12, 0.08, (r.nextDouble() - 0.5) * 0.12);
            if (p.isInWaterOrRain() && r.nextInt(2) == 0)
                mc.level.addParticle(ModParticles.STEAM.get(), at.x, at.y + 0.1, at.z, 0, 0.04, 0);
        }
    }

    public static void measureToChat() {
        Minecraft mc = Minecraft.getInstance();
        Component c = reading(mc, true);
        if (c != null) mc.player.displayClientMessage(c, false);
    }

    private static MutableComponent deg(int t) {
        return Component.literal(t + "°C").withStyle(Style.EMPTY.withColor(Heat.stage(t).color));
    }

    /** What the thermometer shows for the block looked at (plus, in detail mode, the item in the other hand and the surroundings). */
    @Nullable
    static Component reading(Minecraft mc, boolean detail) {
        MutableComponent out = null;
        if (mc.hitResult instanceof BlockHitResult bh && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bh.getBlockPos();
            BlockState st = mc.level.getBlockState(pos);
            var be = mc.level.getBlockEntity(pos);
            Integer t = null;
            ItemStack hottest = ItemStack.EMPTY;
            if (be instanceof StationBlockEntity sb) {
                t = sb.getTemperature();
                for (ItemStack s : sb.nonEmptyStacks()) if (Heat.get(s) > Heat.get(hottest)) hottest = s;
                if (Heat.get(sb.getOutput()) > Heat.get(hottest)) hottest = sb.getOutput();
            } else if (be instanceof SmelterBlockEntity sm) t = sm.getTemperature();
            else if (be instanceof CrucibleBlockEntity cr) t = cr.getTemperature();
            else if (st.getBlock() instanceof AbstractFurnaceBlock && st.getValue(BlockStateProperties.LIT))
                t = st.is(Blocks.BLAST_FURNACE) ? 1200 : st.is(Blocks.SMOKER) ? 250 : 800;
            else if (st.getBlock() instanceof CampfireBlock && st.getValue(BlockStateProperties.LIT)) t = st.is(Blocks.SOUL_CAMPFIRE) ? 500 : 650;
            else if (st.is(Blocks.LAVA) || st.is(Blocks.LAVA_CAULDRON)) t = 1150;
            else if (st.getBlock() instanceof BaseFireBlock) t = 800;
            else if (st.is(Blocks.MAGMA_BLOCK)) t = 600;
            else if (st.is(net.minecraft.tags.BlockTags.ICE) || st.is(Blocks.SNOW_BLOCK) || st.is(Blocks.SNOW) || st.is(Blocks.POWDER_SNOW)) t = -5;
            else if (st.is(Blocks.WATER) || st.is(Blocks.WATER_CAULDRON)) t = 12;
            if (t != null) {
                out = Component.translatable("thermometer.realcraft.block", st.getBlock().getName(), deg(t));
                if (!hottest.isEmpty() && hottest.has(ModComponents.HEAT.get()))
                    out.append(Component.translatable("thermometer.realcraft.piece", hottest.getHoverName(), deg(Heat.get(hottest)),
                            Component.translatable(Heat.stage(Heat.get(hottest)).key())));
            }
        }
        ItemStack off = mc.player.getOffhandItem();
        if (off.getItem() instanceof ThermometerItem) off = mc.player.getMainHandItem();
        if (off.getItem() instanceof TongsItem) off = TongsItem.getHeld(off);
        if (off.has(ModComponents.HEAT.get())) {
            MutableComponent h = Component.translatable("thermometer.realcraft.hand", off.getHoverName(), deg(Heat.get(off)));
            out = out == null ? h : out.append("  ").append(h);
        }
        if (detail || out == null) {
            BlockPos p = mc.player.blockPosition();
            float bt = mc.level.getBiome(p).value().getBaseTemperature();
            int air = Math.round(Math.max(-20, Math.min(45, bt * 25)));
            float k = Heat.envRate(mc.level, p, mc.player.isInWater()) / Heat.RATE_INDOOR;
            MutableComponent env = Component.translatable("thermometer.realcraft.air", deg(air), String.format(java.util.Locale.ROOT, "%.1f", k));
            out = out == null ? env : out.append("  ").append(env);
        }
        return out;
    }
}
