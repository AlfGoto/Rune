package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Elytra (docs/jobs/agility.md): Legendary, chestplate, no Rank. The chestplate glides like a vanilla elytra and
 * keeps its armor, Trait and Runes. Its wings show only while gliding ({@link GlidingWings}).
 */
@AutoService(RuneModule.class)
public final class ElytraRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, EffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ElytraWings.ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.CHESTPLATE))
                .job(AgilityJobModule.AGILITY)
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.addRedrawer(new ElytraWings(ctx.get(ToolLoadout.class)));
        GlidingWings wings = new GlidingWings(ctx.plugin(), items);
        ctx.listen(wings);
        ctx.get(Heartbeat.class).every(GlidingWings.PERIOD_TICKS, (player, effects) -> wings.sync(player));
    }
}
