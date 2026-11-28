package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * The Warden Pickaxe Trait (docs/jobs/mining.md): every ore the player breaks pings a sonar that outlines all ores
 * within a radius. The effect value is the radius in blocks (16). It only fires an {@link OreRevealEvent}: the
 * Visuals family draws the outline, so nothing in the world changes.
 */
public final class SonarListener implements Listener {

    public static final String EFFECT_ID = "warden_sonar";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final int ticks;
    /** Last server tick each player pinged: at most one scan (33^3 blocks) per player per tick. */
    private final Map<UUID, Integer> lastPing = new HashMap<>();

    public SonarListener(ItemRegistry items, ToolLoadout loadout, int seconds) {
        this.items = items;
        this.loadout = loadout;
        this.ticks = Math.max(1, seconds) * 20;
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        Block broken = event.block();
        if (!StoneFamily.isOre(broken.getType()) || items.of(event.item()).isEmpty()) {
            return;
        }
        double value = Stacking.total(EFFECT_ID, loadout.sources(event.item(), event.player()));
        int radius = (int) Math.min(DetectionSettings.MAX_RADIUS, Math.floor(value));
        if (radius < 1) {
            return;
        }
        int now = event.player().getServer().getCurrentTick();
        Integer last = lastPing.put(event.player().getUniqueId(), now);
        if (last != null && last == now) {
            return;
        }
        // The broken ore is still in the world at this point, but it is about to disappear: no outline for it.
        List<Block> ores = OreScan.find(broken, radius).stream()
                .filter(ore -> !ore.equals(broken))
                .toList();
        if (!ores.isEmpty()) {
            event.player().getServer().getPluginManager().callEvent(new OreRevealEvent(event.player(), ores, ticks));
        }
    }
}
