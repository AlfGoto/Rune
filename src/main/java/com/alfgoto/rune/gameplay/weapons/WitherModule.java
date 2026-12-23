package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Provides {@link Withering} (damage over time on mobs). Config: {@code runes.wither.seconds}. */
@AutoService(RuneModule.class)
public final class WitherModule implements RuneModule {

    private Withering withering;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ActiveEffectsModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        withering = ctx.provide(Withering.class, new Withering(ctx.plugin()));
        int seconds = (int) ctx.config().runeNumber(Withering.WITHER, "seconds").orElseThrow();
        ctx.listen(new WitherListener(
                withering,
                ctx.get(ActiveEffects.class),
                ctx.get(WeaponCopies.class),
                ctx.get(ShotWeapon.class),
                ctx.get(ToolLoadout.class),
                seconds));
    }

    @Override
    public void disable() {
        if (withering != null) {
            withering.clear();
        }
    }
}
