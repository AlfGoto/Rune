package com.alfgoto.rune.gameplay.curses;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;

/**
 * The rules of the Vampire Rune: the heal of a hit, and the burn of the sun. Pure numbers and checks, so they are
 * tested alone. The listeners are in {@code content.runes.VampireModule}.
 */
public final class VampireCurse {

    /** Config {@code runes.vampire}. */
    public record Numbers(double heal, double healPerRank, double maxHeal, double burn, double burnPerRank) {

        /** The share of the damage that heals, in %. */
        public double healPercentAt(int rank) {
            return heal + (rank - 1) * healPerRank;
        }

        /** The damage the sun deals each second. */
        public double burnAt(int rank) {
            return burn + (rank - 1) * burnPerRank;
        }
    }

    private final Numbers numbers;

    public VampireCurse(Numbers numbers) {
        this.numbers = numbers;
    }

    public Numbers numbers() {
        return numbers;
    }

    /** The health a hit of {@code damage} gives at {@code rank}: a share of the damage, never over the cap. */
    public double healFor(int rank, double damage) {
        if (rank <= 0 || damage <= 0) {
            return 0;
        }
        return Math.min(numbers.maxHeal(), damage * numbers.healPercentAt(rank) / 100.0);
    }

    /** The highest Rank in the hotbar or offhand: Ranks of several weapons never add up. */
    public static int hotbarRank(ActiveEffects effects, Player player, String id) {
        int best = 0;
        for (ActiveEffects.HotbarTool tool : effects.hotbar(player)) {
            best = Math.max(best, (int) Math.round(Stacking.total(id, tool.sources())));
        }
        return best;
    }

    /** Daylight: Overworld, day, no rain, open sky above the head. Shade, night and rain are safe. */
    public static boolean daylight(boolean overworld, boolean day, boolean raining, boolean openSky) {
        return overworld && day && !raining && openSky;
    }

    public static boolean inDaylight(Player player) {
        World world = player.getWorld();
        Location eye = player.getEyeLocation();
        boolean open = eye.getBlockY() > world.getHighestBlockYAt(eye, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        return daylight(world.getEnvironment() == World.Environment.NORMAL, world.isDayTime(), world.hasStorm(), open);
    }

    /** Burns the player for one second at {@code rank}: true damage (Resistance and Fire Protection do nothing). Returns true if it burned. */
    public boolean burn(Player player, int rank) {
        if (rank <= 0
                || player.isDead()
                || player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR
                || !inDaylight(player)) {
            return false;
        }
        double damage = numbers.burnAt(rank);
        double health = player.getHealth();
        if (health > damage) {
            player.setHealth(health - damage);
            player.playHurtAnimation(0);
        } else {
            // The lethal hit goes through the real damage path so the death is a death; it ignores Resistance.
            player.damage(health + player.getAbsorptionAmount() + 1, DamageSource.builder(DamageType.GENERIC_KILL).build());
        }
        return true;
    }

    /** Heals the player, never over their max health. Returns the health given. */
    public static double heal(Player player, double amount) {
        double max = player.getAttribute(Attribute.MAX_HEALTH).getValue();
        double before = player.getHealth();
        double after = Math.min(max, before + amount);
        if (after > before) {
            player.setHealth(after);
        }
        return after - before;
    }
}
