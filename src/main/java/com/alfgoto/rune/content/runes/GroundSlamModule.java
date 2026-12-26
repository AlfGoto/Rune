package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.playerrunes.WallHolds;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Ground Slam (docs/jobs/agility.md): Rare, boots, no Max Rank. Numbers: {@code runes.ground_slam}.
 */
@AutoService(RuneModule.class)
public final class GroundSlamModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                PlayerRunesModule.class,
                EchoModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        String id = GroundSlamListener.ID;
        var registered = RuneSpec.configured(ctx, id)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.BOOTS))
                .job(AgilityJobModule.AGILITY)
                .maxRankOptional()
                .require("min-height", "radius", "radius-per-rank", "max-radius", "speed")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        var config = ctx.config();
        double base = config.runeNumber(id, "base").orElseThrow();
        double perRank = config.runeNumber(id, "per-rank").orElseThrow();
        var rules = new GroundSlamRules(
                base,
                perRank,
                config.runeNumber(id, "min-height").orElseThrow(),
                config.runeNumber(id, "radius").orElseThrow(),
                config.runeNumber(id, "radius-per-rank").orElseThrow(),
                config.runeNumber(id, "max-radius").orElseThrow());
        // The description shows the radius at the Rank (it stops growing at max-radius).
        registered.get().withDescriptionValue("radius", rank -> rules.radius(base + perRank * (rank - 1)));
        ActiveEffects active = ctx.get(ActiveEffects.class);
        var listener = new GroundSlamListener(
                player -> active.total(player, id),
                rules,
                config.runeNumber(id, "speed").orElseThrow(),
                ctx.get(WallHolds.class)::holding,
                ctx.get(Activations.class));
        ctx.listen(listener);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> listener.tick(player));
    }
}
