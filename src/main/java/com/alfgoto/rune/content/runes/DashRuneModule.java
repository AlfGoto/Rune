package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.input.KeyReaderModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.agility.GlideSpeed;
import com.alfgoto.rune.gameplay.agility.GlideSpeedModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.playerrunes.DashGlide;
import com.alfgoto.rune.gameplay.playerrunes.DashRide;
import com.alfgoto.rune.gameplay.playerrunes.DashRune;
import com.alfgoto.rune.gameplay.playerrunes.Launches;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Dash Player Rune (docs/jobs/agility.md): Common, no Max Rank. An Agility Rune. Numbers in config
 * {@code runes.dash}, the effect is {@link DashRune} on foot, {@link DashGlide} while gliding and {@link DashRide} in a
 * boat or on a mount.
 */
@AutoService(RuneModule.class)
public final class DashRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                KeyReaderModule.class,
                PlayerRunesModule.class,
                GlideSpeedModule.class,
                HeartbeatModule.class,
                EchoModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, PlayerRuneIds.DASH)
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.PLAYER))
                .job(AgilityJobModule.AGILITY)
                .maxRankOptional()
                .ownButton()
                .require(
                        "cooldown",
                        "cooldown-per-rank",
                        "min-cooldown",
                        "lift",
                        "ground-travel",
                        "air-travel",
                        "boost-per-rank",
                        "glide-delay-ticks",
                        "boat-push",
                        "boat-pushes",
                        "boat-push-every-ticks",
                        "mount-push",
                        "mount-lift",
                        "max-speed")
                .describe("recharge", rank -> DashRune.Settings.from(ctx.config()).cooldownAt(rank))
                .describe("boost", rank -> 100 * DashRune.Settings.from(ctx.config()).boostAt(rank))
                .register()
                .ifPresent(rune -> {
                    ActiveEffects effects = ctx.get(ActiveEffects.class);
                    CooldownService cooldowns = ctx.get(CooldownService.class);
                    DashRune.Settings settings = DashRune.Settings.from(ctx.config());
                    Echoes echoes = ctx.get(Echoes.class);
                    ctx.listen(new DashRune(effects, cooldowns, settings, echoes));
                    ctx.listen(new DashGlide(
                            effects,
                            cooldowns,
                            settings,
                            ctx.get(GlideSpeed.class),
                            ctx.get(Launches.class),
                            echoes));
                    DashRide ride = new DashRide(
                            effects, cooldowns, settings, DashRide.Settings.from(ctx.config()), echoes);
                    ctx.listen(ride);
                    ctx.get(Heartbeat.class).every(1, (player, beatEffects) -> ride.tick(player));
                });
    }
}
