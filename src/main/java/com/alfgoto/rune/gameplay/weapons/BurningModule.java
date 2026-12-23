package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Provides {@link Burning} (Fire Aspect's fire on mobs). Config: {@code runes.fire_aspect.seconds}. */
@AutoService(RuneModule.class)
public final class BurningModule implements RuneModule {

    private Burning burning;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ActiveEffectsModule.class, RunesModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        int seconds = (int) ctx.config().runeNumber(Burning.FIRE_ASPECT, "seconds").orElseThrow();
        burning = ctx.provide(Burning.class, new Burning(ctx.plugin(), seconds));
        ctx.listen(new FireAspectListener(
                burning,
                ctx.get(ActiveEffects.class),
                ctx.get(ToolLoadout.class),
                ctx.get(WeaponCopies.class),
                ctx.get(ShotWeapon.class)));
    }

    @Override
    public void disable() {
        if (burning != null) {
            burning.clear();
        }
    }
}
