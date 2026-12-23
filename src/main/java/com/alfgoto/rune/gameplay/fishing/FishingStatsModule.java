package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The two fishing values of the held rod, from its Trait and its Runes together (Stacking): {@link #BITE_SPEED}
 * shortens the wait for a bite, {@link #LUCK} is added to the luck of {@link FishingLoot}. Both are percentages, and
 * only count for the rod in the main hand.
 */
@AutoService(RuneModule.class)
public final class FishingStatsModule implements RuneModule {

    /** Effect id: % less waiting before a bite. */
    public static final String BITE_SPEED = "bite_speed";

    /** Effect id: % of luck, for better Rarities. */
    public static final String LUCK = "fishing_luck";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FishingLootModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        ctx.get(FishingLoot.class)
                .addLuckBonus(player -> Stacking.total(LUCK, effects.tool(player)) / 100);
        ctx.listen(new BiteSpeedListener(
                player -> Stacking.total(BITE_SPEED, effects.tool(player)),
                ctx.plugin().getConfig().getDouble("fishing.bite.min-wait-percent")));
    }
}
