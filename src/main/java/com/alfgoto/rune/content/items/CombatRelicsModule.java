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
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Combat Relics (docs/jobs/combat-archery.md, "Combat weapons"): Legendary, no recipe (found in loot only, see
 * config {@code structure-loot}). Wither Blade (sword): Wither on hit, the vanilla effect. Warden's Fang (dagger):
 * each hit also takes a share of the mob's max health. Both Traits are done by {@link CombatRelicsListener};
 * numbers: config {@code traits.wither_blade} and {@code traits.wardens_fang}. Damage and Attack Speed come from
 * the weapon base stats (Legendary sword 8 / 1.6, dagger 3.6 / 3.2).
 */
@AutoService(RuneModule.class)
public final class CombatRelicsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        double seconds = config.traitNumber("wither_blade", "seconds");
        int level = (int) config.traitNumber("wither_blade", "level");
        double percent = config.traitNumber("wardens_fang", "max_health_percent");
        items.register(RuneItem.tool("wither_blade", Rarity.LEGENDARY, ToolKind.SWORD, "wither_blade",
                ToolSpec.DEFAULT.withTrait("wither_blade", 0,
                                TraitBinding.always(CombatRelicsListener.WITHER_SECONDS, seconds))
                        .described("level", level)
                        .described("seconds", seconds)));
        items.register(RuneItem.tool("wardens_fang", Rarity.LEGENDARY, ToolKind.DAGGER, "wardens_fang",
                ToolSpec.DEFAULT.withTrait("wardens_fang", 0,
                                TraitBinding.always(CombatRelicsListener.MAX_HEALTH_PERCENT, percent))
                        .described("percent", percent)));
        ctx.listen(new CombatRelicsListener(ctx.get(ActiveEffects.class), level));
    }
}
