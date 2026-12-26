package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.runes.HarvestWaveModule;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Activation;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.runes.RelicUse;
import java.util.List;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Harvest Moon click: a right-click (air or block; never while sneaking, the trigger does not fire then) harvests
 * every mature crop in the radius. A click with nothing to harvest costs no cooldown. Cooldown per player, in memory.
 */
final class HarvestMoonListener implements Activations.ClickSource {

    private static final String COOLDOWN_KEY = "trait:harvest_moon";

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final Predicate<ItemStack> isBroken;
    private final AreaHarvest area;
    private final int height;
    private final int maxBlocks;

    HarvestMoonListener(
            ItemRegistry items,
            ActiveEffects effects,
            Predicate<ItemStack> isBroken,
            AreaHarvest area,
            int height,
            int maxBlocks) {
        this.items = items;
        this.effects = effects;
        this.isBroken = isBroken;
        this.area = area;
        this.height = height;
        this.maxBlocks = maxBlocks;
    }

    @Override
    public List<Activation> uses(RuneClickEvent event) {
        ItemStack tool = event.item();
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return List.of();
        }
        var sources = effects.tool(player);
        int radius = (int) Stacking.total(HarvestMoonModule.EFFECT_ID, sources);
        if (radius < 1) {
            return List.of();
        }
        double cooldown = Stacking.total(HarvestMoonModule.COOLDOWN_ID, sources);
        return List.of(RelicUse.of(items, tool, COOLDOWN_KEY, cooldown, () -> harvest(player, radius, true), () -> {
            int again = (int) Stacking.total(HarvestMoonModule.EFFECT_ID, effects.tool(player));
            return again >= 1 && harvest(player, again, false);
        }));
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
