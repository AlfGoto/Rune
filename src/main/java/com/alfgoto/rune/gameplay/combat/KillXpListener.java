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
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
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

    private final KillXpSettings settings;
    private final RepeatGuard guard;
    private final ToDoubleFunction<Location> dangerAt;
    private final KillWeapon weapons;
    private final JobRegistry jobs;
    private final JobProgress progress;
    private final NamespacedKey spawnerKey;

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
        this(plugin, settings, dangerAt,
                new KillWeapon(swordLike, bowLike, copyWeapon, woundWeapon, shotWeapon, fireWeapon), jobs, progress);
    }

    /** {@code weapons} tells which weapon made a kill. */
    public KillXpListener(
            Plugin plugin,
            KillXpSettings settings,
            ToDoubleFunction<Location> dangerAt,
            KillWeapon weapons,
            JobRegistry jobs,
            JobProgress progress) {
        this.weapons = weapons;
        this.settings = settings;
        this.guard = new RepeatGuard(settings.repeatRules());
        this.dangerAt = dangerAt;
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
        if (killer == null || !(mob instanceof Mob) || IgnoredMobs.isIgnored(mob) || RewardlessMobs.isRewardless(mob)
                || killer.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        if (mob instanceof Slime slime && slime.getSize() < settings.slimeMinSize()) {
            return;
        }
        KillWeapon.Kill kill = weapons.of(mob, killer).orElse(null);
        if (kill == null) {
            return;
        }
        Optional<Job> job = jobs.registry().find(kill.ranged() ? ARCHERY : COMBAT);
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
                        killer, job.get(), xp, mob.getLocation(), kill.weapon(), mob.getType(),
                        !fromSpawner && repeat >= 1.0,
                        KillXp.share(settings, fromSpawner, repeat)));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        guard.forget(event.getPlayer().getUniqueId());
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
