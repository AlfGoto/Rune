package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.RepeatGuard;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Job XP for kills (docs/jobs/combat-archery.md, "XP"). The weapon decides the Job: a sword-like hit (Rune sword,
 * dagger, axe, trident in melee or thrown, or the vanilla wooden sword) gives Combat XP, an arrow or a Rune crossbow's rocket gives Archery XP.
 * The XP grows with the Danger Level. A mob from a spawner and repeated kills in one spot give less.
 */
public final class KillXpListener implements Listener {

    /** Job ids (registered by {@code content.jobs.CombatJobsModule}). */
    public static final String COMBAT = "combat";

    public static final String ARCHERY = "archery";

    /** The damage types of Runes that hurt by themselves, never of a weapon: Zap and Allay Guardian, crashes, Thorns. */
    private static final Set<DamageType> RUNE_HITS =
            Set.of(DamageType.LIGHTNING_BOLT, DamageType.EXPLOSION, DamageType.THORNS);

    private final KillXpSettings settings;
    private final RepeatGuard guard;
    private final ToDoubleFunction<Location> dangerAt;
    private final Predicate<ItemStack> swordLike;
    private final JobRegistry jobs;
    private final JobProgress progress;
    private final NamespacedKey spawnerKey;
    private final Supplier<ItemStack> copyWeapon;
    private final Supplier<ItemStack> woundWeapon;
    private final Function<Entity, ItemStack> shotWeapon;
    private final Function<LivingEntity, ItemStack> fireWeapon;
    private final Predicate<ItemStack> bowLike;

    public KillXpListener(
            Plugin plugin,
            KillXpSettings settings,
            ToDoubleFunction<Location> dangerAt,
            Predicate<ItemStack> swordLike,
            JobRegistry jobs,
            JobProgress progress) {
        this(plugin, settings, dangerAt, swordLike, jobs, progress, () -> null, () -> null);
    }

    /**
     * {@code copyWeapon} gives the weapon of a weapon copy hitting right now (a Turret kill), or null.
     * {@code woundWeapon} gives the weapon whose Wither wound is hurting a mob right now, or null.
     */
    public KillXpListener(
            Plugin plugin,
            KillXpSettings settings,
            ToDoubleFunction<Location> dangerAt,
            Predicate<ItemStack> swordLike,
            JobRegistry jobs,
            JobProgress progress,
            Supplier<ItemStack> copyWeapon,
            Supplier<ItemStack> woundWeapon) {
        this(plugin, settings, dangerAt, swordLike, jobs, progress, copyWeapon, woundWeapon, arrow -> null);
    }

    /**
     * {@code shotWeapon} gives the weapon a projectile remembers, or null: the copy that shot an arrow (a bow Turret),
     * or the Rune crossbow that shot a firework rocket.
     */
    public KillXpListener(
            Plugin plugin,
            KillXpSettings settings,
            ToDoubleFunction<Location> dangerAt,
            Predicate<ItemStack> swordLike,
            JobRegistry jobs,
            JobProgress progress,
            Supplier<ItemStack> copyWeapon,
            Supplier<ItemStack> woundWeapon,
            Function<Entity, ItemStack> shotWeapon) {
        this(plugin, settings, dangerAt, swordLike, jobs, progress, copyWeapon, woundWeapon, shotWeapon,
                mob -> null, stack -> false);
    }

    /**
     * {@code fireWeapon} gives the weapon whose Fire Aspect fire is hurting that mob right now, or null.
     * {@code bowLike} = the held items that make a kill of a Rune (Zap, Ground Slam...) count for Archery.
     */
    public KillXpListener(
            Plugin plugin,
            KillXpSettings settings,
            ToDoubleFunction<Location> dangerAt,
            Predicate<ItemStack> swordLike,
            JobRegistry jobs,
            JobProgress progress,
            Supplier<ItemStack> copyWeapon,
            Supplier<ItemStack> woundWeapon,
            Function<Entity, ItemStack> shotWeapon,
            Function<LivingEntity, ItemStack> fireWeapon,
            Predicate<ItemStack> bowLike) {
        this.bowLike = bowLike;
        this.fireWeapon = fireWeapon;
        this.shotWeapon = shotWeapon;
        this.copyWeapon = copyWeapon;
        this.woundWeapon = woundWeapon;
        this.settings = settings;
        this.guard = new RepeatGuard(settings.repeatRules());
        this.dangerAt = dangerAt;
        this.swordLike = swordLike;
        this.jobs = jobs;
        this.progress = progress;
        this.spawnerKey = new NamespacedKey(plugin, "from_spawner");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();
        if (reason == CreatureSpawnEvent.SpawnReason.SPAWNER || reason == CreatureSpawnEvent.SpawnReason.TRIAL_SPAWNER) {
            event.getEntity().getPersistentDataContainer().set(spawnerKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        Player killer = mob.getKiller();
        if (killer == null || !(mob instanceof Mob) || IgnoredMobs.isIgnored(mob) || killer.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        if (mob instanceof Slime slime && slime.getSize() < settings.slimeMinSize()) {
            return;
        }
        // A fire or a Wither wound counts for the weapon that made it, not the item in hand.
        ItemStack lingering = fireWeapon.apply(mob);
        EntityDamageByEntityEvent hit =
                mob.getLastDamageCause() instanceof EntityDamageByEntityEvent byEntity ? byEntity : null;
        ItemStack wound = woundWeapon.get();
        if (lingering == null && wound != null && hit != null && hit.getDamager().equals(killer)) {
            lingering = wound;
        }
        ItemStack held = killer.getInventory().getItemInMainHand();
        Optional<ItemStack> weapon;
        boolean arrow;
        if (lingering != null && !lingering.getType().isAir()) {
            weapon = Optional.of(lingering);
            arrow = !swordLike.test(lingering);
        } else if (hit != null) {
            weapon = weaponOf(hit, killer, held);
            // A laser shot (wand or Laser Rune) is an arrow-type hit caused by the player: it counts for Archery.
            // A thrown trident is an arrow to the server, but a Combat weapon.
            arrow = (hit.getDamager() instanceof AbstractArrow && !(hit.getDamager() instanceof Trident))
                    || hit.getDamager() instanceof Firework
                    || isLaser(hit, killer);
            if (weapon.isEmpty() && isRuneHit(hit, killer)) {
                // Zap, Allay Guardian, Ground Slam, Dive Bomb, Thorns: the held weapon decides the Job, else Combat.
                weapon = Optional.of(held);
                arrow = bowLike.test(held);
            }
        } else {
            return;
        }
        if (weapon.isEmpty()) {
            return;
        }
        Optional<Job> job = jobs.registry().find(arrow ? ARCHERY : COMBAT);
        if (job.isEmpty()) {
            return;
        }
        boolean fromSpawner = mob.getPersistentDataContainer().has(spawnerKey, PersistentDataType.BYTE);
        double level = dangerAt.applyAsDouble(mob.getLocation());
        if (settings.mobXp().getOrDefault(mob.getType(), 0.0) <= 0) {
            return;
        }
        double repeat = guard.record(killer.getUniqueId(), mob.getLocation(), System.currentTimeMillis());
        double xp = KillXp.xp(settings, mob.getType(), level, fromSpawner, repeat);
        progress.addJobXp(killer.getUniqueId(), job.get(), xp);
        Bukkit.getPluginManager()
                .callEvent(JobActionEvent.kill(
                        killer, job.get(), xp, mob.getLocation(), weapon.get(), mob.getType(),
                        !fromSpawner && repeat >= 1.0,
                        KillXp.share(settings, fromSpawner, repeat)));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        guard.forget(event.getPlayer().getUniqueId());
    }

    /** A laser shot hits with the arrow damage type, caused and delivered by the player (`LaserShot`). */
    private static boolean isLaser(EntityDamageByEntityEvent hit, Player killer) {
        return hit.getDamager().equals(killer) && hit.getDamageSource().getDamageType() == DamageType.ARROW;
    }

    /** A hit of a Rune that hurts by itself, delivered by the player. */
    private static boolean isRuneHit(EntityDamageByEntityEvent hit, Player killer) {
        return hit.getDamager().equals(killer) && RUNE_HITS.contains(hit.getDamageSource().getDamageType());
    }

    /** The weapon of a kill, or empty when it is not a weapon kill (fists, a vanilla trident, a bare projectile). */
    private Optional<ItemStack> weaponOf(EntityDamageByEntityEvent hit, Player killer, ItemStack held) {
        Entity damager = hit.getDamager();
        if (damager instanceof Trident trident) {
            // A thrown Rune trident remembers itself; a vanilla one is no weapon.
            return killer.equals(trident.getShooter())
                    ? Optional.ofNullable(shotWeapon.apply(trident)).filter(swordLike)
                    : Optional.empty();
        }
        if (damager instanceof AbstractArrow arrow) {
            if (!killer.equals(arrow.getShooter())) {
                return Optional.empty();
            }
            ItemStack bow = shotWeapon.apply(arrow);
            if (bow == null) {
                bow = arrow.getWeapon();
            }
            return Optional.of(bow != null ? bow : held);
        }
        if (damager instanceof Firework rocket) {
            // A Rune crossbow's rocket counts for that crossbow; any other rocket is no weapon kill.
            return killer.equals(rocket.getShooter())
                    ? Optional.ofNullable(shotWeapon.apply(rocket))
                    : Optional.empty();
        }
        if (damager.equals(killer)) {
            // A weapon copy (Turret, Allay) comes first: its weapon counts, never the item in the hand. Its
            // arrow-type damage (beam, Storm Bow lightning) counts even with an empty hand.
            ItemStack copy = copyWeapon.get();
            if (copy != null) {
                return isLaser(hit, killer) || swordLike.test(copy) ? Optional.of(copy) : Optional.empty();
            }
        }
        if (damager.equals(killer) && isLaser(hit, killer) && !held.getType().isAir()) {
            return Optional.of(held);
        }
        if (damager.equals(killer) && swordLike.test(held)) {
            return Optional.of(held);
        }
        return Optional.empty();
    }

    /** A Rune sword, dagger, axe or trident, or the vanilla wooden sword (a Rune sword is built on it). */
    public static Predicate<ItemStack> swordLike(ItemRegistry items) {
        return stack -> stack.getType() == Material.WOODEN_SWORD
                || items.of(stack)
                        .flatMap(items::toolStats)
                        .map(ToolStats::kind)
                        .filter(kind -> kind == ToolKind.SWORD
                                || kind == ToolKind.DAGGER
                                || kind == ToolKind.AXE
                                || kind == ToolKind.TRIDENT)
                        .isPresent();
    }

    /** A Rune bow, crossbow or wand, or the vanilla bow and crossbow. */
    public static Predicate<ItemStack> bowLike(ItemRegistry items) {
        return stack -> stack.getType() == Material.BOW
                || stack.getType() == Material.CROSSBOW
                || items.of(stack)
                        .flatMap(items::toolStats)
                        .filter(stats -> stats.kind().isBowLike())
                        .isPresent();
    }
}
