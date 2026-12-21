package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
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
import org.bukkit.entity.AbstractArrow;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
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
 * dagger, axe, or the vanilla wooden sword) gives Combat XP, an arrow gives Archery XP. The XP grows with the Danger
 * Level. A mob from a spawner and repeated kills in one spot give less.
 */
public final class KillXpListener implements Listener {

    /** Job ids (registered by {@code content.jobs.CombatJobsModule}). */
    public static final String COMBAT = "combat";

    public static final String ARCHERY = "archery";

    private final KillXpSettings settings;
    private final KillFarmGuard guard;
    private final ToDoubleFunction<Location> dangerAt;
    private final Predicate<ItemStack> swordLike;
    private final JobRegistry jobs;
    private final JobProgress progress;
    private final NamespacedKey spawnerKey;
    private final Supplier<ItemStack> copyWeapon;
    private final Supplier<ItemStack> woundWeapon;
    private final Function<Entity, ItemStack> arrowCopyWeapon;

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

    /** {@code arrowCopyWeapon} gives the weapon of the copy that shot an arrow (a bow Turret), or null. */
    public KillXpListener(
            Plugin plugin,
            KillXpSettings settings,
            ToDoubleFunction<Location> dangerAt,
            Predicate<ItemStack> swordLike,
            JobRegistry jobs,
            JobProgress progress,
            Supplier<ItemStack> copyWeapon,
            Supplier<ItemStack> woundWeapon,
            Function<Entity, ItemStack> arrowCopyWeapon) {
        this.arrowCopyWeapon = arrowCopyWeapon;
        this.copyWeapon = copyWeapon;
        this.woundWeapon = woundWeapon;
        this.settings = settings;
        this.guard = new KillFarmGuard(settings);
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
        if (!(mob.getLastDamageCause() instanceof EntityDamageByEntityEvent hit)) {
            return;
        }
        ItemStack held = killer.getInventory().getItemInMainHand();
        ItemStack wound = woundWeapon.get();
        boolean byWound = wound != null && !wound.getType().isAir() && hit.getDamager().equals(killer);
        Optional<ItemStack> weapon = byWound ? Optional.of(wound) : weaponOf(hit, killer, held);
        if (weapon.isEmpty()) {
            return;
        }
        // A laser shot (wand or Laser Rune) is an arrow-type hit caused by the player: it counts for Archery.
        // A Wither wound counts for the family of the weapon that made it, not the item in hand.
        boolean arrow = byWound
                ? !swordLike.test(wound)
                : hit.getDamager() instanceof AbstractArrow || isLaser(hit, killer);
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

    /** The weapon of a kill, or empty when it is not a weapon kill (fists, a trident, a bare projectile). */
    private Optional<ItemStack> weaponOf(EntityDamageByEntityEvent hit, Player killer, ItemStack held) {
        Entity damager = hit.getDamager();
        if (damager instanceof AbstractArrow arrow && !(arrow instanceof Trident)) {
            if (!killer.equals(arrow.getShooter())) {
                return Optional.empty();
            }
            ItemStack bow = arrowCopyWeapon.apply(arrow);
            if (bow == null) {
                bow = arrow.getWeapon();
            }
            return Optional.of(bow != null ? bow : held);
        }
        if (damager.equals(killer) && isLaser(hit, killer)) {
            // A copy's arrow-type damage (Arrow Rain's beams, a turret's Storm Bow lightning) counts for the
            // copy's weapon, even with an empty hand or a changed item.
            ItemStack copy = copyWeapon.get();
            ItemStack used = copy != null ? copy : held;
            if (!used.getType().isAir()) {
                return Optional.of(used);
            }
        }
        if (damager.equals(killer)) {
            ItemStack copy = copyWeapon.get();
            if (copy != null) {
                return swordLike.test(copy) ? Optional.of(copy) : Optional.empty();
            }
        }
        if (damager.equals(killer) && swordLike.test(held)) {
            return Optional.of(held);
        }
        return Optional.empty();
    }

    /** A Rune sword, dagger or axe, or the vanilla wooden sword (a Rune sword is built on it). */
    public static Predicate<ItemStack> swordLike(ItemRegistry items) {
        return stack -> stack.getType() == Material.WOODEN_SWORD
                || items.of(stack)
                        .flatMap(items::toolStats)
                        .map(ToolStats::kind)
                        .filter(kind -> kind == ToolKind.SWORD || kind == ToolKind.DAGGER || kind == ToolKind.AXE)
                        .isPresent();
    }
}
