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
 * The Excavation Finds (docs/jobs/excavation.md). Items are built like Components; the chance, blocks and biomes
 * come from {@code finds.<id>} in the config. One line per Find here, so a new Find is one small change.
 */
@AutoService(RuneModule.class)
public final class ExcavationFindsModule implements RuneModule {

    public static final String CRYSTALLIZED_SOUL = "crystallized_soul";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, FindsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        FindRegistry finds = ctx.get(FindRegistry.class);
        ConfigurationSection config = ctx.plugin().getConfig().getConfigurationSection("finds");
        find(ctx, items, finds, config, "ancient_bone", Rarity.COMMON);
        find(ctx, items, finds, config, "seashell", Rarity.COMMON);
        find(ctx, items, finds, config, "raw_nugget", Rarity.UNCOMMON);
        find(ctx, items, finds, config, "truffle", Rarity.UNCOMMON);
        find(ctx, items, finds, config, "amber", Rarity.RARE);
        find(ctx, items, finds, config, "frost_crystal", Rarity.RARE);
        find(ctx, items, finds, config, "fossil", Rarity.RARE);
        find(ctx, items, finds, config, "fulgurite", Rarity.RARE);
        find(ctx, items, finds, config, CRYSTALLIZED_SOUL, Rarity.EPIC);
    }

    private static void find(
            RuneContext ctx,
            ItemRegistry items,
            FindRegistry finds,
            ConfigurationSection config,
            String id,
            Rarity rarity) {
        ConfigFinds.register(ctx, items, finds, config, id, rarity, CoreJobs.EXCAVATION);
    }
}
