package com.alfgoto.rune.gameplay.items;

import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.text.Text;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** A vanilla item, {@code min} to {@code max} of it. Vanilla items have no Rarity of their own: the reward says it. */
public record MaterialReward(Material material, int min, int max, Rarity rarity) implements Reward {

    public MaterialReward {
        if (min < 1 || max < min) {
            throw new IllegalArgumentException("Count must be 1 or more, and max at least min: " + min + ".." + max);
        }
    }

    @Override
    public boolean available(RollContext context) {
        return true;
    }

    @Override
    public Drop roll(RollContext context, RandomGenerator random) {
        return new MaterialDrop(material, min + random.nextInt(max - min + 1), rarity);
    }

    private record MaterialDrop(Material material, int count, Rarity rarity) implements Drop {

        @Override
        public Component describe() {
            return Text.translatable(
                    "rune.reward.item",
                    "%s x%s",
                    Component.translatable(material.translationKey()).color(rarity.color()),
                    Component.text(count));
        }

        @Override
        public ItemStack icon() {
            return new ItemStack(material, count);
        }

        @Override
        public void give(Player player) {
            GiveSubcommand.give(player, icon());
        }
    }
}
