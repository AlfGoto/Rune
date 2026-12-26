package com.alfgoto.rune.gameplay.bearers;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.jspecify.annotations.Nullable;

/**
 * The Reward of a Rune Bearer (docs/rune-bearers/reward.md): each player who hurt it in the last window gets their own
 * copy of its Rune, at its Rank. Nothing else about the kill changes.
 */
public final class BearerReward {

    /** The prefix of the effect id of the look; the Rarity id follows. */
    public static final String EFFECT_PREFIX = "rune_bearer_reward_";

    private final RuneRegistry runes;
    private final long windowTicks;
    private final LongSupplier clock;
    private final Map<UUID, Map<UUID, Long>> hurt = new HashMap<>();

    public BearerReward(RuneRegistry runes, int windowSeconds, LongSupplier clock) {
        this.runes = runes;
        this.windowTicks = windowSeconds * 20L;
        this.clock = clock;
    }

    /**
     * A Bearer took damage. {@code damager} is what hit it (a player, or a projectile of one); {@code credited} is
     * the player behind a hit with no damager (fire, a Wither wound). Both may be null.
     */
    public void hurt(Entity bearer, @Nullable Entity damager, @Nullable Player credited) {
        Player who = credited;
        if (damager instanceof Player player) {
            who = player;
        } else if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            who = shooter;
        }
        if (who != null && RuneBearers.isBearer(bearer)) {
            hurt.computeIfAbsent(bearer.getUniqueId(), id -> new HashMap<>()).put(who.getUniqueId(), clock.getAsLong());
        }
    }

    /** The mob is gone without a reward (unloaded). */
    public void forget(Entity entity) {
        hurt.remove(entity.getUniqueId());
    }

    /** A Bearer died: everyone who helped in time gets the Rune. Returns how many players got one. */
    public int died(LivingEntity bearer) {
        Map<UUID, Long> helpers = hurt.remove(bearer.getUniqueId());
        String runeId = RuneBearers.runeOf(bearer).orElse(null);
        Rune rune = runeId == null ? null : runes.find(runeId).orElse(null);
        if (helpers == null || rune == null) {
            return 0;
        }
        int rank = Math.max(1, RuneBearers.rankOf(bearer));
        long now = clock.getAsLong();
        int given = 0;
        for (Map.Entry<UUID, Long> helper : helpers.entrySet()) {
            Player player = Bukkit.getPlayer(helper.getKey());
            if (player == null || now - helper.getValue() > windowTicks) {
                continue;
            }
            GiveSubcommand.give(player, runes.create(rune, rank));
            EffectUsedEvent.fire(player, EFFECT_PREFIX + rune.rarity().id(), player.getLocation(), List.of(), 0);
            given++;
        }
        return given;
    }
}
