package com.alfgoto.rune.gameplay.woodcutting;

import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What a thrown sword (Boomerang, and each Multishot copy) lets other Runes do (docs/jobs/combat-archery/sword-combos.md):
 * hit as the weapon copy (so Veinstrike starts), and carry an orbit of swords while it flies.
 */
public interface ThrownSwordHooks {

    /** Plain: the hit is a melee hit of the thrower, no orbit. */
    ThrownSwordHooks NONE = new ThrownSwordHooks() {
        @Override
        public void hit(Player owner, ItemStack weapon, LivingEntity target, Runnable plainHit) {
            plainHit.run();
        }

        @Override
        public void flying(UUID flight, Player owner, ItemStack weapon, Location at) {}

        @Override
        public void landed(UUID flight) {}
    };

    /** The thrown sword hits {@code target}: run {@code plainHit} (the damage) inside the weapon's copy. */
    void hit(Player owner, ItemStack weapon, LivingEntity target, Runnable plainHit);

    /** Each tick the sword is in the air, at {@code at}. */
    void flying(UUID flight, Player owner, ItemStack weapon, Location at);

    /** The flight is over (back in the hand, or cut short). */
    void landed(UUID flight);
}
