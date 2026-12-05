package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Scale;
import com.alfgoto.rune.gameplay.effects.ScaleRegistry;
import com.alfgoto.rune.gameplay.finds.VeinConfig;
import com.alfgoto.rune.gameplay.finds.VeinModule;
import com.alfgoto.rune.gameplay.finds.VeinRules;
import com.alfgoto.rune.gameplay.finds.VeinScale;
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
 * The Common Excavation armor with the Vein Trait (docs/jobs/excavation.md). Each piece's Trait values come
 * from {@code armor.vein} in config.yml and follow the {@code vein} Scale. Capacity is the Rarity's, with no
 * Trait modifier. Uncommon and up come in later tickets.
 */
@AutoService(RuneModule.class)
public final class ExcavationArmorModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, VeinModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        Scale vein = ctx.get(ScaleRegistry.class).get(VeinScale.ID);
        VeinConfig config = ctx.get(VeinConfig.class);

        piece(items, config, vein, "diggers_cap", Rarity.COMMON, ArmorKind.HELMET);
        piece(items, config, vein, "diggers_vest", Rarity.COMMON, ArmorKind.CHESTPLATE);
        piece(items, config, vein, "diggers_trousers", Rarity.COMMON, ArmorKind.LEGGINGS);
        piece(items, config, vein, "diggers_boots", Rarity.COMMON, ArmorKind.BOOTS);
    }

    private static void piece(
            ItemRegistry items, VeinConfig config, Scale vein, String id, Rarity rarity, ArmorKind kind) {
        String r = rarity.name().toLowerCase(Locale.ROOT);
        ArmorSpec spec =
                switch (kind) {
                    case HELMET -> ArmorSpec.of(kind)
                            .withTrait("vein_helmet", 0, bind(VeinRules.DIG_SPEED, config.max(VeinConfig.DIG_SPEED, r), vein))
                            .described("max", config.max(VeinConfig.DIG_SPEED, r));
                    case CHESTPLATE -> ArmorSpec.of(kind)
                            .withTrait(
                                    "vein_chestplate",
                                    0,
                                    bind(VeinRules.DAMAGE_REDUCTION, config.max(VeinConfig.DAMAGE_REDUCTION, r), vein))
                            .described("max", config.max(VeinConfig.DAMAGE_REDUCTION, r));
                    case LEGGINGS -> ArmorSpec.of(kind)
                            .withTrait(
                                    "vein_leggings",
                                    0,
                                    bind(VeinRules.MOVE_SPEED, config.max(VeinConfig.MOVE_SPEED, r), vein))
                            .described("max", config.max(VeinConfig.MOVE_SPEED, r));
                    case BOOTS -> ArmorSpec.of(kind)
                            .withTrait(
                                    "vein_boots",
                                    0,
                                    bind(VeinRules.JUMP, config.max(VeinConfig.JUMP, r), vein),
                                    bind(VeinRules.FALL_REDUCTION, config.max(VeinConfig.FALL_REDUCTION, r), vein))
                            .described("max", config.max(VeinConfig.JUMP, r))
                            .described("fall", config.max(VeinConfig.FALL_REDUCTION, r));
                };
        spec = spec.described("charges", config.maxCharges());
        // The worn layer is one per set: rune:excavation_<rarity>.
        items.register(RuneItem.armor(id, rarity, id, spec.withEquipment("rune:excavation_" + r)));
    }

    private static TraitBinding bind(String effectId, double value, Scale scale) {
        return new TraitBinding(effectId, value, scale);
    }
}
