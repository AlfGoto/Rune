package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The effects of the general Player Runes (docs/player-runes.md): Vitality, Aegis, Swiftness, the four Protections
 * and Double Jump. The Runes themselves are registered by {@code content.runes.CorePlayerRunesModule}. Double Jump
 * numbers come from {@code runes.double_jump} in config.yml.
 */
@AutoService(RuneModule.class)
public final class PlayerRunesModule implements RuneModule {

    /** Checks twice a tick-pair (10 times a second). */
    private static final int PERIOD_TICKS = 2;

    private AttributeRunes attributes;
    private DoubleJump doubleJump;
    private AegisRune aegis;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ActiveEffects active = ctx.get(ActiveEffects.class);
        PlayerEffects effects = ctx.provide(PlayerEffects.class, new PlayerEffects(active));
        Heartbeat heartbeat = ctx.get(Heartbeat.class);

        attributes = new AttributeRunes(ctx.plugin(), active);
        ctx.listen(attributes);
        heartbeat.every(PERIOD_TICKS, (player, e) -> attributes.apply(player));

        AegisRune.Settings.from(ctx.config()).ifPresentOrElse(settings -> {
            aegis = new AegisRune(ctx.plugin(), effects, settings);
            ctx.listen(aegis);
            heartbeat.every(PERIOD_TICKS, (player, e) -> aegis.tick(player, PERIOD_TICKS));
        }, () -> ctx.logger().severe("Config 'runes.aegis' needs base, per-rank, delay-base, delay-per-rank and delay-min numbers. Aegis does nothing."));

        ctx.listen(new ProtectionListener(active));

        double upward = ctx.config().runeNumber("double_jump", "upward").orElseThrow();
        double boost = ctx.config().runeNumber("double_jump", "horizontal-boost").orElseThrow();
        doubleJump = new DoubleJump(ctx.plugin(), effects, upward, boost);
        ctx.listen(doubleJump);
        heartbeat.every(PERIOD_TICKS, (player, e) -> doubleJump.tick(player, player.isOnGround()));
    }

    @Override
    public void disable() {
        if (attributes != null) {
            attributes.clear();
        }
        if (aegis != null) {
            aegis.clear();
        }
        if (doubleJump != null) {
            doubleJump.clear();
        }
    }
}
