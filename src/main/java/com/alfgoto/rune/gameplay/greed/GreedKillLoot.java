package com.alfgoto.rune.gameplay.greed;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.combat.KillWeapon;
import com.alfgoto.rune.gameplay.combat.RewardlessMobs;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.List;
import java.util.ListIterator;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Greed on mob loot, read from the weapon that made the kill ({@link KillWeapon}). Only mobs: a player's death drops
 * are never touched. Rune items (Runes, Caches, Blueprints, Relics, gear) are left alone. It runs before Smelt and
 * Magnet, so they get the bigger stacks.
 */
public final class GreedKillLoot implements Listener {

    private final KillWeapon weapons;
    private final ToolLoadout loadout;
    private final ItemRegistry items;
    private final GreedRules rules;

    public GreedKillLoot(KillWeapon weapons, ToolLoadout loadout, ItemRegistry items, GreedRules rules) {
        this.weapons = weapons;
        this.loadout = loadout;
        this.items = items;
        this.rules = rules;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        Player killer = mob.getKiller();
        if (killer == null || !(mob instanceof Mob) || IgnoredMobs.isIgnored(mob) || RewardlessMobs.isRewardless(mob)) {
            return;
        }
        weapons.of(mob, killer).ifPresent(kill -> {
            int rank = (int) Math.round(Stacking.total(GreedRules.ID, loadout.sources(kill.weapon(), killer)));
            if (rank > 0) {
                multiply(event.getDrops(), rank);
            }
        });
    }

    private void multiply(List<ItemStack> drops, int rank) {
        for (ListIterator<ItemStack> it = drops.listIterator(); it.hasNext(); ) {
            ItemStack drop = it.next();
            if (drop.getType().isAir() || items.of(drop).isPresent()) {
                continue;
            }
            ItemStack more = drop.clone();
            more.setAmount(rules.multiply(drop.getAmount(), rank));
            it.set(more);
        }
    }
}
