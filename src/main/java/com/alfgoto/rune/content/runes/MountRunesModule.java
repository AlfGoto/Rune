package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** The movement Runes of a rider work on their mount. Done by {@link MountRunes}; no Rune of its own. */
@AutoService(RuneModule.class)
public final class MountRunesModule implements RuneModule {

    /** Checks 10 times a second, like the same Runes on foot. */
    private static final int PERIOD_TICKS = 2;

    private @Nullable MountRunes mountRunes;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        MountRunes runes = new MountRunes(
                ctx.get(ActiveEffects.class),
                new AttributeLayers(ctx.plugin()),
                (int) ctx.config().runeNumber(FrostWalkerModule.ID, "base-radius").orElseThrow());
        mountRunes = runes;
        ctx.listen(runes);
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> runes.beat(player));
    }

    @Override
    public void disable() {
        if (mountRunes != null) {
            mountRunes.releaseAll();
        }
    }
}
