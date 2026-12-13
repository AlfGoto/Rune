package com.alfgoto.rune.content.finds;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.finds.FindDef;
import com.alfgoto.rune.gameplay.finds.FindRegistry;
import com.alfgoto.rune.gameplay.finds.FindSource;
import com.alfgoto.rune.gameplay.finds.FindsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The Excavation Finds (docs/jobs/excavation.md). Items are built like Components; the chance, blocks and biomes
 * come from {@code finds.<id>} in the config. One line per Find here, so a new Find is one small change.
 */
@AutoService(RuneModule.class)
public final class ExcavationFindsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, FindsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        FindRegistry finds = ctx.get(FindRegistry.class);
        ConfigurationSection config = ctx.plugin().getConfig().getConfigurationSection("finds");
        Job job = CoreJobs.EXCAVATION;
        find(ctx, items, finds, config, "ancient_bone", Rarity.COMMON, job);
        find(ctx, items, finds, config, "seashell", Rarity.COMMON, job);
        find(ctx, items, finds, config, "raw_nugget", Rarity.UNCOMMON, job);
        find(ctx, items, finds, config, "truffle", Rarity.UNCOMMON, job);
        find(ctx, items, finds, config, "amber", Rarity.RARE, job);
        find(ctx, items, finds, config, "frost_crystal", Rarity.RARE, job);
        find(ctx, items, finds, config, "fossil", Rarity.RARE, job);
        find(ctx, items, finds, config, "fulgurite", Rarity.RARE, job);
        find(ctx, items, finds, config, "crystallized_soul", Rarity.EPIC, job);
    }

    /** Registers one Find item and its {@link FindDef} from {@code finds.<id>}. Shared by every Job's Finds module. */
    static void find(
            RuneContext ctx,
            ItemRegistry items,
            FindRegistry finds,
            ConfigurationSection config,
            String id,
            Rarity rarity,
            Job job) {
        // Paper base, like the Components. The model is assets/rune/items/<id>.json.
        items.register(new RuneItem(id, rarity, Material.PAPER, id));
        ConfigurationSection section = config == null ? null : config.getConfigurationSection(id);
        if (section == null || !(section.get("chance") instanceof Number chance) || chance.doubleValue() < 0
                || chance.doubleValue() > 1) {
            ctx.logger().severe("Config 'finds." + id + ".chance' must be a number from 0 to 1. This Find never drops.");
            return;
        }
        Set<Material> blocks = EnumSet.noneOf(Material.class);
        for (String name : section.getStringList("blocks")) {
            Material material = Material.matchMaterial(name);
            if (material == null) {
                ctx.logger().severe("Config 'finds." + id + ".blocks': unknown block '" + name + "'.");
            } else {
                blocks.add(material);
            }
        }
        Set<String> biomes = new HashSet<>();
        for (String biome : section.getStringList("biomes")) {
            biomes.add(biome.toLowerCase(Locale.ROOT));
        }
        FindSource source = FindSource.BLOCK;
        String sourceName = section.getString("source", "block").toUpperCase(Locale.ROOT);
        try {
            source = FindSource.valueOf(sourceName);
        } catch (IllegalArgumentException e) {
            ctx.logger().severe("Config 'finds." + id + ".source': unknown source '" + sourceName + "'.");
        }
        boolean thunderstorm = section.getBoolean("thunderstorm", false);
        finds.register(new FindDef(
                id,
                chance.doubleValue(),
                blocks,
                biomes,
                thunderstorm,
                section.getInt("min-y", Integer.MIN_VALUE),
                section.getInt("max-y", Integer.MAX_VALUE),
                source,
                job));
    }
}
