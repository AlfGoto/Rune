package com.alfgoto.rune.gameplay.durability;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Runs the repair Runes (Mending, Renewal). The Runes themselves are registered by content.runes. */
@AutoService(RuneModule.class)
public final class RepairRunesModule implements RuneModule {

    /** Renewal interval when {@code runes.renewal.seconds} is missing. */
    private static final double DEFAULT_SECONDS = 10;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RepairRunes repair =
                new RepairRunes(ctx.plugin(), ctx.get(ToolLoadout.class), ctx.get(BrokenToolListener.class));
        ctx.listen(repair);
        double seconds = ctx.config().runeNumber("renewal", "seconds").orElse(DEFAULT_SECONDS);
        int ticks = (int) Math.max(1, Math.round(seconds * 20));
        ctx.get(Heartbeat.class).every(ticks, (player, effects) -> repair.renew(player));
    }
}
