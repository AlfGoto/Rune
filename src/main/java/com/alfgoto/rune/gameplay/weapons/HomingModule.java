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

/** Steers Homing arrows. Config: {@code runes.homing} (cone-degrees, range, turn-degrees-per-tick). */
@AutoService(RuneModule.class)
public final class HomingModule implements RuneModule {

    private HomingListener listener;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, HeartbeatModule.class, ActiveEffectsModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double cone = ctx.config().runeNumber(Homing.EFFECT, "cone-degrees").orElseThrow();
        double range = ctx.config().runeNumber(Homing.EFFECT, "range").orElseThrow();
        double turn = ctx.config().runeNumber(Homing.EFFECT, "turn-degrees-per-tick").orElseThrow();
        listener = ctx.provide(
                HomingListener.class,
                new HomingListener(
                        ctx.plugin(),
                        ctx.get(ItemRegistry.class),
                        ctx.get(ActiveEffects.class),
                        ctx.get(WeaponCopies.class),
                        cone,
                        range,
                        turn));
        ctx.listen(listener);
        ctx.get(Heartbeat.class).every(1, (player, active) -> listener.tick(player));
    }

    @Override
    public void disable() {
        if (listener != null) {
            listener.clear();
        }
    }
}
