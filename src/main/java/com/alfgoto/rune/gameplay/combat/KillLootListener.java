package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.gameplay.drops.DropRules;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.drops.Smelting;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Smelt and Magnet on the loot of a kill (docs/jobs/combat-archery/kill-loot.md), read from the weapon that made it
 * ({@link KillWeapon}): Smelt cooks the raw food, then Magnet sends the loot to the killer.
 */
final class KillLootListener implements Listener {

    /** An item this young on the tick after a kill comes from that kill. */
    private static final int NEW_DROP_TICKS = 2;

    private final KillWeapon weapons;
    private final ToolLoadout loadout;
    private final ItemRegistry items;
    private final Smelting smelting;
    private final DoubleSupplier random;
    /** Runs a task on the next tick. */
    private final Consumer<Runnable> later;

    KillLootListener(
            KillWeapon weapons,
            ToolLoadout loadout,
            ItemRegistry items,
            Smelting smelting,
            DoubleSupplier random,
            Consumer<Runnable> later) {
        this.weapons = weapons;
        this.loadout = loadout;
        this.items = items;
        this.smelting = smelting;
        this.random = random;
        this.later = later;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        Player killer = mob.getKiller();
        if (killer == null || !(mob instanceof Mob) || IgnoredMobs.isIgnored(mob) || RewardlessMobs.isRewardless(mob)) {
            return;
        }
        weapons.of(mob, killer).ifPresent(kill -> {
            List<Stacking.Source> sources = loadout.sources(kill.weapon(), killer);
            if (Stacking.rolls(Stacking.total(DropRules.SMELT, sources), random) > 0) {
                cook(event.getDrops());
            }
            double radius = Stacking.total(MagnetListener.ID, sources);
            if (radius > 0) {
                collect(killer, event.getDrops());
                // What the kill leaves on the ground too, like its Rune Cache: it is there next tick. Older items
                // stay: they can be the gear of a dead player.
                Location center = mob.getLocation();
                later.accept(() -> {
                    if (killer.isOnline() && !killer.isDead()) {
                        MagnetListener.sweep(killer, center, radius, item -> item.getTicksLived() <= NEW_DROP_TICKS);
                    }
                });
            }
        });
    }

    /** Only raw food: smelting the sword a zombie wears would make it a nugget. */
    private void cook(List<ItemStack> drops) {
        for (ListIterator<ItemStack> it = drops.listIterator(); it.hasNext(); ) {
            ItemStack drop = it.next();
            if (drop.getType().isAir() || items.of(drop).isPresent()) {
                continue;
            }
            Material cooked = smelting.smelt(drop.getType());
            if (cooked != drop.getType() && cooked.isEdible()) {
                it.set(new ItemStack(cooked, drop.getAmount()));
            }
        }
    }

    /** What does not fit stays in the drops: it falls where the mob died. */
    private static void collect(Player killer, List<ItemStack> drops) {
        for (ListIterator<ItemStack> it = drops.listIterator(); it.hasNext(); ) {
            Map<Integer, ItemStack> left = killer.getInventory().addItem(it.next());
            if (left.isEmpty()) {
                it.remove();
            } else {
                it.set(left.values().iterator().next());
            }
        }
    }
}
