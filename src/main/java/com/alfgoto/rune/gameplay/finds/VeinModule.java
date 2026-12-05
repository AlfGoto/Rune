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
 * Vein, the Excavation armor mechanic (docs/jobs/excavation.md): charges from Find pickups, the {@code vein}
 * Scale and the armor effects. Numbers come from {@code armor.vein} in config.yml.
 */
@AutoService(RuneModule.class)
public final class VeinModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FindsModule.class, RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        VeinConfig config = VeinConfig.load(ctx.plugin().getConfig(), ctx.plugin().getLogger());
        Vein vein = ctx.provide(
                Vein.class, new Vein(config.maxCharges(), config.resetSeconds() * 1000L, System::currentTimeMillis));
        ctx.provide(VeinConfig.class, config);
        ctx.get(ScaleRegistry.class).register(new VeinScale(vein));
        ctx.listen(new VeinListener(ctx.plugin(), vein, loadout, config.resetSeconds()));
        ctx.listen(new VeinArmorListener(ctx.plugin(), loadout));
    }
}
