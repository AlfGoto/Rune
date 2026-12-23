package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.List;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Firework;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;

/**
 * The Wither Rune: a melee hit or an arrow of a player whose main-hand weapon has Wither makes the mob take
 * {@code percent}% of the damage it just took again over {@code seconds}. Each hit is its own wound ({@link Withering}).
 * An arrow counts the main-hand weapon at the moment it lands; a Rune crossbow's rocket counts the crossbow that shot it,
 * and a thrown Rune trident counts itself.
 */
public final class WitherListener implements Listener {

    private final Withering withering;
    private final ActiveEffects effects;
    private final int seconds;
    private final WeaponCopies copies;

    private final ShotWeapon shots;
    private final ToolLoadout loadout;

    public WitherListener(
            Withering withering,
            ActiveEffects effects,
            WeaponCopies copies,
            ShotWeapon shots,
            ToolLoadout loadout,
            int seconds) {
        this.withering = withering;
        this.shots = shots;
        this.loadout = loadout;
        this.effects = effects;
        this.copies = copies;
        this.seconds = seconds;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity mob) || IgnoredMobs.isIgnored(mob)) {
            return;
        }
        Player player = attacker(event, shots);
        if (player == null) {
            return;
        }
        // A weapon copy hit (Turret) withers with the copy's own effects and weapon, never the item in the hand.
        WeaponCopy copy = copies.hittingCopy();
        if (copy == null) {
            copy = copies.copyOfArrow(event.getDamager()); // an arrow a weapon copy shot (bow turret)
        }
        // A rocket or a thrown trident remembers its weapon: swapping items while it flies changes nothing.
        ItemStack flown = event.getDamager() instanceof Firework || event.getDamager() instanceof Trident
                ? shots.weaponOf(event.getDamager()).orElse(null)
                : null;
        ItemStack weapon;
        List<Stacking.Source> sources;
        if (copy != null) {
            weapon = copy.weapon();
            sources = copy.sources();
        } else if (flown != null) {
            weapon = flown;
            sources = loadout.sources(flown, player);
        } else {
            weapon = player.getInventory().getItemInMainHand();
            sources = effects.tool(player);
        }
        double percent = Stacking.total(Withering.WITHER, sources);
        if (percent > 0) {
            withering.wither(mob, player, event.getFinalDamage() * percent / 100.0, seconds, weapon);
        }
    }

    /** The player behind a weapon hit: a melee hit, a laser shot, an arrow, a Rune rocket or a Rune trident they shot; else null. */
    static Player attacker(EntityDamageByEntityEvent event, ShotWeapon shots) {
        // An explosion, not a PROJECTILE cause. Only the rockets of a Rune crossbow remember a weapon.
        if (event.getDamager() instanceof Firework rocket) {
            return shots.weaponOf(rocket).isPresent() && rocket.getShooter() instanceof Player p ? p : null;
        }
        // Only a thrown Rune trident remembers its damage: a vanilla one is no weapon hit.
        if (event.getDamager() instanceof Trident trident && shots.damageOf(trident).isEmpty()) {
            return null;
        }
        if (event.getCause() == DamageCause.ENTITY_ATTACK && event.getDamager() instanceof Player p) {
            return p;
        }
        if (event.getCause() != DamageCause.PROJECTILE) {
            return null;
        }
        if (event.getDamager() instanceof Player p) {
            // a laser shot (wand, Laser Rune): arrow type, caused and delivered by the player
            return event.getDamageSource().getDamageType() == DamageType.ARROW ? p : null;
        }
        return event.getDamager() instanceof AbstractArrow arrow && arrow.getShooter() instanceof Player p ? p : null;
    }
}
