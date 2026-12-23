package com.alfgoto.rune.content.finds;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.gameplay.finds.FindDef;
import com.alfgoto.rune.gameplay.finds.FindRegistry;
import com.alfgoto.rune.gameplay.finds.FindSource;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.text.Rarity;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Registers one Find: its item (a plain Paper item, so it can never be placed or planted) and its {@link FindDef}
 * from {@code finds.<id>} in the config. Shared by every Job's Finds module.
 */
final class ConfigFinds {

    private ConfigFinds() {}

    /** The registered Find, or empty when its config is wrong: the item exists, but the Find never drops. */
    static Optional<FindDef> register(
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
            return Optional.empty();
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
        FindDef def = new FindDef(
                id,
                chance.doubleValue(),
                blocks,
                biomes,
                thunderstorm,
                section.getInt("min-y", Integer.MIN_VALUE),
                section.getInt("max-y", Integer.MAX_VALUE),
                source,
                job);
        finds.register(def);
        return Optional.of(def);
    }
}
