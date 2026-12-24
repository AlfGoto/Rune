package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.text.Rarity;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/** The {@code fishing.xp}, {@code fishing.junk-items} and {@code fishing.junk-ids} values (config/fishing.yml). */
record CatchSettings(double junkXp, Map<Rarity, Double> xp, Set<Material> junkItems, Set<String> junkIds) {

    static CatchSettings load(ConfigurationSection config) {
        Map<Rarity, Double> xp = new EnumMap<>(Rarity.class);
        for (Rarity rarity : Rarity.normal()) {
            xp.put(rarity, config.getDouble("fishing.xp." + rarity.id()));
        }
        Set<Material> junk = EnumSet.noneOf(Material.class);
        for (String name : config.getStringList("fishing.junk-items")) {
            Material material = Material.matchMaterial(name);
            if (material != null) {
                junk.add(material);
            }
        }
        Set<String> junkIds = Set.copyOf(config.getStringList("fishing.junk-ids"));
        return new CatchSettings(config.getDouble("fishing.xp.junk"), xp, junk, junkIds);
    }

    double xp(Rarity rarity, boolean junk) {
        return junk ? junkXp : xp.get(rarity);
    }
}
