package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.drops.DropPipeline;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * The Worldheart click (docs/jobs/mining.md): a right-click (in air or on a block) with a tool that has the {@code ore_pull} effect
 * pulls every outlined ore within the effect's value in blocks (16) straight into the inventory. Each ore is broken
 * as the player through {@link BlockBreaker}: full Job XP, a Cache roll, Fortune/Smelt and tool wear. The drops go
 * into the inventory (what does not fit stays on the ground). Cooldown per player, in memory; with no outlined ore
 * in range nothing happens and there is no cooldown.
 */
public final class OrePull implements Listener {

    public static final String EFFECT_ID = "ore_pull";

    private static final String COOLDOWN_KEY = "trait:ore_pull";

    private final ItemRegistry items;
    private final ActiveEffects active;
    private final RevealedOres revealed;
    private final BlockBreaker multiBreak;
    private final Predicate<ItemStack> isBroken;
    private final int maxOres;
    private final double cooldownSeconds;
    private final CooldownService cooldowns;
    private final DropPipeline pipeline;
    private final Echoes echoes;

    public OrePull(
            ItemRegistry items,
            ActiveEffects active,
            CooldownService cooldowns,
            RevealedOres revealed,
            BlockBreaker multiBreak,
            DropPipeline pipeline,
            Predicate<ItemStack> isBroken,
            double cooldownSeconds,
            int maxOres,
            Echoes echoes) {
        this.echoes = echoes;
        this.maxOres = Math.max(1, maxOres);
        this.items = items;
        this.active = active;
        this.cooldowns = cooldowns;
        this.revealed = revealed;
        this.multiBreak = multiBreak;
        this.pipeline = pipeline;
        this.isBroken = isBroken;
        this.cooldownSeconds = cooldownSeconds;
    }

    @EventHandler
    public void onClick(RuneClickEvent event) {
        ItemStack tool = event.item();
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return;
        }
        double radius = Stacking.total(EFFECT_ID, active.tool(player));
        if (radius <= 0) {
            return;
        }
        if (cooldowns.blocked(player, COOLDOWN_KEY, tool)) {
            return;
        }
        if (!pull(player, radius, true)) {
            return;
        }
        cooldowns.start(player, COOLDOWN_KEY, cooldownSeconds);
        echoes.fired(player, () -> {
            double again = Stacking.total(EFFECT_ID, active.tool(player));
            return again > 0 && pull(player, again, false);
        });
    }

    /** Pulls the outlined ores in range (free: the cooldown is started by the click). False when there is none. */
    private boolean pull(Player player, double radius, boolean message) {
        List<Block> ores = revealed.within(player, radius).stream()
                .filter(block -> StoneFamily.isOre(block))
                .limit(maxOres) // nearest first; the rest stay outlined
                .toList();
        if (ores.isEmpty()) {
            if (message) {
                player.sendActionBar(Component.translatable("rune.feedback.no_revealed_ore", "No outlined ore in range")
                        .color(NamedTextColor.RED));
            }
            return false;
        }
        EffectUsedEvent.fire(player, EFFECT_ID, player.getLocation().add(0, 1, 0), ores, radius);
        // The drops of a pulled ore go into the inventory (Route stage of the DropPipeline).
        pipeline.withInventoryRoute(player, () ->
                multiBreak.breakAll(player, ores));
        return true;
    }
}
