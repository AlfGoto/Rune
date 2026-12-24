package com.alfgoto.rune.gameplay.altar;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.caches.Caches;
import com.alfgoto.rune.gameplay.caches.CachesModule;
import com.alfgoto.rune.gameplay.danger.DangerLevel;
import com.alfgoto.rune.gameplay.danger.DangerModule;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.jspecify.annotations.Nullable;

/** The Cursed Altar: pay with your blood, survive 3 waves, get a Cursed Cache (docs/cursed-runes/cursed-altar.md). */
@AutoService(RuneModule.class)
public final class CursedAltarModule implements RuneModule {

    private @Nullable CursedAltars altars;
    private int lastTick = -1;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(DangerModule.class, CachesModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        DangerLevel danger = ctx.get(DangerLevel.class);
        Caches caches = ctx.get(Caches.class);
        CursedAltars created = new CursedAltars(
                AltarSettings.load(ctx.plugin().getConfig().getConfigurationSection("cursed-altar")),
                location -> danger.at(location).total(),
                AltarSpots.world(),
                new AttributeLayers(ctx.plugin()),
                player -> GiveSubcommand.give(player, caches.create(Rarity.CURSED, null)),
                mob -> mob.setRemoveWhenFarAway(false),
                ThreadLocalRandom.current());
        this.altars = created;
        ctx.listen(new AltarListener(created));
        ctx.debug(new DebugAltarSubcommand(created));
        ctx.get(Heartbeat.class).every(20, (player, effects) -> {
            // The beat runs once per player: the altars tick once per server tick.
            if (Bukkit.getCurrentTick() != lastTick) {
                lastTick = Bukkit.getCurrentTick();
                created.tick();
            }
            created.tryAppear(player);
        });
    }

    @Override
    public void disable() {
        if (altars != null) {
            altars.removeAll();
        }
    }
}
