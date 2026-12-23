package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.SwingStrength;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.gameplay.weapons.WitherModule;
import com.alfgoto.rune.gameplay.weapons.Withering;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Combat Relics (docs/jobs/combat-archery.md, "Combat weapons"): Legendary, no recipe (found in loot only, see
 * config {@code structure-loot}). Wither Blade (sword): each hit withers like the Wither Rune (Trait effect `wither`, done by `WitherListener`, stacks with the Rune). Warden's Fang (dagger):
 * each hit also takes a share of the mob's max health. Warden's Fang is done by {@link CombatRelicsListener};
 * numbers: config {@code traits.wither_blade} and {@code traits.wardens_fang}. Damage and Attack Speed come from
 * the weapon base stats (Legendary sword 8 / 1.6, dagger 3.6 / 3.2).
 */
@AutoService(RuneModule.class)
public final class CombatRelicsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class, WitherModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        double witherPercent = config.traitNumber("wither_blade", "percent");
        double witherSeconds = config.runeNumber(Withering.WITHER, "seconds").orElseThrow();
        double percent = config.traitNumber("wardens_fang", "max_health_percent");
        items.register(RuneItem.tool("wither_blade", Rarity.LEGENDARY, ToolKind.SWORD, "wither_blade",
                ToolSpec.DEFAULT.withTrait("wither_blade", 0,
                                TraitBinding.always(Withering.WITHER, witherPercent))
                        .described("percent", witherPercent)
                        .described("seconds", witherSeconds)
                        .withParticles(RelicLooks.WITHER_BLADE)));
        items.register(RuneItem.tool("wardens_fang", Rarity.LEGENDARY, ToolKind.DAGGER, "wardens_fang",
                ToolSpec.DEFAULT.withTrait("wardens_fang", 0,
                                TraitBinding.always(CombatRelicsListener.MAX_HEALTH_PERCENT, percent))
                        .described("percent", percent)
                        .withParticles(RelicLooks.WARDENS_FANG)));
        ctx.listen(new CombatRelicsListener(
                ctx.get(ActiveEffects.class), ctx.get(WeaponCopies.class), ctx.get(SwingStrength.class)));
    }
}
