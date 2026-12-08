package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Scale;
import com.alfgoto.rune.gameplay.effects.ScaleRegistry;
import com.alfgoto.rune.gameplay.finds.TroveConfig;
import com.alfgoto.rune.gameplay.finds.TroveModule;
import com.alfgoto.rune.gameplay.finds.TroveRules;
import com.alfgoto.rune.gameplay.finds.TroveScale;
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
 * The Excavation armor with the Trove Trait (docs/jobs/excavation.md). Each piece's Trait values come
 * from {@code armor.trove} in config.yml and follow the {@code trove} Scale. Capacity is the Rarity's, with no
 * Trait modifier.
 */
@AutoService(RuneModule.class)
public final class ExcavationArmorModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TroveModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        Scale trove = ctx.get(ScaleRegistry.class).get(TroveScale.ID);
        TroveConfig config = ctx.get(TroveConfig.class);

        piece(items, config, trove, "diggers_cap", Rarity.COMMON, ArmorKind.HELMET);
        piece(items, config, trove, "diggers_vest", Rarity.COMMON, ArmorKind.CHESTPLATE);
        piece(items, config, trove, "diggers_trousers", Rarity.COMMON, ArmorKind.LEGGINGS);
        piece(items, config, trove, "diggers_boots", Rarity.COMMON, ArmorKind.BOOTS);
        piece(items, config, trove, "delvers_hood", Rarity.UNCOMMON, ArmorKind.HELMET);
        piece(items, config, trove, "delvers_jerkin", Rarity.UNCOMMON, ArmorKind.CHESTPLATE);
        piece(items, config, trove, "delvers_leggings", Rarity.UNCOMMON, ArmorKind.LEGGINGS);
        piece(items, config, trove, "delvers_boots", Rarity.UNCOMMON, ArmorKind.BOOTS);
        piece(items, config, trove, "geologists_helm", Rarity.RARE, ArmorKind.HELMET);
        piece(items, config, trove, "geologists_cuirass", Rarity.RARE, ArmorKind.CHESTPLATE);
        piece(items, config, trove, "geologists_leggings", Rarity.RARE, ArmorKind.LEGGINGS);
        piece(items, config, trove, "geologists_boots", Rarity.RARE, ArmorKind.BOOTS);
        piece(items, config, trove, "telluric_helm", Rarity.EPIC, ArmorKind.HELMET);
        piece(items, config, trove, "telluric_cuirass", Rarity.EPIC, ArmorKind.CHESTPLATE);
        piece(items, config, trove, "telluric_leggings", Rarity.EPIC, ArmorKind.LEGGINGS);
        piece(items, config, trove, "telluric_boots", Rarity.EPIC, ArmorKind.BOOTS);
        piece(items, config, trove, "crown_of_the_deep_earth", Rarity.LEGENDARY, ArmorKind.HELMET);
        piece(items, config, trove, "heart_of_the_earth", Rarity.LEGENDARY, ArmorKind.CHESTPLATE);
        piece(items, config, trove, "dune_stride", Rarity.LEGENDARY, ArmorKind.LEGGINGS);
        piece(items, config, trove, "sand_step", Rarity.LEGENDARY, ArmorKind.BOOTS);
    }

    private static void piece(
            ItemRegistry items, TroveConfig config, Scale trove, String id, Rarity rarity, ArmorKind kind) {
        String r = rarity.name().toLowerCase(Locale.ROOT);
        ArmorSpec spec =
                switch (kind) {
                    case HELMET -> ArmorSpec.of(kind)
                            .withTrait("trove_helmet", 0, bind(TroveRules.DIG_SPEED, config.max(TroveConfig.DIG_SPEED, r), trove))
                            .described("max", config.max(TroveConfig.DIG_SPEED, r));
                    case CHESTPLATE -> ArmorSpec.of(kind)
                            .withTrait(
                                    "trove_chestplate",
                                    0,
                                    bind(TroveRules.DAMAGE_REDUCTION, config.max(TroveConfig.DAMAGE_REDUCTION, r), trove))
                            .described("max", config.max(TroveConfig.DAMAGE_REDUCTION, r));
                    case LEGGINGS -> ArmorSpec.of(kind)
                            .withTrait(
                                    "trove_leggings",
                                    0,
                                    bind(TroveRules.MOVE_SPEED, config.max(TroveConfig.MOVE_SPEED, r), trove))
                            .described("max", config.max(TroveConfig.MOVE_SPEED, r));
                    case BOOTS -> ArmorSpec.of(kind)
                            .withTrait(
                                    "trove_boots",
                                    0,
                                    bind(TroveRules.JUMP, config.max(TroveConfig.JUMP, r), trove),
                                    bind(TroveRules.FALL_REDUCTION, config.max(TroveConfig.FALL_REDUCTION, r), trove))
                            .described("max", config.max(TroveConfig.JUMP, r))
                            .described("fall", config.max(TroveConfig.FALL_REDUCTION, r));
                };
        spec = spec.described("charges", config.maxCharges());
        // The worn layer is one per set: rune:excavation_<rarity>.
        items.register(RuneItem.armor(id, rarity, id, spec.withEquipment("rune:excavation_" + r)));
    }

    private static TraitBinding bind(String effectId, double value, Scale scale) {
        return new TraitBinding(effectId, value, scale);
    }
}
