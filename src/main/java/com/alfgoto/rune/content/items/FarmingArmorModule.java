package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Scale;
import com.alfgoto.rune.gameplay.effects.ScaleRegistry;
import com.alfgoto.rune.gameplay.farming.BountyConfig;
import com.alfgoto.rune.gameplay.farming.BountyModule;
import com.alfgoto.rune.gameplay.farming.BountyRules;
import com.alfgoto.rune.gameplay.farming.BountyScale;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Locale;
import java.util.Set;

/**
 * The Farming armor with the Bounty Trait (docs/jobs/farming.md). Each piece's Trait values come from
 * {@code armor.bounty} in config.yml and follow the {@code bounty} Scale. Capacity is the Rarity's, with no Trait
 * modifier.
 */
@AutoService(RuneModule.class)
public final class FarmingArmorModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, BountyModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        Scale bounty = ctx.get(ScaleRegistry.class).get(BountyScale.ID);
        BountyConfig config = ctx.get(BountyConfig.class);

        piece(items, config, bounty, "gardeners_cap", Rarity.COMMON, ArmorKind.HELMET);
        piece(items, config, bounty, "gardeners_vest", Rarity.COMMON, ArmorKind.CHESTPLATE);
        piece(items, config, bounty, "gardeners_trousers", Rarity.COMMON, ArmorKind.LEGGINGS);
        piece(items, config, bounty, "gardeners_boots", Rarity.COMMON, ArmorKind.BOOTS);
        piece(items, config, bounty, "orchardists_hat", Rarity.UNCOMMON, ArmorKind.HELMET);
        piece(items, config, bounty, "orchardists_jerkin", Rarity.UNCOMMON, ArmorKind.CHESTPLATE);
        piece(items, config, bounty, "orchardists_leggings", Rarity.UNCOMMON, ArmorKind.LEGGINGS);
        piece(items, config, bounty, "orchardists_boots", Rarity.UNCOMMON, ArmorKind.BOOTS);
        piece(items, config, bounty, "agronomists_hood", Rarity.RARE, ArmorKind.HELMET);
        piece(items, config, bounty, "agronomists_cuirass", Rarity.RARE, ArmorKind.CHESTPLATE);
        piece(items, config, bounty, "agronomists_leggings", Rarity.RARE, ArmorKind.LEGGINGS);
        piece(items, config, bounty, "agronomists_boots", Rarity.RARE, ArmorKind.BOOTS);
        piece(items, config, bounty, "verdant_helm", Rarity.EPIC, ArmorKind.HELMET);
        piece(items, config, bounty, "verdant_cuirass", Rarity.EPIC, ArmorKind.CHESTPLATE);
        piece(items, config, bounty, "verdant_leggings", Rarity.EPIC, ArmorKind.LEGGINGS);
        piece(items, config, bounty, "verdant_boots", Rarity.EPIC, ArmorKind.BOOTS);
        piece(items, config, bounty, "crown_of_plenty", Rarity.LEGENDARY, ArmorKind.HELMET);
        piece(items, config, bounty, "mantle_of_the_harvest", Rarity.LEGENDARY, ArmorKind.CHESTPLATE);
        piece(items, config, bounty, "meadow_stride", Rarity.LEGENDARY, ArmorKind.LEGGINGS);
        piece(items, config, bounty, "furrow_step", Rarity.LEGENDARY, ArmorKind.BOOTS);
    }

    private static void piece(
            ItemRegistry items, BountyConfig config, Scale bounty, String id, Rarity rarity, ArmorKind kind) {
        String r = rarity.name().toLowerCase(Locale.ROOT);
        ArmorSpec spec =
                switch (kind) {
                    case HELMET -> ArmorSpec.of(kind)
                            .withTrait(
                                    "bounty_helmet",
                                    0,
                                    bind(BountyRules.EXTRA_DROP, config.max(BountyConfig.EXTRA_DROP, r), bounty))
                            .described("max", config.max(BountyConfig.EXTRA_DROP, r));
                    case CHESTPLATE -> ArmorSpec.of(kind)
                            .withTrait(
                                    "bounty_chestplate",
                                    0,
                                    bind(BountyRules.DAMAGE_REDUCTION, config.max(BountyConfig.DAMAGE_REDUCTION, r), bounty))
                            .described("max", config.max(BountyConfig.DAMAGE_REDUCTION, r));
                    case LEGGINGS -> ArmorSpec.of(kind)
                            .withTrait(
                                    "bounty_leggings",
                                    0,
                                    bind(BountyRules.MOVE_SPEED, config.max(BountyConfig.MOVE_SPEED, r), bounty))
                            .described("max", config.max(BountyConfig.MOVE_SPEED, r));
                    case BOOTS -> ArmorSpec.of(kind)
                            .withTrait(
                                    "bounty_boots",
                                    0,
                                    bind(BountyRules.JUMP, config.max(BountyConfig.JUMP, r), bounty),
                                    bind(BountyRules.FALL_REDUCTION, config.max(BountyConfig.FALL_REDUCTION, r), bounty))
                            .described("max", config.max(BountyConfig.JUMP, r))
                            .described("fall", config.max(BountyConfig.FALL_REDUCTION, r));
                };
        spec = spec.described("charges", config.maxCharges());
        // The worn layer is one per set: rune:farming_<rarity>.
        items.register(RuneItem.armor(id, rarity, id, spec.withEquipment("rune:farming_" + r)));
    }

    private static TraitBinding bind(String effectId, double value, Scale scale) {
        return new TraitBinding(effectId, value, scale);
    }
}
