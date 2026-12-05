package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.MultiBreak;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * The Sandworm Trait (docs/jobs/excavation.md): a right-click (in air or on a block) digs a 3x3 tunnel, a set
 * number of blocks long, in the direction the player looks (the strongest axis). Only blocks a shovel mines are
 * taken. Blocks go through {@link MultiBreak} (full Job XP, Cache roll, tool wear, Finds at the area multiplier)
 * and their drops go straight to the inventory. Cooldown per player, in memory. Sneaking = plain tool (the click
 * never reaches this listener).
 */
final class SandwormListener implements Listener {

    /** The Trait flag: on/off. */
    static final String EFFECT_ID = "sandworm";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final MultiBreak multiBreak;
    private final Predicate<ItemStack> isBroken;
    private final int length;
    private final long cooldownMillis;
    private final Map<UUID, Long> readyAt = new HashMap<>();
    /** Players whose tunnel is being dug right now: their drops are pulled to the inventory. */
    private final Set<UUID> digging = new HashSet<>();

    SandwormListener(
            ItemRegistry items,
            ToolLoadout loadout,
            MultiBreak multiBreak,
            Predicate<ItemStack> isBroken,
            int length,
            double cooldownSeconds) {
        this.items = items;
        this.loadout = loadout;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
        this.length = length;
        this.cooldownMillis = Math.round(cooldownSeconds * 1000);
    }

    /** Whether the tool has the tunnel: a right-click on a block must not path it, even on cooldown. */
    boolean hasTunnel(Player player, ItemStack tool) {
        return items.of(tool).isPresent()
                && !isBroken.test(tool)
                && Stacking.total(EFFECT_ID, loadout.sources(tool, player)) > 0;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        readyAt.remove(event.getPlayer().getUniqueId());
        digging.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onClick(RuneClickEvent event) {
        ItemStack tool = event.item();
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || !hasTunnel(player, tool)) {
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
        readyAt.put(player.getUniqueId(), now + cooldownMillis);
        List<Block> tunnel = tunnel(player, length);
        digging.add(player.getUniqueId());
        try {
            multiBreak.breakAll(player, tunnel, held -> items.of(held).isPresent() && !isBroken.test(held));
        } finally {
            digging.remove(player.getUniqueId());
        }
    }

    // After Fortune and Smelt (HIGH), so the changed drops are the ones pulled.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        if (digging.contains(event.getPlayer().getUniqueId())) {
            MagnetListener.pull(event.getPlayer().getInventory(), event.getItems().iterator(), true);
        }
    }

    /**
     * The shovel blocks of the 3x3 tunnel, nearest first. It runs along the axis the player looks along most. A
     * level tunnel is centered one block above the player's feet (so it opens the head height too), starting in
     * front of them; an up tunnel starts above the head, a down tunnel under the feet.
     */
    static List<Block> tunnel(Player player, int length) {
        BlockFace face = lookFace(player.getEyeLocation().getDirection());
        Block feet = player.getLocation().getBlock();
        Block start = face.getModY() == 0 ? feet.getRelative(BlockFace.UP) : feet;
        if (face.getModY() == 1) {
            start = start.getRelative(BlockFace.UP);
        }
        List<Block> blocks = new ArrayList<>();
        for (int i = 1; i <= length; i++) {
            Block center = start.getRelative(face.getModX() * i, face.getModY() * i, face.getModZ() * i);
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    int dx = face.getModX() != 0 ? 0 : a;
                    int dy = face.getModY() != 0 ? 0 : (face.getModX() != 0 ? a : b);
                    int dz = face.getModZ() != 0 ? 0 : b;
                    Block block = center.getRelative(dx, dy, dz);
                    if (isShovelBlock(block)) {
                        blocks.add(block);
                    }
                }
            }
        }
        return blocks;
    }

    /** A block a shovel mines: no air, fluids or unbreakable blocks (bedrock...). */
    static boolean isShovelBlock(Block block) {
        return Tag.MINEABLE_SHOVEL.isTagged(block.getType()) && block.getType().getHardness() >= 0;
    }

    /** The side the player looks towards: the strongest axis of the look. */
    static BlockFace lookFace(Vector look) {
        double x = Math.abs(look.getX());
        double y = Math.abs(look.getY());
        double z = Math.abs(look.getZ());
        if (y >= x && y >= z) {
            return look.getY() > 0 ? BlockFace.UP : BlockFace.DOWN;
        }
        if (x >= z) {
            return look.getX() > 0 ? BlockFace.EAST : BlockFace.WEST;
        }
        return look.getZ() > 0 ? BlockFace.SOUTH : BlockFace.NORTH;
    }
}
