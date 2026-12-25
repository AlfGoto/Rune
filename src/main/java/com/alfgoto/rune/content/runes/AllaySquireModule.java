package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.BladeOrbits;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Allay Squire (docs/jobs/combat-archery.md, Q10/Q32/Q45): Epic Allay Rune, no Rank, sword-like weapons. While the
 * weapon is in the hotbar or offhand (held or not), the Allay flies to the hostile mob <b>nearest to the player</b> and hits it with a
 * {@link WeaponCopy} of the weapon (damage and every effect). It has <b>its own copy of the attack cooldown</b>
 * ({@link WeaponCopy#advance}): it hits whenever its bar is full, whatever the player does. A full bar waits (stays
 * ready) while the Allay is away or no mob is near. Numbers: config {@code runes.allay_squire}.
 */
@AutoService(RuneModule.class)
public final class AllaySquireModule implements RuneModule {

    static final String ID = "allay_squire";

    private final Map<UUID, Double> charges = new HashMap<>();

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                AllayModule.class,
                HeartbeatModule.class,
                WeaponsModule.class,
                BladeOrbitModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var rangeConfig = ctx.config().runeNumber(ID, "range");
        var registered = RuneSpec.configured(ctx, ID)
                .model(ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.SWORD_LIKE))
                .look(RuneLook.ALLAY)
                .describe("range")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        double range = rangeConfig.getAsDouble();
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        AllayService allay = ctx.get(AllayService.class);
        WeaponCopies copies = ctx.get(WeaponCopies.class);
        BladeOrbits orbits = ctx.get(BladeOrbits.class);
        ctx.listen(new Listener() {
            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                charges.remove(event.getPlayer().getUniqueId());
                orbits.remove(orbitKey(event.getPlayer()));
            }

            @EventHandler
            public void onDeath(PlayerDeathEvent event) {
                orbits.remove(orbitKey(event.getEntity()));
            }

            @EventHandler
            public void onWorldChange(PlayerChangedWorldEvent event) {
                orbits.remove(orbitKey(event.getPlayer()));
            }
        });
        ctx.get(Heartbeat.class).every(1, (player, sources) -> {
            var squire = allay.allayOf(player);
            var tool = squire.isEmpty() ? Optional.<ActiveEffects.HotbarTool>empty()
                    : effects.allayTool(player, ID);
            if (tool.isEmpty()) {
                charges.remove(player.getUniqueId());
                orbits.remove(orbitKey(player));
                return;
            }
            var copy = copies.copyOf(player.getInventory().getItem(tool.get().slot()), tool.get().sources())
                    .filter(WeaponCopy::swordLike);
            if (copy.isEmpty()) {
                orbits.remove(orbitKey(player));
                return;
            }
            // Blade Orbit on the sword (Q45): the Allay Squire has its own orbiting swords (same Rank, own limit).
            orbits.update(orbitKey(player), player, copy.get(), BladeOrbits.countOf(copy.get()),
                    squire.get().getLocation());
            tick(player, copy.get(), range, allay, copies);
        });
    }

    /** The key of the Squire's orbit, never the player's own orbit. */
    private static UUID orbitKey(Player player) {
        return BladeOrbits.key(player.getUniqueId(), ID);
    }

    private void tick(Player player, WeaponCopy copy, double range, AllayService allay, WeaponCopies copies) {
        double charge = charges.getOrDefault(player.getUniqueId(), 1.0);
        WeaponCopy.Step step = WeaponCopy.advance(charge, copy.perSecond() * allay.speedFactorOf(player));
        LivingEntity target = null;
        if (step.actions() > 0 && !allay.busy(player)) {
            List<LivingEntity> near = ZapTargets.hostilesNear(player.getLocation(), range, 1);
            target = near.isEmpty() ? null : near.get(0);
        }
        boolean sent = target != null && send(player, copy, target, allay, copies);
        charges.put(player.getUniqueId(), next(step, sent));
    }

    private static boolean send(
            Player player, WeaponCopy copy, LivingEntity target, AllayService allay, WeaponCopies copies) {
        return allay.send(player, target.getLocation(), copy.weapon().getType(), () -> {
            if (!target.isValid() || target.isDead() || !player.isOnline()) {
                return;
            }
            EffectUsedEvent.fire(player, ID, target.getLocation(), List.of(target.getLocation().getBlock()), 0);
            copies.hit(copy, player, target);
        });
    }

    /**
     * The charge after a tick. A full bar that could not act (the Allay is away, no mob near) stays ready (1); a hit
     * keeps only the part over one action.
     */
    static double next(WeaponCopy.Step step, boolean acted) {
        if (step.actions() == 0) {
            return step.charge();
        }
        return acted ? step.charge() : 1;
    }
}
