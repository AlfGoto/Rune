package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Fishing in lava: any rod in the main hand with the effect {@value #EFFECT} (the Lava Fishing Rune, later the Magma
 * rods). Without it the bobber burns.
 */
@AutoService(RuneModule.class)
public final class LavaFishingModule implements RuneModule {

    /** The effect that lets a rod fish in lava. */
    public static final String EFFECT = "lava_fishing";

    private LavaBobbers bobbers;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(HeartbeatModule.class, BiteSpeedModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var plugin = ctx.plugin();
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        bobbers = new LavaBobbers(
                LavaSettings.load(plugin.getConfig()),
                player -> Stacking.total(EFFECT, effects.tool(player)) > 0,
                (ticks, task) -> plugin.getServer().getScheduler().runTaskLater(plugin, task, ticks),
                (player, hand) -> player.damageItemStack(hand, 1),
                ctx.get(BiteSpeed.class)::speed,
                RandomGenerator.getDefault());
        ctx.listen(bobbers);
        ctx.get(Heartbeat.class).every(1, (player, active) -> bobbers.beat(player));
    }

    @Override
    public void disable() {
        if (bobbers != null) {
            bobbers.clear();
        }
    }
}
