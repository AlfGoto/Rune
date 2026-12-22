package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The Ice Skater Rune (docs/jobs/agility.md): boots, Uncommon, no Max Rank. Done by {@link IceSkater}. Numbers:
 * config "runes.ice_skater" (value = percent of top speed).
 */
@AutoService(RuneModule.class)
public final class IceSkaterModule implements RuneModule {

    /** Checks 10 times a second. */
    private static final int PERIOD_TICKS = 2;

    private Plugin plugin;
    private IceSkater skater;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, IceSkater.ID)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.BOOTS))
                .maxRankOptional()
                .require("ramp-seconds", "friction-modifier")
                .register()
                .ifPresent(rune -> {
                    var config = ctx.config();
                    double rampSeconds = config.runeNumber(IceSkater.ID, "ramp-seconds").orElseThrow();
                    double friction = config.runeNumber(IceSkater.ID, "friction-modifier").orElseThrow();
                    plugin = ctx.plugin();
                    skater = new IceSkater(
                            ctx.get(ActiveEffects.class),
                            new AttributeLayers(plugin),
                            (int) Math.round(rampSeconds * 20),
                            friction);
                    ctx.listen(skater);
                    ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> skater.tick(player, PERIOD_TICKS));
                });
    }

    @Override
    public void disable() {
        if (skater == null) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            skater.stop(player);
        }
    }
}
