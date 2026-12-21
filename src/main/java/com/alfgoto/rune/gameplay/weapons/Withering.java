package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Damage over time on mobs (docs/jobs/combat-archery.md, Q9/Q40): the Wither Rune and later the Fang Dagger call
 * {@link #wither}. <b>One loop for every withering mob</b>, once a second, started with the first wound and stopped
 * with the last: no task per hit.
 *
 * <p>The damage is {@code MAGIC} caused by the player: kills still count for the player, the weapon damage Runes
 * (which only touch {@code ENTITY_ATTACK}) never multiply it again, and it never makes a new wither.
 */
public final class Withering {

    /** Effect id of the Wither Rune; also the look in {@code EffectPresets}. */
    public static final String WITHER = "wither";

    private static final long PERIOD_TICKS = 20;

    private final JavaPlugin plugin;
    private final WitherWounds<UUID> wounds = new WitherWounds<>();
    private final Map<UUID, LivingEntity> mobs = new HashMap<>();
    private final Map<UUID, UUID> sources = new HashMap<>();
    private final Map<UUID, ItemStack> weapons = new HashMap<>();
    private ItemStack hurting;
    private BukkitTask loop;

    public Withering(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** The mob takes {@code total} damage again over {@code seconds}; stacks with the wounds it already has. */
    public void wither(LivingEntity mob, Player source, double total, int seconds) {
        wither(mob, source, total, seconds, source.getInventory().getItemInMainHand());
    }

    /** Same, for a wound made by {@code weapon} (a weapon copy's sword, not what the player holds now). */
    public void wither(LivingEntity mob, Player source, double total, int seconds, ItemStack weapon) {
        if (total <= 0 || seconds <= 0 || mob.isDead() || mob.getHealth() <= 0 || mob instanceof Player) {
            return;
        }
        wounds.add(mob.getUniqueId(), total, seconds);
        mobs.put(mob.getUniqueId(), mob);
        sources.put(mob.getUniqueId(), source.getUniqueId());
        weapons.put(mob.getUniqueId(), weapon.clone());
        if (loop == null) {
            loop = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, PERIOD_TICKS, PERIOD_TICKS);
        }
    }

    /**
     * The weapon whose wound is hurting a mob right now (only while {@link #tick} deals the damage), or null. The kill
     * XP reads it: the wound's weapon decides the Job, not the item in the player's hand.
     */
    public ItemStack hurtingWeapon() {
        return hurting;
    }

    private void tick() {
        wounds.forEachMob(id -> {
            LivingEntity mob = mobs.get(id);
            if (mob == null || !mob.isValid() || mob.isDead()) {
                forget(id);
            }
        });
        wounds.tick((id, damage) -> {
            LivingEntity mob = mobs.get(id);
            if (mob == null) {
                return;
            }
            Player source = Bukkit.getPlayer(sources.get(id));
            DamageSource.Builder builder = DamageSource.builder(DamageType.MAGIC);
            if (source != null) {
                builder.withCausingEntity(source).withDirectEntity(source);
            }
            hurting = weapons.get(id);
            try {
                mob.damage(damage, builder.build());
            } finally {
                hurting = null;
            }
            if (source != null) {
                EffectUsedEvent.fire(source, WITHER, mob.getLocation().add(0, mob.getHeight() / 2, 0), List.of(), 0);
            }
            if (wounds.perSecond(id) <= 0) {
                forget(id);
            }
        });
        if (wounds.isEmpty()) {
            stop();
        }
    }

    private void forget(UUID id) {
        wounds.remove(id);
        mobs.remove(id);
        sources.remove(id);
        weapons.remove(id);
    }

    private void stop() {
        if (loop != null) {
            loop.cancel();
            loop = null;
        }
    }

    /** Stops everything (plugin disable). */
    public void clear() {
        stop();
        wounds.clear();
        mobs.clear();
        sources.clear();
        weapons.clear();
    }
}
