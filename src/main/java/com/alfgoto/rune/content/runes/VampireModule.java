package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.curses.VampireCurse;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.PlayerDamage;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The Vampire Rune (docs/cursed-runes/vampire.md): Cursed, on weapons. Every hit of the weapon heals, daylight burns
 * while the weapon is in the hotbar, and 3 bats fly around the vampire. Rules: {@link VampireCurse}, bats:
 * {@link VampireBats}. Numbers: config {@code runes.vampire}.
 */
@AutoService(RuneModule.class)
public final class VampireModule implements RuneModule {

    public static final String ID = "vampire";

    static final String BURN_EVERY = "burn";

    private static final int BAT_PERIOD_TICKS = 5;
    private static final int BURN_PERIOD_TICKS = 20;
    private static final int AURA_PERIOD_TICKS = 10;

    private VampireBats bats;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE))
                .valueIsRank(4)
                .require("heal", "heal-per-rank", "max-heal", "burn", "burn-per-rank", "bats", "bat-respawn-ticks", "bat-range")
                .describe("heal", rank -> curse(ctx).numbers().healPercentAt(rank))
                .describe("burn", rank -> curse(ctx).numbers().burnAt(rank))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        VampireCurse curse = curse(ctx);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        bats = new VampireBats(new VampireBats.Numbers(
                (int) config.runeNumber(ID, "bats").orElse(3),
                (int) config.runeNumber(ID, "bat-respawn-ticks").orElse(100),
                config.runeNumber(ID, "bat-range").orElse(4)));
        ctx.listen(bats);
        ctx.listen(new Healing(
                curse, active, ctx.get(WeaponCopies.class), ctx.get(ShotWeapon.class), ctx.get(ToolLoadout.class)));
        ctx.listen(new Deaths());
        Heartbeat heartbeat = ctx.get(Heartbeat.class);
        heartbeat.every(BAT_PERIOD_TICKS, (player, e) -> bats.beat(player, VampireCurse.hotbarRank(active, player, ID) > 0));
        heartbeat.every(BURN_PERIOD_TICKS, 3, (player, e) -> {
            if (curse.burn(player, VampireCurse.hotbarRank(active, player, ID))) {
                EffectUsedEvent.fire(player, "vampire_burn", player.getLocation().add(0, 1, 0), List.of(), 0);
            }
        });
        heartbeat.every(AURA_PERIOD_TICKS, 1, (player, e) -> {
            if (VampireCurse.hotbarRank(active, player, ID) > 0) {
                EffectUsedEvent.fire(player, "vampire_aura", player.getLocation(), List.of(), 0);
            }
        });
    }

    @Override
    public void disable() {
        if (bats != null) {
            bats.releaseAll();
        }
    }

    private static VampireCurse curse(RuneContext ctx) {
        var config = ctx.config();
        return new VampireCurse(new VampireCurse.Numbers(
                config.runeNumber(ID, "heal").orElse(0),
                config.runeNumber(ID, "heal-per-rank").orElse(0),
                config.runeNumber(ID, "max-heal").orElse(0),
                config.runeNumber(ID, "burn").orElse(0),
                config.runeNumber(ID, "burn-per-rank").orElse(0)));
    }

    /** A dying vampire loses the bats at once. */
    private final class Deaths implements Listener {
        @EventHandler
        public void onDeath(PlayerDeathEvent event) {
            bats.release(event.getEntity().getUniqueId());
        }
    }

    /** Every hit of the weapon heals the player: melee, shots, copies. */
    private static final class Healing implements Listener {

        private final VampireCurse curse;
        private final ActiveEffects effects;
        private final WeaponCopies copies;
        private final ShotWeapon shots;
        private final ToolLoadout loadout;

        Healing(VampireCurse curse, ActiveEffects effects, WeaponCopies copies, ShotWeapon shots, ToolLoadout loadout) {
            this.curse = curse;
            this.effects = effects;
            this.copies = copies;
            this.shots = shots;
            this.loadout = loadout;
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onHit(EntityDamageByEntityEvent event) {
            if (!(event.getEntity() instanceof LivingEntity victim) || IgnoredMobs.isIgnored(victim)) {
                return;
            }
            Player player = PlayerDamage.attacker(event);
            if (player == null) {
                return;
            }
            int rank = (int) Math.round(Stacking.total(ID, sources(event, player)));
            double healed = VampireCurse.heal(player, curse.healFor(rank, event.getFinalDamage()));
            if (healed > 0) {
                Location from = victim.getLocation().add(0, victim.getHeight() * 0.65, 0);
                Location to = player.getLocation().add(0, 1, 0);
                if (from.getWorld().equals(to.getWorld())) {
                    EffectUsedEvent.fireAlong(player, "vampire_drain", List.of(from, to), from.distance(to));
                }
            }
        }

        /** The Runes of the weapon behind the hit: a copy's own, the shot's weapon, else the held one. */
        private List<Stacking.Source> sources(EntityDamageByEntityEvent event, Player player) {
            WeaponCopy copy = copies.hittingCopy();
            if (copy == null) {
                copy = copies.copyOfArrow(event.getDamager());
            }
            if (copy != null) {
                return copy.sources();
            }
            Entity damager = event.getDamager();
            ItemStack flown = damager instanceof Player ? null : shots.weaponOf(damager).orElse(null);
            if (flown != null) {
                return loadout.sources(flown, player);
            }
            return effects.tool(player);
        }
    }
}
