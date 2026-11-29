package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.Comparator;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * The Worldheart Trait (docs/jobs/mining.md): every ore the player mines pings a sonar around the block that
 * outlines every ore within the effect's value in blocks (24). Only the player's own break pings (an ore broken by
 * an effect such as the 5x5 or the pull does not ping again). It only fires an {@link OreRevealEvent}.
 */
public final class OrePing implements Listener {

    public static final String EFFECT_ID = "ore_ping";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final int ticks;
    private final int maxOres;

    public OrePing(ItemRegistry items, ToolLoadout loadout, int seconds, int maxOres) {
        this.maxOres = Math.max(1, maxOres);
        this.items = items;
        this.loadout = loadout;
        this.ticks = Math.max(1, seconds) * 20;
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        if (event.cause() != BreakCause.TOOL
                || !StoneFamily.isOre(event.block().getType())
                || items.of(event.item()).isEmpty()) {
            return;
        }
        int radius = (int) Math.floor(Stacking.total(EFFECT_ID, loadout.sources(event.item(), event.player())));
        if (radius < 1) {
            return;
        }
        Block origin = event.block();
        // Nearest first, capped: one entity per outlined ore is spawned on the main thread.
        List<Block> ores = OreScan.find(origin, radius).stream()
                .sorted(Comparator.comparingDouble((Block b) -> b.getLocation().distanceSquared(origin.getLocation())))
                .limit(maxOres)
                .toList();
        if (!ores.isEmpty()) {
            event.player().getServer().getPluginManager().callEvent(new OreRevealEvent(event.player(), ores, ticks));
        }
    }
}
