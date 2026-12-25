package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.runes.HarvestWaveModule;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Echoes;
import java.util.List;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Harvest Moon click: a right-click (air or block; never while sneaking, the trigger does not fire then) harvests
 * every mature crop in the radius. A click with nothing to harvest costs no cooldown. Cooldown per player, in memory.
 */
final class HarvestMoonListener implements Listener {

    private static final String COOLDOWN_KEY = "trait:harvest_moon";

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final Predicate<ItemStack> isBroken;
    private final AreaHarvest area;
    private final int height;
    private final int maxBlocks;
    private final CooldownService cooldowns;
    private final Echoes echoes;

    HarvestMoonListener(
            ItemRegistry items,
            ActiveEffects effects,
            CooldownService cooldowns,
            Predicate<ItemStack> isBroken,
            AreaHarvest area,
            int height,
            int maxBlocks,
            Echoes echoes) {
        this.echoes = echoes;
        this.items = items;
        this.effects = effects;
        this.cooldowns = cooldowns;
        this.isBroken = isBroken;
        this.area = area;
        this.height = height;
        this.maxBlocks = maxBlocks;
    }

    @EventHandler
    public void onClick(RuneClickEvent event) {
        ItemStack tool = event.item();
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return;
        }
        var sources = effects.tool(player);
        int radius = (int) Stacking.total(HarvestMoonModule.EFFECT_ID, sources);
        if (radius < 1) {
            return;
        }
        if (cooldowns.blocked(player, COOLDOWN_KEY, tool)) {
            return;
        }
        if (!harvest(player, radius, true)) {
            return;
        }
        double cooldown = Stacking.total(HarvestMoonModule.COOLDOWN_ID, sources);
        cooldowns.start(player, COOLDOWN_KEY, cooldown);
        echoes.fired(player, () -> {
            int again = (int) Stacking.total(HarvestMoonModule.EFFECT_ID, effects.tool(player));
            return again >= 1 && harvest(player, again, false);
        });
    }

    /** Harvests the mature crops around the player. Without any, the click (not the echo) tells why. */
    private boolean harvest(Player player, int radius, boolean message) {
        var at = player.getLocation();
        List<Block> crops = HarvestWaveModule.scan(at.getBlock(), radius, height, maxBlocks);
        if (crops.isEmpty()) {
            if (message) {
                player.sendActionBar(Component.translatable(
                                "rune.feedback.harvest_wave_none", "No mature crop within %s blocks", Component.text(radius))
                        .color(NamedTextColor.RED));
            }
            return false;
        }
        area.harvest(player, crops);
        EffectUsedEvent.fire(player, HarvestMoonModule.EFFECT_ID, at, List.of(), radius);
        return true;
    }
}
