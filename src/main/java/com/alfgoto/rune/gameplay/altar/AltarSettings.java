package com.alfgoto.rune.gameplay.altar;

import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;

/** Numbers from config {@code cursed-altar.*}. */
record AltarSettings(
        double nightChance,
        double minDanger,
        double spawnMin,
        double spawnMax,
        double leaveDistance,
        double healthCost,
        double healthBonus,
        double damageBonus,
        List<List<EntityType>> waves) {

    static AltarSettings load(ConfigurationSection section) {
        List<List<EntityType>> waves = section.getList("waves", List.of()).stream()
                .map(wave -> ((List<?>) wave)
                        .stream()
                                .map(type -> EntityType.valueOf(type.toString().toUpperCase(Locale.ROOT)))
                                .toList())
                .toList();
        if (waves.isEmpty() || waves.stream().anyMatch(List::isEmpty)) {
            throw new IllegalStateException("cursed-altar.waves needs at least one mob per wave");
        }
        return new AltarSettings(
                section.getDouble("night-chance"),
                section.getDouble("min-danger"),
                section.getDouble("spawn-distance-min"),
                section.getDouble("spawn-distance-max"),
                section.getDouble("leave-distance"),
                section.getDouble("health-cost"),
                section.getDouble("health-bonus"),
                section.getDouble("damage-bonus"),
                waves);
    }
}
