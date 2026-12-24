package com.alfgoto.rune.content.caches;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.caches.Caches;
import com.alfgoto.rune.gameplay.caches.CachesModule;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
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
            }
        }
    }
}
