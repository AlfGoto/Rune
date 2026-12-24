package com.alfgoto.rune.content.caches;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.caches.Caches;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.rewards.LootTable;
import com.alfgoto.rune.gameplay.rewards.LootTableRegistry;
import com.alfgoto.rune.gameplay.rewards.RewardsModule;
import com.alfgoto.rune.gameplay.runes.CursedRuneReward;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Cursed Cache ({@code rune_cache_cursed}) and its loot table: exactly one Cursed Rune, Rank 1
 * (docs/cursed-runes/tier-and-cache.md).
 */
@AutoService(RuneModule.class)
public final class CursedCacheModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RewardsModule.class, RunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        String id = Caches.itemId(Rarity.CURSED);
        ctx.get(ItemRegistry.class).register(new RuneItem(id, Rarity.CURSED, Material.PAPER, id));
        ctx.get(LootTableRegistry.class)
                .register(LootTable.builder(Caches.CURSED_TABLE)
                        .add(new CursedRuneReward(ctx.get(RuneRegistry.class), ctx.config()), 1, Rarity.CURSED)
                        .build());
    }
}
