package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.plugin.Plugin;

/**
 * The four Verdant Traits (D8), each read with {@link ActiveEffects#total} (one piece gives each, so no Stacking
 * question). Values come from config ({@code traits.verdant_<piece>.<rarity>}); only the regeneration beat is a constant.
 * <ul>
 *   <li>helmet {@link #FOOD_HEAL}: HP healed when you finish eating
 *   <li>chestplate {@link #REGEN}: HP regenerated per 10 s, always on
 *   <li>leggings {@link #HUNGER_SAVE}: % chance a hunger loss is cancelled
 *   <li>boots {@link #FOOD_SATURATION}: extra saturation when you finish eating
 * </ul>
 * Looks: the {@code verdant_*} presets of Visuals, through {@link EffectUsedEvent}.
 */
final class VerdantListener implements Listener {

    static final String FOOD_HEAL = "verdant_food_heal";
    static final String REGEN = "verdant_regen";
    static final String HUNGER_SAVE = "verdant_hunger_save";
    static final String FOOD_SATURATION = "verdant_food_saturation";

    /** The regeneration beat: once a second. {@code REGEN} is HP per 10 s, so a beat heals a tenth of it. */
    static final int REGEN_TICKS = 20;

    private final Plugin plugin;
    private final ActiveEffects effects;

    VerdantListener(Plugin plugin, ActiveEffects effects) {
        this.plugin = plugin;
        this.effects = effects;
    }

    /** Heartbeat: the chestplate's Regeneration. Nothing for a full-health player. */
    void regenerate(Player player, ActiveEffects active) {
        double perTenSeconds = active.total(player, REGEN);
        if (perTenSeconds <= 0 || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        double max = player.getAttribute(Attribute.MAX_HEALTH).getValue();
        if (player.getHealth() >= max) {
            return;
        }
        player.setHealth(Math.min(max, player.getHealth() + perTenSeconds / 10.0));
        EffectUsedEvent.fire(player, REGEN, player.getLocation(), List.of(), 0);
    }

    /** Helmet and boots: finishing an edible item heals and saturates. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        if (!event.getItem().getType().isEdible()) {
            return;
        }
        Player player = event.getPlayer();
        double heal = effects.total(player, FOOD_HEAL);
        double saturation = effects.total(player, FOOD_SATURATION);
        if (heal <= 0 && saturation <= 0) {
            return;
        }
        // The food itself is added after this event: apply on the next tick so the bonus lands on top of it.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || player.isDead()) {
                return;
            }
            if (heal > 0) {
                double max = player.getAttribute(Attribute.MAX_HEALTH).getValue();
                player.setHealth(Math.min(max, player.getHealth() + heal));
            }
            if (saturation > 0) {
                // Saturation never goes above the food level (vanilla rule).
                player.setSaturation((float) Math.min(player.getFoodLevel(), player.getSaturation() + saturation));
            }
            EffectUsedEvent.fire(player, FOOD_HEAL, player.getLocation(), List.of(), 0);
        });
    }

    /** Leggings: some hunger losses never happen. Eating (a rise) is never touched. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || event.getFoodLevel() >= player.getFoodLevel()) {
            return;
        }
        double chance = effects.total(player, HUNGER_SAVE);
        if (chance > 0 && ThreadLocalRandom.current().nextDouble() * 100 < chance) {
            event.setCancelled(true);
            EffectUsedEvent.fire(player, HUNGER_SAVE, player.getLocation(), List.of(), 0);
        }
    }
}
