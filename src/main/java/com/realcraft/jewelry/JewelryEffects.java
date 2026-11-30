package com.realcraft.jewelry;

import com.realcraft.RCConfig;
import com.realcraft.RealCraft;
import com.realcraft.accessory.Accessories;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small, configurable attribute bonuses of worn jewellery. */
public final class JewelryEffects {
    private JewelryEffects() {}

    static final List<Holder<Attribute>> ATTRS = List.of(Attributes.ARMOR_TOUGHNESS, Attributes.LUCK, Attributes.BLOCK_BREAK_SPEED,
            Attributes.ATTACK_DAMAGE, Attributes.ATTACK_SPEED, Attributes.KNOCKBACK_RESISTANCE, Attributes.MAX_HEALTH);

    public static double amount(String gem) {
        return switch (gem) {
            case "diamond" -> 1.0;      // armour toughness
            case "emerald" -> 1.0;      // luck
            case "amethyst" -> 0.05;    // block break speed
            case "quartz" -> 0.5;       // attack damage
            case "lapis" -> 0.1;        // attack speed
            default -> 0;
        };
    }

    static Holder<Attribute> attr(String gem) {
        return switch (gem) {
            case "diamond" -> Attributes.ARMOR_TOUGHNESS;
            case "emerald" -> Attributes.LUCK;
            case "amethyst" -> Attributes.BLOCK_BREAK_SPEED;
            case "quartz" -> Attributes.ATTACK_DAMAGE;
            case "lapis" -> Attributes.ATTACK_SPEED;
            default -> null;
        };
    }

    public static void apply(ServerPlayer p) {
        Map<Holder<Attribute>, Double> sum = new LinkedHashMap<>();
        double mult = RCConfig.JEWELRY.get() ? RCConfig.JEWELRY_EFFECTS.get() : 0;
        Accessories a = Accessories.get(p);
        for (int i = Accessories.RING1; i < Accessories.SIZE; i++) {
            ItemStack s = a.get(i);
            if (!(s.getItem() instanceof JewelryItem j)) continue;
            String g = JewelryItem.gem(s);
            Holder<Attribute> at = attr(g);
            if (at != null) sum.merge(at, amount(g) * j.kind.power * mult, Double::sum);
            if (j.kind == JewelryItem.Kind.MEDALLION) sum.merge(Attributes.KNOCKBACK_RESISTANCE, 0.1 * mult, Double::sum);
            if (j.kind == JewelryItem.Kind.CROWN) sum.merge(Attributes.MAX_HEALTH, 2.0 * mult, Double::sum);
        }
        for (Holder<Attribute> at : ATTRS) {
            AttributeInstance inst = p.getAttribute(at);
            if (inst == null) continue;
            var id = RealCraft.id("jewelry_" + at.unwrapKey().map(k -> k.location().getPath()).orElse("x").replace('.', '_'));
            double v = sum.getOrDefault(at, 0.0);
            if (v == 0) inst.removeModifier(id);
            else inst.addOrUpdateTransientModifier(new AttributeModifier(id, v, AttributeModifier.Operation.ADD_VALUE));
        }
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
}
