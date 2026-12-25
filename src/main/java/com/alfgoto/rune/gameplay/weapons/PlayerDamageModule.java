package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;

/** Provides {@link PlayerDamage}, the damage % that is on the player. */
@AutoService(RuneModule.class)
public final class PlayerDamageModule implements RuneModule {

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(ctx.provide(PlayerDamage.class, new PlayerDamage()));
    }
}
