package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.List;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Allay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;

/**
 * Fire Aspect on a hit (melee, arrow, bolt, laser, weapon copy): the mob burns ({@link Burning}). A weapon copy uses
 * its own effects; an arrow uses the bow that shot it, even if the player switched items while it flew.
 */
public final class FireAspectListener implements Listener {

    private final Burning burning;
    private final ActiveEffects effects;
    private final ToolLoadout loadout;
    private final WeaponCopies copies;

    public FireAspectListener(Burning burning, ActiveEffects effects, ToolLoadout loadout, WeaponCopies copies) {
        this.burning = burning;
        this.effects = effects;
        this.loadout = loadout;
        this.copies = copies;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Mob mob)
                || mob instanceof Allay
                || IgnoredMobs.isIgnored(mob)
                || event.getDamager() instanceof Trident) {
            return;
        }
        Player player = WitherListener.attacker(event);
        if (player == null) {
            return;
        }
        WeaponCopy copy = copies.hittingCopy();
        if (copy == null) {
            copy = copies.copyOfArrow(event.getDamager()); // an arrow a weapon copy shot (bow turret)
        }
        ItemStack weapon;
        List<Stacking.Source> sources;
        ItemStack bow = event.getCause() == DamageCause.PROJECTILE && event.getDamager() instanceof AbstractArrow arrow
                ? arrow.getWeapon()
                : null;
        if (copy != null) {
            weapon = copy.weapon();
            sources = copy.sources();
        } else if (bow != null && !bow.getType().isAir()) {
            weapon = bow;
            sources = loadout.sources(bow, player);
        } else {
            weapon = player.getInventory().getItemInMainHand();
            sources = effects.tool(player);
        }
        burning.ignite(mob, player, Stacking.total(Burning.FIRE_ASPECT, sources), weapon);
    }

    /** While a mob burns from {@link Burning}, the vanilla fire damage is replaced: other fire sources are untouched. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVanillaFire(EntityDamageEvent event) {
        if (event.getCause() == DamageCause.FIRE_TICK
                && event.getEntity() instanceof LivingEntity mob
                && burning.isBurning(mob)
                && !burning.isDealing(mob)) {
            event.setCancelled(true);
        }
    }
}
