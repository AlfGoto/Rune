package com.alfgoto.rune.gameplay.structureloot;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.block.Vault;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseLootEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTable;

/**
 * Adds the structure loot to a Trial Chambers vault when it gives its reward (a vault is not a chest, so it never
 * fires {@code LootGenerateEvent}). The key is the vault's own loot table (for example
 * {@code minecraft:chests/trial_chambers/reward}); the player is the one who opened the vault, so the Job Level
 * gate is theirs. A vault with no player or no loot table gets nothing.
 */
final class VaultLootListener implements Listener {

    private final StructureLoot structureLoot;

    VaultLootListener(StructureLoot structureLoot) {
        this.structureLoot = structureLoot;
    }

    @EventHandler
    public void onDispense(BlockDispenseLootEvent event) {
        if (event.getPlayer() == null || !(event.getBlock().getState() instanceof Vault vault)) {
            return;
        }
        LootTable table = vault.getLootTable();
        if (table == null) {
            return;
        }
        List<ItemStack> loot = new ArrayList<>(event.getDispensedLoot());
        int before = loot.size();
        for (StructureLoot.Result result : structureLoot.roll(
                event.getPlayer().getUniqueId(), table.getKey().toString(), ThreadLocalRandom.current())) {
            loot.add(result.stack());
        }
        if (loot.size() != before) {
            event.setDispensedLoot(loot);
        }
    }
}
