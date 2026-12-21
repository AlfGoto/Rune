package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Runs the Sword Arrow flights (docs/jobs/combat-archery.md, "Sword Arrow"). */
@AutoService(RuneModule.class)
public final class SwordArrowModule implements RuneModule {

    private SwordArrowListener listener;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                HeartbeatModule.class,
                ActiveEffectsModule.class,
                RunesModule.class,
                WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        listener = new SwordArrowListener(
                ctx.plugin(),
                ctx.get(ItemRegistry.class),
                ctx.get(ToolLoadout.class),
                ctx.get(ActiveEffects.class),
                ctx.get(WeaponCopies.class));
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
