package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Weapon rules: the dagger's move speed and the bow-like shots. Base stats are in {@code ToolStats}. */
@AutoService(RuneModule.class)
public final class WeaponsModule implements RuneModule {

    /** Checks every 2 ticks (10 times a second). */
    private static final int PERIOD_TICKS = 2;

    private DaggerSpeed dagger;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, HeartbeatModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ShotWeapon shots = ctx.provide(ShotWeapon.class, new ShotWeapon(ctx.plugin()));
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        ctx.listen(new BowShotListener(items, shots, effects));
        ctx.listen(new WeaponDamageListener(effects));
        dagger = new DaggerSpeed(ctx.plugin(), items, ctx.config().tools());
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, active) -> dagger.tick(player));
    }

    @Override
    public void disable() {
        if (dagger != null) {
            dagger.clear();
        }
    }
}
