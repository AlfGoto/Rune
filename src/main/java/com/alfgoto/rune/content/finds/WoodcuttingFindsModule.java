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
 * The Woodcutting Finds (docs/jobs/woodcutting.md, D13): Golden Log (once per Felled Tree) and Golden Sapling (in the
 * leaves' drop table). Crafting ingredients only: Paper items, never placed or planted.
 */
@AutoService(RuneModule.class)
public final class WoodcuttingFindsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, FindsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        FindRegistry finds = ctx.get(FindRegistry.class);
        ConfigurationSection config = ctx.plugin().getConfig().getConfigurationSection("finds");
        ConfigFinds.register(ctx, items, finds, config, "golden_log", Rarity.EPIC, CoreJobs.WOODCUTTING);
        ConfigFinds.register(ctx, items, finds, config, "golden_sapling", Rarity.EPIC, CoreJobs.WOODCUTTING);
    }
}
