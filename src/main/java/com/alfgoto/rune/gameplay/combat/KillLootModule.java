package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.drops.Smelting;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Smelt and Magnet on mob loot ({@link KillLootListener}). */
@AutoService(RuneModule.class)
public final class KillLootModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(CombatXpModule.class, ItemsModule.class, RunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new KillLootListener(
                ctx.get(KillWeapon.class),
                ctx.get(ToolLoadout.class),
                ctx.get(ItemRegistry.class),
                new Smelting(),
                () -> ThreadLocalRandom.current().nextDouble(),
                task -> ctx.plugin().getServer().getScheduler().runTask(ctx.plugin(), task)));
    }
}
