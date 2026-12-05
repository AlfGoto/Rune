package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Cooldowns;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.MultiBreak;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The Worldheart click (docs/jobs/mining.md): a right-click (in air or on a block) with a tool that has the {@code ore_pull} effect
 * pulls every outlined ore within the effect's value in blocks (16) straight into the inventory. Each ore is broken
 * as the player through {@link MultiBreak}: full Job XP, a Cache roll, Fortune/Smelt and tool wear. The drops go
 * into the inventory (what does not fit stays on the ground). Cooldown per player, in memory; with no outlined ore
 * in range nothing happens and there is no cooldown.
 */
public final class OrePull implements Listener {

    public static final String EFFECT_ID = "ore_pull";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final RevealedOres revealed;
    private final MultiBreak multiBreak;
    private final Predicate<ItemStack> isBroken;
    private final int maxOres;
    private final double cooldownSeconds;
    private final Map<UUID, Long> readyAt = new HashMap<>();
    /** Players whose pull is running: their block drops go to the inventory. */
    private final Set<UUID> pulling = new HashSet<>();

    public OrePull(
            ItemRegistry items,
            ToolLoadout loadout,
            RevealedOres revealed,
            MultiBreak multiBreak,
            Predicate<ItemStack> isBroken,
            double cooldownSeconds,
            int maxOres) {
        this.maxOres = Math.max(1, maxOres);
        this.items = items;
        this.loadout = loadout;
        this.revealed = revealed;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
        this.cooldownSeconds = cooldownSeconds;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        readyAt.remove(event.getPlayer().getUniqueId());
        pulling.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onClick(RuneClickEvent event) {
        ItemStack tool = event.item();
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return;
        }
        double radius = Stacking.total(EFFECT_ID, loadout.sources(tool, player));
        if (radius <= 0) {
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
        List<Block> ores = revealed.within(player, radius).stream()
                .filter(block -> StoneFamily.isOre(block.getType()))
                .limit(maxOres) // nearest first; the rest stay outlined
                .toList();
        if (ores.isEmpty()) {
            player.sendActionBar(Component.translatable("rune.feedback.no_revealed_ore", "No outlined ore in range")
                    .color(NamedTextColor.RED));
            return;
        }
        readyAt.put(
                player.getUniqueId(), now + Math.round(Cooldowns.reduced(cooldownSeconds, loadout, tool) * 1000));
        pulling.add(player.getUniqueId());
        try {
            multiBreak.breakAll(player, ores, held -> items.of(held).isPresent() && !isBroken.test(held));
        } finally {
            pulling.remove(player.getUniqueId());
        }
    }

    /** After Fortune and Smelt (HIGH): the drops of a pulled ore go into the inventory. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        if (!pulling.contains(event.getPlayer().getUniqueId())) {
            return;
        }
        // Same loop as Magnet: what fits leaves the event, a partly fitting drop keeps only the leftover.
        MagnetListener.pull(event.getPlayer().getInventory(), event.getItems().iterator(), true);
    }
}
