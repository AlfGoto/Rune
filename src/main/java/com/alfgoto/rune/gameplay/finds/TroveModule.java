package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.ScaleRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Trove, the Excavation armor mechanic (docs/jobs/excavation.md): charges from Find pickups, the {@code trove}
 * Scale and the armor effects. Numbers come from {@code armor.trove} in config.yml.
 */
@AutoService(RuneModule.class)
public final class TroveModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FindsModule.class, RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        TroveConfig config = TroveConfig.load(ctx.plugin().getConfig(), ctx.plugin().getLogger());
        Trove trove = ctx.provide(
                Trove.class, new Trove(config.maxCharges(), config.resetSeconds() * 1000L, System::currentTimeMillis));
        ctx.provide(TroveConfig.class, config);
        ctx.get(ScaleRegistry.class).register(new TroveScale(trove));
        ctx.listen(new TroveListener(ctx.plugin(), trove, loadout, config.resetSeconds()));
        ctx.listen(new TroveArmorListener(ctx.plugin(), loadout));
    }
}
