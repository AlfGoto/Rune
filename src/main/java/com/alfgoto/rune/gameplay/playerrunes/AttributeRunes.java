package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;

/**
 * Vitality (extra max health), Swiftness (faster movement), Growth and Shrink (player size): attribute
 * modifiers with their own keys, so they never fight the attributes of {@code HeldTraits}.
 * They are set again a few times a second, on join and on respawn, so a changed Loadout or armor shows
 * at once and removing the Rune removes the modifier.
 * Lowering max health clamps the current health.
 */
public final class AttributeRunes implements Listener {

    private static final String VITALITY = "vitality";
    private static final String SWIFTNESS = "swiftness";
    private static final String SCALE = "scale";

    private final Plugin plugin;
    private final ActiveEffects effects;
    private final AttributeLayers layers;

    /** Lowest (-90%) and highest (+1500%, scale 16, the vanilla max of {@code Attribute.SCALE}) scale modifier. */
    static final double MIN_SCALE_MODIFIER = -0.9;

    static final double MAX_SCALE_MODIFIER = 15;

    /** More size from other Runes (0.25 = +25%): they join the Growth and Shrink sum, so the same limits hold. */
    private final List<ToDoubleFunction<Player>> scaleBonuses = new ArrayList<>();

    public AttributeRunes(Plugin plugin, ActiveEffects effects) {
        this.plugin = plugin;
        this.effects = effects;
        this.layers = new AttributeLayers(plugin);
    }

    /** Adds a size bonus (0.25 = +25%) that counts with Growth and Shrink, inside their limits (Colossus). */
    public void addScaleBonus(ToDoubleFunction<Player> bonus) {
        scaleBonuses.add(bonus);
    }

    /** Sets the modifiers of {@code player} from the Runes they have now. */
    public void apply(Player player) {
        List<Stacking.Source> sources = effects.sources(player);
        double health = Math.max(0, Stacking.total(PlayerRuneIds.VITALITY, sources));
        double speed = Math.max(0, Stacking.total(PlayerRuneIds.SWIFTNESS, sources)) / 100;
        layers.set(player, Attribute.MAX_HEALTH, VITALITY, health, AttributeModifier.Operation.ADD_NUMBER);
        layers.set(player, Attribute.MOVEMENT_SPEED, SWIFTNESS, speed, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        // Size: Growth minus Shrink, clamped.
        // Only the size changes (reach, step height, speed and jump do not follow).
        layers.set(
                player, Attribute.SCALE, SCALE, scaleModifier(player, sources), AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        if (max != null && player.getHealth() > max.getValue()) {
            player.setHealth(max.getValue());
        }
    }

    /** The size modifier {@code player} has now (0.3 = +30%): Growth minus Shrink, clamped. */
    public double scaleModifier(Player player) {
        return scaleModifier(player, effects.sources(player));
    }

    private double scaleModifier(Player player, List<Stacking.Source> sources) {
        double growth = Stacking.total(PlayerRuneIds.GROWTH, sources);
        double shrink = Stacking.total(PlayerRuneIds.SHRINK, sources);
        double extra = 0;
        for (ToDoubleFunction<Player> bonus : scaleBonuses) {
            extra += bonus.applyAsDouble(player);
        }
        return clampScale((growth - shrink) / 100 + extra);
    }

    /** The scale modifier (0.3 = +30%), kept between -90% and +1500%. */
    public static double clampScale(double modifier) {
        return Math.max(MIN_SCALE_MODIFIER, Math.min(MAX_SCALE_MODIFIER, modifier));
    }

    /** Removes all modifiers from every online player (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            layers.clear(player, Attribute.MAX_HEALTH, VITALITY);
            layers.clear(player, Attribute.MOVEMENT_SPEED, SWIFTNESS);
            layers.clear(player, Attribute.SCALE, SCALE);
            AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
            if (max != null && player.getHealth() > max.getValue()) {
                player.setHealth(max.getValue());
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        apply(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                apply(player);
            }
        });
    }
}
