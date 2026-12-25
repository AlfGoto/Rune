package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.bearers.RuneBearers;
import com.alfgoto.rune.gameplay.combat.CombatXpModule;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.combat.KillWeapon;
import com.alfgoto.rune.gameplay.combat.RewardlessMobs;
import com.alfgoto.rune.gameplay.combat.RisenMobs;
import com.alfgoto.rune.gameplay.curses.Necromancer;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.PlayerDamage;
import com.alfgoto.rune.gameplay.weapons.PlayerDamageModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** The Necromancer Rune: Cursed, on weapons, done by {@link Necromancer}. Numbers: config, "runes.necromancer". */
@AutoService(RuneModule.class)
public final class NecromancerRuneModule implements RuneModule {

    static final String ID = "necromancer";

    private Necromancer necromancer;
    private Plugin plugin;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                HeartbeatModule.class,
                PlayerDamageModule.class,
                CombatXpModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE))
                .valueIsRank(3)
                .require(
                        "chance",
                        "chance-per-rank",
                        "seconds",
                        "seconds-per-rank",
                        "limit",
                        "limit-per-rank",
                        "damage-per-risen",
                        "traitor-chance")
                .describe("chance", rank -> numbers(ctx).chanceAt(rank))
                .describe("seconds", rank -> numbers(ctx).secondsAt(rank))
                .describe("limit", rank -> numbers(ctx).limitAt(rank))
                .describe("damage", rank -> numbers(ctx).damagePerRisen())
                .register();
        if (registered.isEmpty()) {
            return;
        }
        plugin = ctx.plugin();
        necromancer = new Necromancer(numbers(ctx), () -> ThreadLocalRandom.current().nextDouble());
        ctx.get(PlayerDamage.class).add(necromancer::damagePercent);
        ctx.get(Heartbeat.class).every(Necromancer.PERIOD_TICKS, (player, e) -> {
            for (Mob mob : necromancer.beat(
                    player,
                    gone -> EffectUsedEvent.fire(
                            player, "necromancer_crumble", gone.getLocation().add(0, 1, 0), List.of(), 0))) {
                EffectUsedEvent.fire(
                        player,
                        RisenMobs.isTraitor(mob) ? "necromancer_traitor" : "necromancer_ally",
                        mob.getLocation().add(0, 1, 0),
                        List.of(),
                        0);
            }
        });
        ctx.listen(new Events(ctx.get(KillWeapon.class), ctx.get(ToolLoadout.class)));
        plugin.getServer().getWorlds().forEach(w -> w.getEntities().forEach(NecromancerRuneModule::removeStray));
    }

    @Override
    public void disable() {
        if (necromancer != null) {
            necromancer.removeAll();
            plugin.getServer().getWorlds().forEach(w -> w.getEntities().forEach(NecromancerRuneModule::removeStray));
        }
    }

    /** A risen mob this run does not track (a crash or a stop left it): gone. */
    private static void removeStray(Entity entity) {
        if (RisenMobs.isRisen(entity)) {
            entity.remove();
        }
    }

    private static Necromancer.Numbers numbers(RuneContext ctx) {
        var c = ctx.config();
        return new Necromancer.Numbers(
                c.runeNumber(ID, "chance").orElse(0),
                c.runeNumber(ID, "chance-per-rank").orElse(0),
                c.runeNumber(ID, "seconds").orElse(0),
                c.runeNumber(ID, "seconds-per-rank").orElse(0),
                c.runeNumber(ID, "limit").orElse(0),
                c.runeNumber(ID, "limit-per-rank").orElse(0),
                c.runeNumber(ID, "damage-per-risen").orElse(0),
                c.runeNumber(ID, "traitor-chance").orElse(0));
    }

    private final class Events implements Listener {

        private final KillWeapon weapons;
        private final ToolLoadout loadout;

        Events(KillWeapon weapons, ToolLoadout loadout) {
            this.weapons = weapons;
            this.loadout = loadout;
        }

        /** The entity that really hurt: the shooter of an arrow, the mob itself. */
        private Entity cause(EntityDamageByEntityEvent event) {
            Entity causing = event.getDamageSource().getCausingEntity();
            return causing != null ? causing : event.getDamager();
        }

        /** A hit or a Rune of a player never touches an ally; an ally never touches a player, a pet or an Allay. */
        @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
        public void onDamage(EntityDamageByEntityEvent event) {
            Entity cause = cause(event);
            Entity victim = event.getEntity();
            if (RisenMobs.isAlly(victim)
                    && (cause instanceof Player || (cause instanceof Tameable pet && pet.isTamed()))) {
                event.setCancelled(true);
            } else if (RisenMobs.isAlly(cause) && Necromancer.spares(victim)) {
                event.setCancelled(true);
            }
        }

        /** The kills of an ally count as the ones of its owner. */
        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onAllyHit(EntityDamageByEntityEvent event) {
            Entity cause = cause(event);
            if (RisenMobs.isAlly(cause) && event.getEntity() instanceof LivingEntity victim) {
                Player owner = owner(cause);
                if (owner != null) {
                    victim.setKiller(owner);
                }
            }
        }

        /** An ally never picks a player, a pet, an Allay or another ally as its target. */
        @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
        public void onTarget(EntityTargetLivingEntityEvent event) {
            if (RisenMobs.isAlly(event.getEntity())
                    && event.getTarget() != null
                    && Necromancer.spares(event.getTarget())) {
                event.setCancelled(true);
            }
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onDeath(EntityDeathEvent event) {
            LivingEntity dead = event.getEntity();
            if (RisenMobs.isRisen(dead)) {
                // No loot, no XP.
                event.getDrops().clear();
                event.setDroppedExp(0);
                necromancer.forget(dead);
                Player owner = owner(dead);
                if (owner != null) {
                    EffectUsedEvent.fire(owner, "necromancer_crumble", dead.getLocation().add(0, 1, 0), List.of(), 0);
                }
                return;
            }
            Player killer = dead.getKiller();
            if (killer == null || !mayRise(dead)) {
                return;
            }
            // Only the player's own kills raise: a mob killed by a risen mob never does.
            if (dead.getLastDamageCause() instanceof EntityDamageByEntityEvent hit && RisenMobs.isRisen(cause(hit))) {
                return;
            }
            weapons.of(dead, killer).ifPresent(kill -> {
                int rank = (int) Math.round(Stacking.total(ID, loadout.sources(kill.weapon(), killer)));
                Mob mob = necromancer.tryRaise(dead, killer, rank);
                if (mob != null) {
                    EffectUsedEvent.fire(killer, "necromancer_rise", mob.getLocation().add(0, 1, 0), List.of(), 0);
                }
            });
        }

        /** Never a boss, a Creeper (its blast breaks blocks), a Rune Bearer, a spawner mob, an Altar mob, a prop, or a risen mob. */
        private boolean mayRise(LivingEntity dead) {
            return dead instanceof Mob mob
                    && dead instanceof Enemy
                    && !(dead instanceof Boss)
                    && !(dead instanceof Creeper)
                    && !RuneBearers.isBearer(dead)
                    && !IgnoredMobs.isIgnored(dead)
                    && !RewardlessMobs.isRewardless(dead)
                    && !RisenMobs.isRisen(dead)
                    && mob.getEntitySpawnReason() != CreatureSpawnEvent.SpawnReason.SPAWNER
                    && mob.getEntitySpawnReason() != CreatureSpawnEvent.SpawnReason.TRIAL_SPAWNER
                    && !mob.getPersistentDataContainer()
                            .has(new NamespacedKey(plugin, "from_spawner"), PersistentDataType.BYTE);
        }

        private Player owner(Entity risen) {
            return RisenMobs.ownerOf(risen).map(plugin.getServer()::getPlayer).orElse(null);
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            necromancer.removeAllOf(event.getPlayer().getUniqueId());
        }

        @EventHandler
        public void onLoad(EntitiesLoadEvent event) {
            event.getEntities().forEach(NecromancerRuneModule::removeStray);
        }
    }
}
