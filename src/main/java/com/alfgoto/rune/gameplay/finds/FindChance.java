package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.playerrunes.PlayerEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The {@code find_chance} Effect hook: a Trait or Rune with this effect id raises the chance of every Find. Its
 * value is a percent that stacks (Stacking) and is added as a multiplier: 50 = x1.5. The Prospector's Shovel and the
 * Prospector Rune bind it later.
 */
public final class FindChance {

    /** Effect id. */
    public static final String ID = "find_chance";

    /** Effect id: chance in percent that a Find drops tripled (Telluric Spade). It stacks. */
    public static final String TRIPLE_ID = "triple_finds";

    private final ToolLoadout tools;
    private final PlayerEffects player;

    /** The chance in percent that a Find dug by {@code digger} with {@code tool} is tripled. Never below 0. */
    public double tripleChance(Player digger, ItemStack tool) {
        List<Stacking.Source> sources = new ArrayList<>(tools.sources(tool, digger));
        sources.addAll(player.sources(digger));
        return Math.max(0, Stacking.total(TRIPLE_ID, sources));
    }

    public FindChance(ToolLoadout tools, PlayerEffects player) {
        this.tools = tools;
        this.player = player;
    }

    /** The multiplier for {@code digger} with {@code tool}: 1 + the stacked percent / 100, never below 0. */
    public double multiplier(Player digger, ItemStack tool) {
        List<Stacking.Source> sources = new ArrayList<>(tools.sources(tool, digger));
        sources.addAll(player.sources(digger));
        return multiplier(Stacking.total(ID, sources));
    }

    /** The multiplier for a stacked {@code percent}. */
    public static double multiplier(double percent) {
        return Math.max(0, 1 + percent / 100);
    }
}
