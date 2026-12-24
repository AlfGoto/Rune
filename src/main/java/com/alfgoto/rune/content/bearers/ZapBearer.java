package com.alfgoto.rune.content.bearers;

import com.alfgoto.rune.gameplay.bearers.BearerAbility;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiPredicate;
import org.bukkit.GameMode;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/**
 * Zap on a Rune Bearer (docs/rune-bearers.md): zaps the nearest player in range that it can see. Only players are
 * ever picked. A neutral mob only zaps while it is angry at a player.
 */
final class ZapBearer implements BearerAbility {

    static final String ID = "zap";

    /** Numbers of config {@code zap-bearer}. */
    record Settings(
            double range, int periodTicks, double damagePerRank, Set<String> cannotCarry, Set<String> angryOnly) {}

    /** How the damage is dealt. */
    @FunctionalInterface
    interface Hit {
        void hit(Mob bearer, Player target, double damage);
    }

    private final Settings settings;
    private final BiPredicate<Mob, Player> sees;
    private final Hit hit;

    ZapBearer(Settings settings) {
        this(settings, Mob::hasLineOfSight, ZapBearer::zap);
    }

    ZapBearer(Settings settings, BiPredicate<Mob, Player> sees, Hit hit) {
        this.settings = settings;
        this.sees = sees;
        this.hit = hit;
    }

    @Override
    public String runeId() {
        return ID;
    }

    @Override
    public boolean canCarry(Mob mob) {
        return !settings.cannotCarry().contains(typeId(mob));
    }

    /** A husk: it does not burn in daylight. */
    @Override
    public EntityType testMob() {
        return EntityType.HUSK;
    }

    @Override
    public int periodTicks() {
        return settings.periodTicks();
    }

    @Override
    public void act(Mob bearer, int rank) {
        if (settings.angryOnly().contains(typeId(bearer)) && !(bearer.getTarget() instanceof Player)) {
            return;
        }
        var from = bearer.getLocation();
        List<Player> players = bearer.getWorld().getPlayers().stream()
                .filter(player -> !player.isDead()
                        && (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE))
                .toList();
        List<Player> seen =
                ZapTargets.within(players, player -> player.getLocation().distanceSquared(from), settings.range())
                        .stream()
                        .filter(player -> sees.test(bearer, player))
                        .toList();
        ZapTargets.nearest(seen, player -> player.getLocation().distanceSquared(from), 1)
                .forEach(player -> hit.hit(bearer, player, rank * settings.damagePerRank()));
    }

    private static String typeId(Mob mob) {
        return mob.getType().name().toLowerCase(Locale.ROOT);
    }

    private static void zap(Mob bearer, Player target, double damage) {
        // The preset draws the arc between the player and the event center (the Bearer).
        EffectUsedEvent.fire(target, "rune_bearer_zap", bearer.getEyeLocation(), List.of(), 0);
        target.damage(
                damage,
                DamageSource.builder(DamageType.LIGHTNING_BOLT)
                        .withCausingEntity(bearer)
                        .withDirectEntity(bearer) // Paper refuses a causing entity alone
                        .build());
    }
}
