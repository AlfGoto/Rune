package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.BladeOrbits;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jspecify.annotations.Nullable;

/**
 * Blade Orbit (docs/jobs/combat-archery.md, Q11/Q12/Q29/Q45): Uncommon passive Rune, sword-like, Max Rank 8. While the
 * Rune sword is in the main hand, Rank copies of it circle the player, evenly spaced, each lying flat with the blade
 * pointing outward. A sword hits every hostile mob it touches with the weapon copy (damage, Smite, Wither… as the
 * player), <b>once per 0.5 s per sword per mob</b>.
 *
 * <p>The orbit itself is {@link BladeOrbits} (shared: the sword turret and the Allay Squire carry their own orbit).
 * This module registers the Rune, provides the service and runs the player's orbit on one {@link Heartbeat} beat.
 * Numbers: config {@code runes.blade_orbit}.
 */
@AutoService(RuneModule.class)
public final class BladeOrbitModule implements RuneModule {

    static final String ID = BladeOrbits.EFFECT;
    static final int MAX_RANK = BladeOrbits.MAX_RANK;

    private @Nullable BladeOrbits orbits;
    private @Nullable WeaponCopies copies;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, HeartbeatModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var radiusConfig = config.runeNumber(ID, "radius");
        var heightConfig = config.runeNumber(ID, "height");
        var speedConfig = config.runeNumber(ID, "degrees-per-tick");
        var hitRadiusConfig = config.runeNumber(ID, "hit-radius");
        var intervalConfig = config.runeNumber(ID, "hit-interval-seconds");
        var scaleConfig = config.runeNumber(ID, "scale");
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.SWORD_LIKE))
                .valueIsRank(MAX_RANK)
                .require("radius", "height", "degrees-per-tick", "hit-radius", "hit-interval-seconds", "scale")
                .register()
                .isPresent();
        // Always provided: the sword turret and the Allay Squire need the service even when the Rune is off
        // (no copy then carries Blade Orbit, so nothing is built; the fallbacks below are never used).
        var settings = new BladeOrbits.Settings(
                radiusConfig.orElse(1.0),
                heightConfig.orElse(1.0),
                speedConfig.orElse(10.0),
                hitRadiusConfig.orElse(1.0),
                Math.max(1, (int) Math.round(intervalConfig.orElse(0.5) * 20)),
                (float) scaleConfig.orElse(1.0));
        this.copies = ctx.get(WeaponCopies.class);
        BladeOrbits shared = ctx.provide(BladeOrbits.class, new BladeOrbits(copies, settings));
        this.orbits = shared;
        if (!registered) {
            return;
        }
        ctx.listen(new Ender(shared));
        ctx.get(Heartbeat.class).every(1, (player, effects) -> {
            int count = (int) Math.min(MAX_RANK, Stacking.total(ID, effects.tool(player)));
            tick(shared, player, count);
        });
    }

    @Override
    public void disable() {
        if (orbits != null) {
            orbits.clear();
        }
    }

    /** One tick for one player: the swords of the main-hand weapon, or none when the Rune is not in the hand. */
    private void tick(BladeOrbits shared, Player player, int count) {
        UUID key = player.getUniqueId();
        if (count <= 0 || copies == null) {
            shared.remove(key);
            return;
        }
        // The copy is refreshed every tick from the main-hand weapon (swap the sword and the orbit follows).
        WeaponCopy copy = copies.copyOf(player, player.getInventory().getItemInMainHand())
                .filter(WeaponCopy::swordLike)
                .orElse(null);
        if (copy == null) {
            shared.remove(key);
            return;
        }
        shared.update(key, player, copy, count, player.getLocation());
    }

    /** The orbit goes with its owner: death, leaving, another world. */
    private static final class Ender implements Listener {
        private final BladeOrbits orbits;

        Ender(BladeOrbits orbits) {
            this.orbits = orbits;
        }

        @EventHandler
        public void onDeath(PlayerDeathEvent event) {
            orbits.remove(event.getEntity().getUniqueId());
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            orbits.remove(event.getPlayer().getUniqueId());
        }

        @EventHandler
        public void onWorldChange(PlayerChangedWorldEvent event) {
            orbits.remove(event.getPlayer().getUniqueId());
        }
    }
}
