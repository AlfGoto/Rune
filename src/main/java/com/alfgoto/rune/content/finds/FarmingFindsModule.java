package com.alfgoto.rune.content.finds;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.finds.FindRegistry;
import com.alfgoto.rune.gameplay.finds.FindsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The Farming Finds (docs/history/rework-1.1.md D12, docs/jobs/farming.md): six golden seeds, one per seed crop. They are
 * crafting ingredients only. Their item is a Paper base, so a golden seed can never be planted. The chance, the
 * crop block and {@code source: harvest} come from {@code finds.<id>} in the config.
 */
@AutoService(RuneModule.class)
public final class FarmingFindsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, FindsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        FindRegistry finds = ctx.get(FindRegistry.class);
        ConfigurationSection config = ctx.plugin().getConfig().getConfigurationSection("finds");
        for (String id : new String[] {
            "golden_wheat_seeds",
            "golden_beetroot_seeds",
            "golden_pumpkin_seeds",
            "golden_melon_seeds",
            "golden_torchflower_seeds",
            "golden_pitcher_pod"
        }) {
            ConfigFinds.register(ctx, items, finds, config, id, Rarity.RARE, CoreJobs.FARMING);
        }
    }
}
