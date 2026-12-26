package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.EffectBinding;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Installed;
import java.util.List;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The Active Runes of a Rune Tool, as the first source of right-click uses of {@link Activations}. A right-click
 * (in air or on a block) with a Rune Tool triggers every Active Rune of its Loadout, in any slot (there are no
 * Active Slots). Right-clicks on interactable blocks or with a usable off-hand item never reach here (see
 * {@code Triggers}). A Broken tool gives nothing.
 *
 * <p>The cooldown, the echo and the message are not here: see {@link Activations}.
 */
public final class ActiveRunes implements Activations.ClickSource {

    private final ToolLoadout loadout;
    private final Predicate<ItemStack> broken;

    /** {@code broken} tells whether a tool is Broken: a Broken tool never triggers its Active Runes. */
    public ActiveRunes(ToolLoadout loadout, Predicate<ItemStack> broken) {
        this.loadout = loadout;
        this.broken = broken;
    }

    /** The Active Runes installed on {@code tool}, in slot order. Every one fires on a right-click, in any slot. */
    public List<Installed> activeRunes(ItemStack tool) {
        return loadout.installed(tool).stream().filter(entry -> entry.rune().isActive()).toList();
    }

    /** True when a right-click with {@code tool} would trigger an Active Rune (so not Broken, one installed). */
    public boolean hasActiveRune(ItemStack tool) {
        return !broken.test(tool) && !activeRunes(tool).isEmpty();
    }

    @Override
    public List<Activation> uses(RuneClickEvent event) {
        if (broken.test(event.item())) {
            return List.of();
        }
        return activeRunes(event.item()).stream()
                .map(installed -> use(event, installed.rune(), installed.rank()))
                .toList();
    }

    private Activation use(RuneClickEvent event, Rune rune, int rank) {
        Player player = event.player();
        Activation use = Activation.of(
                        rune.id(),
                        Component.translatable(rune.item().translationKey(), rune.item().fallbackName()),
                        rune.cooldownSeconds(rank),
                        () -> run(event, rune, rank))
                .withAgain(() -> echo(event, rune))
                .withStillRunning(() -> rune.isRunning(player.getUniqueId()));
        return rune.startsCooldownAtEnd() ? use.withCooldownAtEnd() : use;
    }

    /**
     * The echo of a click: the Rune runs again, aimed where the player looks now. Lost if the held tool is Broken
     * or no longer has the Rune.
     */
    private boolean echo(RuneClickEvent event, Rune rune) {
        Player player = event.player();
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (broken.test(tool)) {
            return false;
        }
        return activeRunes(tool).stream()
                .filter(installed -> installed.rune().equals(rune))
                .findFirst()
                .filter(installed -> run(new RuneClickEvent(player, event.click(), tool), rune, installed.rank()))
                .isPresent();
    }

    /** An Active Rune always has a click Effect: Rune checks it when it is built. */
    @SuppressWarnings("unchecked")
    private static boolean run(RuneClickEvent event, Rune rune, int rank) {
        return ((EffectBinding<RuneClickEvent>) rune.effect()).run(event, rank);
    }
}
