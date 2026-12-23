package com.alfgoto.rune.gameplay.items;

import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Optional;

/**
 * The final stats of a Rune Tool: its {@link ToolSpec} overrides on top of the config defaults.
 * Speed and durability follow the Harvest Tier; Epic and Legendary tools get gold speed and
 * netherite durability whatever their tier. Slots and Capacity follow the Rarity.
 */
public record ToolStats(
        ToolKind kind,
        HarvestTier tier,
        float speed,
        int durability,
        int slots,
        int capacity,
        Optional<String> trait,
        double damage,
        double attackSpeed) {

    /** Resolves the stats of {@code item}, or empty when it is not a Rune Tool. */
    public static Optional<ToolStats> of(RuneItem item, ToolConfig config) {
        return item.toolSpec().map(spec -> resolve(item, spec, config));
    }

    private static ToolStats resolve(RuneItem item, ToolSpec spec, ToolConfig config) {
        ToolKind kind = spec.kind() != null ? spec.kind() : ToolKind.of(item.material()).orElseThrow();
        HarvestTier tier = HarvestTier.defaultFor(item.rarity()).shifted(spec.tierOffset());
        boolean epicPlus = item.rarity().ordinal() >= Rarity.EPIC.ordinal();
        float speed = spec.speed() != null
                ? spec.speed()
                : (float) (epicPlus ? config.epicSpeed() : config.speedByTier().get(tier.ordinal()));
        int durability = spec.durability() != null
                ? spec.durability()
                : (epicPlus ? config.epicDurability() : config.durabilityByTier().get(tier.ordinal()));
        int slots = spec.slots() != null ? spec.slots() : config.slotsByRarity().get(item.rarity().ordinal());
        // Capacity = base (or override) + the Trait's modifier, never below 0.
        int capacity = TraitBinding.adjustedCapacity(
                spec.capacity() != null ? spec.capacity() : config.capacityByRarity().get(item.rarity().ordinal()),
                spec.capacityModifier());
        // Shovels, hoes, axes and swords set their attack stats (docs/jobs/excavation.md, farming.md,
        // combat-archery.md); the pickaxe keeps the vanilla wooden values. Epic and Legendary hoes use the diamond attack speed.
        double damage = 0;
        double attackSpeed = 0;
        if (kind == ToolKind.SHOVEL) {
            damage = epicPlus ? config.epicShovelDamage() : config.shovelDamageByTier().get(tier.ordinal());
            attackSpeed = config.shovelAttackSpeed();
        } else if (kind == ToolKind.SWORD || kind == ToolKind.DAGGER) {
            // Sword damage follows the vanilla tiers; a dagger hits for a share of it (docs/jobs/combat-archery.md).
            double sword = epicPlus ? config.epicSwordDamage() : config.swordDamageByTier().get(tier.ordinal());
            damage = kind == ToolKind.DAGGER ? sword * config.daggerDamageFactor() : sword;
            attackSpeed = kind == ToolKind.DAGGER ? config.daggerAttackSpeed() : config.swordAttackSpeed();
        } else if (kind == ToolKind.TRIDENT) {
            // The vanilla melee hit; a throw has its own damage (tools.trident-throw-damage).
            damage = config.tridentDamage();
            attackSpeed = config.tridentAttackSpeed();
        } else if (kind == ToolKind.BOW) {
            // Bow-like: damage = a fully drawn arrow, Attack Speed = full draws per second.
            damage = config.bowDamageByRarity().get(item.rarity().ordinal());
            attackSpeed = config.bowAttackSpeed();
        } else if (kind == ToolKind.CROSSBOW) {
            // Bolts are configured from Uncommon to Epic; Common and Legendary use the nearest value.
            List<Double> bolts = config.crossbowDamageByRarity();
            damage = bolts.get(Math.max(0, Math.min(bolts.size() - 1, item.rarity().ordinal() - 1)));
            attackSpeed = config.crossbowAttackSpeed();
        } else if (kind == ToolKind.WAND) {
            // A wand's laser hits for its damage (4 / 5 / 6 / 7 / 8 by Rarity); Attack Speed = shots per second.
            damage = config.wandDamageByRarity().get(item.rarity().ordinal());
            attackSpeed = config.wandAttackSpeedByRarity().get(item.rarity().ordinal());
        } else if (kind == ToolKind.AXE) {
            damage = config.axeDamage();
            attackSpeed = config.axeAttackSpeed();
        } else if (kind == ToolKind.HOE) {
            damage = config.hoeDamage();
            attackSpeed = config.hoeAttackSpeedByTier().get(epicPlus ? 2 : tier.ordinal());
        }
        return new ToolStats(kind, tier, speed, durability, slots, capacity, spec.traitId(), damage, attackSpeed);
    }
}
