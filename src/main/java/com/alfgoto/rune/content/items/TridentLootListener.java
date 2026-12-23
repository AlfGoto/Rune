package com.alfgoto.rune.content.items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseLootEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Every trident a player gets is the Rune Trident (docs/jobs/combat-archery/trident.md): mob drops (the Drowned),
 * chests, vaults and trial spawners. A vanilla trident, enchanted or not, is swapped for a new Rune one. A mob keeps
 * its vanilla trident in hand.
 */
final class TridentLootListener implements Listener {

    private final Predicate<ItemStack> isRuneItem;
    private final Supplier<ItemStack> runeTrident;

    TridentLootListener(Predicate<ItemStack> isRuneItem, Supplier<ItemStack> runeTrident) {
        this.isRuneItem = isRuneItem;
        this.runeTrident = runeTrident;
    }

    /** LOWEST: whatever collects drops (the Allay) sees the Rune Trident. A player's drops are their own items. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            event.getDrops().replaceAll(this::replace);
        }
    }

    @EventHandler
    public void onLoot(LootGenerateEvent event) {
        event.getLoot().replaceAll(this::replace);
    }

    /** Vaults and trial spawners do not fire {@code LootGenerateEvent}. */
    @EventHandler
    public void onDispense(BlockDispenseLootEvent event) {
        List<ItemStack> loot = new ArrayList<>(event.getDispensedLoot());
        if (loot.stream().anyMatch(this::isVanillaTrident)) {
            loot.replaceAll(this::replace);
            event.setDispensedLoot(loot);
        }
    }

    private boolean isVanillaTrident(ItemStack stack) {
        return stack != null && stack.getType() == Material.TRIDENT && !isRuneItem.test(stack);
    }

    private ItemStack replace(ItemStack stack) {
        if (!isVanillaTrident(stack)) {
            return stack;
        }
        ItemStack rune = runeTrident.get();
        rune.setAmount(stack.getAmount());
        return rune;
    }
}
