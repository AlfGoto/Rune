package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.ActiveRuneListener;
import com.alfgoto.rune.gameplay.runes.ActiveRunes;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The Echo Player Rune (docs/player-runes/echo.md): an Active Rune of the held tool that ran fires once more,
 * {@code delayTicks} later, for free. A Rune that lasts a while counts the delay from its end
 * ({@link Rune#isRunning}), a Rune may refuse ({@link Rune#echoes}). The echo is dropped when the player no
 * longer holds the tool, dies, leaves or changes world.
 */
public final class EchoRune implements ActiveRuneListener, Listener {

    /** Rune id, and the effect id of its look. */
    public static final String ID = "echo";

    /** The tool the click was made with: where it was held and what it was. */
    private record Held(int slot, Material type, String item, List<ToolLoadout.Installed> runes) {}

    private static final class Waiting {
        private final Rune rune;
        private final int rank;
        private final ClickType click;
        private final Held held;
        private int ticksLeft;

        private Waiting(Rune rune, int rank, ClickType click, Held held, int ticksLeft) {
            this.rune = rune;
            this.rank = rank;
            this.click = click;
            this.held = held;
            this.ticksLeft = ticksLeft;
        }
    }

    private final ActiveRunes activeRunes;
    private final ItemRegistry items;
    private final Predicate<Player> hasEcho;
    private final int delayTicks;
    private final Map<UUID, List<Waiting>> waiting = new HashMap<>();

    public EchoRune(ActiveRunes activeRunes, ItemRegistry items, Predicate<Player> hasEcho, int delayTicks) {
        this.activeRunes = activeRunes;
        this.items = items;
        this.hasEcho = hasEcho;
        this.delayTicks = Math.max(1, delayTicks);
    }

    @Override
    public void onFired(RuneClickEvent click, Rune rune, int rank) {
        Player player = click.player();
        if (!rune.echoes() || !hasEcho.test(player)) {
            return;
        }
        waiting.computeIfAbsent(player.getUniqueId(), id -> new ArrayList<>())
                .add(new Waiting(rune, rank, click.click(), held(player, click.item()), delayTicks));
    }

    @Override
    public void onUsed(Player player, Rune rune, double seconds) {}

    @Override
    public void onCooldown(Player player, Rune rune, double secondsLeft) {}

    /** Once per tick for each online player. */
    public void tick(Player player) {
        List<Waiting> echoes = waiting.get(player.getUniqueId());
        if (echoes == null) {
            return;
        }
        for (Waiting echo : List.copyOf(echoes)) {
            ItemStack tool = player.getInventory().getItemInMainHand();
            if (!echo.held.equals(held(player, tool))) {
                echoes.remove(echo);
            } else if (echo.rune.isRunning(player.getUniqueId())) {
                echo.ticksLeft = delayTicks;
            } else if (--echo.ticksLeft <= 0) {
                echoes.remove(echo);
                if (activeRunes.fireFree(new RuneClickEvent(player, echo.click, tool), echo.rune, echo.rank)) {
                    EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
                }
            }
        }
        if (echoes.isEmpty()) {
            waiting.remove(player.getUniqueId(), echoes);
        }
    }

    private Held held(Player player, ItemStack tool) {
        return new Held(
                player.getInventory().getHeldItemSlot(),
                tool.getType(),
                items.of(tool).map(RuneItem::id).orElse(""),
                activeRunes.activeRunes(tool));
    }

    /** Switching away cancels, even when the player comes back before the echo. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        waiting.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        waiting.remove(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        waiting.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        waiting.remove(event.getPlayer().getUniqueId());
    }
}
