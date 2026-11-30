package com.realcraft.jewelry;

import com.realcraft.RCConfig;
import com.realcraft.accessory.Accessories;
import com.realcraft.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Set;

/** Rings, bracelets, amulets, medallions, crowns, chains and brooches. The set gem decides the bonus. */
public class JewelryItem extends Item {
    public enum Kind {
        RING(1f, Set.of(Accessories.RING1, Accessories.RING2)), BRACELET(1f, Set.of(Accessories.BRACELET)),
        AMULET(1.5f, Set.of(Accessories.NECK)), MEDALLION(1f, Set.of(Accessories.NECK)), CROWN(2f, Set.of(Accessories.CROWN)),
        CHAIN(0f, Set.of(Accessories.NECK)), BROOCH(0.5f, Set.of(Accessories.BROOCH));

        public final float power;
        private final Set<Integer> slots;

        Kind(float power, Set<Integer> slots) { this.power = power; this.slots = slots; }

        public Set<Integer> slots() { return slots; }
    }

    public static final String[] GEMS = {"", "diamond", "emerald", "amethyst", "quartz", "lapis"};
    public final Kind kind;

    public JewelryItem(Properties p, Kind kind) { super(p); this.kind = kind; }

    public static String gem(ItemStack s) { return s.getOrDefault(ModComponents.VARIANT.get(), ""); }

    public static int gemColor(String gem) {
        return switch (gem) {
            case "diamond" -> 0x4CE8D8;
            case "emerald" -> 0x2CD162;
            case "amethyst" -> 0xA46CE0;
            case "quartz" -> 0xEDE6DD;
            case "lapis" -> 0x2850B0;
            default -> 0xF5CC27;
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!RCConfig.JEWELRY.get()) return InteractionResultHolder.pass(s);
        if (player instanceof ServerPlayer sp && Accessories.equip(sp, s)) player.playSound(SoundEvents.ARMOR_EQUIP_GOLD.value(), 1f, 1.2f);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack s) {
        String g = gem(s);
        if (g.isEmpty()) return super.getName(s);
        return Component.translatable("item.realcraft.jewelry.with_gem", super.getName(s), Component.translatable("gem.realcraft." + g));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
        String g = gem(s);
        if (kind.power > 0 && !g.isEmpty() && RCConfig.JEWELRY_EFFECTS.get() > 0)
            t.add(Component.translatable("tooltip.realcraft.gem_effect." + g, String.format("%.1f", JewelryEffects.amount(g) * kind.power * RCConfig.JEWELRY_EFFECTS.get()))
                    .withStyle(ChatFormatting.BLUE));
        if (kind == Kind.CROWN) t.add(Component.translatable("tooltip.realcraft.crown").withStyle(ChatFormatting.BLUE));
        if (kind == Kind.MEDALLION) t.add(Component.translatable("tooltip.realcraft.medallion").withStyle(ChatFormatting.BLUE));
        t.add(Component.translatable("tooltip.realcraft.wear").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override public boolean isFoil(ItemStack s) { return gem(s).equals("diamond") && kind == Kind.CROWN; }
}
