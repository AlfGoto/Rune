package com.alfgoto.rune.gameplay.structureloot;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.generator.structure.Structure;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Adds the structure loot to a chest when it is generated (first opened). The chest is generated for the player
 * who opens it, so the Job Level gate is theirs. A chest with no player (broken before it was opened, a hopper)
 * only gets the entries with no gate.
 */
final class StructureLootListener implements Listener {

    private final StructureLoot structureLoot;

    StructureLootListener(StructureLoot structureLoot) {
        this.structureLoot = structureLoot;
    }

    @EventHandler
    public void onLoot(LootGenerateEvent event) {
        UUID player = event.getEntity() instanceof Player opener ? opener.getUniqueId() : null;
        String table = event.getLootTable().getKey().toString();
        List<ItemStack> loot = event.getLoot();
        Location at = event.getLootContext().getLocation();
        Predicate<String> inStructure = key -> inStructure(at, key);
        for (StructureLoot.Result result :
                structureLoot.roll(player, table, ThreadLocalRandom.current(), inStructure)) {
            loot.add(result.stack());
        }
    }

    /** Whether {@code at} is inside a piece of the structure with this key. An unknown key is never true. */
    private static boolean inStructure(Location at, String key) {
        Structure structure = Registry.STRUCTURE.get(NamespacedKey.minecraft(key));
        return structure != null && at != null && at.getWorld() != null && at.getWorld().hasStructureAt(at, structure);
    }
}
