package com.alfgoto.rune.content.caches;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.caches.Caches;
import com.alfgoto.rune.gameplay.caches.CachesModule;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wither;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

/** Every Wither drops exactly one Cursed Cache, whatever killed it (docs/cursed-runes/sources.md). */
@AutoService(RuneModule.class)
public final class WitherCursedCacheModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(CachesModule.class, CursedCacheModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new WitherDrop(ctx.get(Caches.class)));
    }

    private static final class WitherDrop implements Listener {

        private final Caches caches;

        WitherDrop(Caches caches) {
            this.caches = caches;
        }

        @EventHandler
        public void onDeath(EntityDeathEvent event) {
            if (event.getEntity() instanceof Wither wither && !IgnoredMobs.isIgnored(wither)) {
                event.getDrops().add(caches.create(Rarity.CURSED, null));
                playDrop(wither);
            }
        }

        /** The look is for everyone around; the event still needs one player: the killer, else the closest. */
        private static void playDrop(Wither wither) {
            Location at = wither.getLocation();
            Player witness = wither.getKiller() != null
                    ? wither.getKiller()
                    : at.getWorld().getPlayers().stream()
                            .min(Comparator.comparingDouble(
                                    player -> player.getLocation().distanceSquared(at)))
                            .orElse(null);
            if (witness != null) {
                EffectUsedEvent.fire(witness, "cursed_drop", at, List.of(), 0);
            }
        }
    }
}
