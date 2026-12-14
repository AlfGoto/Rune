package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.traits.CopperOxidation;
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Bukkit;

/** The {@link ToolHider} service, its listener and its safety check. */
@AutoService(RuneModule.class)
public final class ToolHiderModule implements RuneModule {

    /** The safety check runs every 10 ticks: it also notices a Rune that became active or inactive. */
    private static final int PERIOD_TICKS = 10;

    private ToolHider hider;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ItemsModule.class, TraitsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        hider = ctx.provide(ToolHider.class, new ToolHider(
                ctx.plugin(), ctx.get(ToolLoadout.class), ctx.get(ItemRegistry.class), ctx.get(CopperOxidation.class)));
        ctx.listen(new ToolHiderListener(ctx.plugin(), hider));
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, effects) -> hider.sync(player));
    }

    @Override
    public void disable() {
        if (hider != null) {
            Bukkit.getOnlinePlayers().forEach(hider::restoreAll);
        }
    }
}
