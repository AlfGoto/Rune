package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The effects of the general Player Runes (docs/player-runes.md): Vitality, Swiftness, the four Resistances and
 * Double Jump. The Runes themselves are registered by {@code content.runes.CorePlayerRunesModule}. Double Jump
 * numbers come from {@code runes.double_jump} in config.yml.
 */
@AutoService(RuneModule.class)
public final class PlayerRunesModule implements RuneModule {

    /** Same as config.yml, used only if a number is missing there. */
    private static final double DEFAULT_UPWARD = 0.5;

    private static final double DEFAULT_HORIZONTAL_BOOST = 0.15;

    /** Checks twice a tick-pair (10 times a second). */
    private static final long PERIOD_TICKS = 2;

    private AttributeRunes attributes;
    private DoubleJump doubleJump;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        PlayerEffects effects =
                ctx.provide(PlayerEffects.class, new PlayerEffects(ctx.get(PlayerLoadout.class), ctx.get(ToolLoadout.class)));
        var server = ctx.plugin().getServer();

        attributes = new AttributeRunes(ctx.plugin(), effects);
        ctx.listen(attributes);
        server.getScheduler().runTaskTimer(ctx.plugin(), attributes, PERIOD_TICKS, PERIOD_TICKS);

        ctx.listen(new ResistanceListener(effects));

        double upward = ctx.config().runeNumber("double_jump", "upward").orElse(DEFAULT_UPWARD);
        double boost = ctx.config().runeNumber("double_jump", "horizontal-boost").orElse(DEFAULT_HORIZONTAL_BOOST);
        doubleJump = new DoubleJump(ctx.plugin(), effects, upward, boost);
        ctx.listen(doubleJump);
        server.getScheduler().runTaskTimer(ctx.plugin(), doubleJump, PERIOD_TICKS, PERIOD_TICKS);
    }

    @Override
    public void disable() {
        if (attributes != null) {
            attributes.clear();
        }
        if (doubleJump != null) {
            doubleJump.clear();
        }
    }
}
