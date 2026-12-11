package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.runes.HarvestWaveModule;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Cooldowns;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Harvest Moon click: a right-click (air or block; never while sneaking, the trigger does not fire then) harvests
 * every mature crop in the radius. A click with nothing to harvest costs no cooldown. Cooldown per player, in memory.
 */
final class HarvestMoonListener implements Listener {

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;
    private final AreaHarvest area;
    private final int height;
    private final int maxBlocks;
    private final Map<UUID, Long> readyAt = new HashMap<>();

    HarvestMoonListener(
            ItemRegistry items,
            ToolLoadout loadout,
            Predicate<ItemStack> isBroken,
            AreaHarvest area,
            int height,
            int maxBlocks) {
        this.items = items;
        this.loadout = loadout;
        this.isBroken = isBroken;
        this.area = area;
        this.height = height;
        this.maxBlocks = maxBlocks;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        readyAt.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onClick(RuneClickEvent event) {
        ItemStack tool = event.item();
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return;
        }
        var sources = loadout.sources(tool, player);
        int radius = (int) Stacking.total(HarvestMoonModule.EFFECT_ID, sources);
        if (radius < 1) {
            return;
        }
        long now = System.currentTimeMillis();
        long ready = readyAt.getOrDefault(player.getUniqueId(), 0L);
        if (ready > now) {
            double secondsLeft = Math.ceil((ready - now) / 100.0) / 10.0;
            items.of(tool).ifPresent(item -> player.sendActionBar(Component.translatable(
                            "rune.feedback.active_cooldown",
                            "%s is recharging: %ss",
                            Component.translatable(item.translationKey(), item.fallbackName()),
                            Component.text(String.valueOf(secondsLeft)))
                    .color(NamedTextColor.RED)));
            return;
        }
        var at = player.getLocation();
        List<Block> crops = HarvestWaveModule.scan(at.getBlock(), radius, height, maxBlocks);
        if (crops.isEmpty()) {
            player.sendActionBar(Component.translatable(
                            "rune.feedback.harvest_wave_none", "No mature crop within %s blocks", Component.text(radius))
                    .color(NamedTextColor.RED));
            return;
        }
        double cooldown = Stacking.total(HarvestMoonModule.COOLDOWN_ID, sources);
        readyAt.put(player.getUniqueId(), now + Math.round(Cooldowns.reduced(cooldown, loadout, tool) * 1000));
        area.harvest(player, crops, held -> items.of(held).isPresent() && !isBroken.test(held));
        player.getWorld().playSound(at, Sound.ITEM_CROP_PLANT, 1f, 0.6f);
        player.getWorld()
                .spawnParticle(Particle.SWEEP_ATTACK, at.clone().add(0, 0.5, 0), 16, radius / 3.0, 0.2, radius / 3.0, 0);
    }
}
