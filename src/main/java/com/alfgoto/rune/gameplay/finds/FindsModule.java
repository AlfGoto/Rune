package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.playerrunes.PlayerEffects;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The Find drop engine (docs/jobs/excavation.md). Content modules add the Finds to the {@link FindRegistry}. */
@AutoService(RuneModule.class)
public final class FindsModule implements RuneModule {

    /** Default of {@code finds.area-multiplier}. */
    static final double DEFAULT_AREA_MULTIPLIER = 0.25;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                PlayerRunesModule.class,
                TriggersModule.class,
                BlockTrackingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FindRegistry registry = ctx.provide(FindRegistry.class, new FindRegistry());
        ItemRegistry items = ctx.get(ItemRegistry.class);
        FindChance chance = new FindChance(ctx.get(ToolLoadout.class), ctx.get(PlayerEffects.class));
        double area = ctx.plugin().getConfig().getDouble("finds.area-multiplier", DEFAULT_AREA_MULTIPLIER);
        ctx.listen(new FindDropListener(registry, items, ctx.get(BlockTracker.class), chance, () -> area));
        ctx.listen(new FindPickupListener(registry, items, ctx.plugin()));
    }
}
