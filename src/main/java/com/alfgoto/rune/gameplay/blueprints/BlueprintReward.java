package com.alfgoto.rune.gameplay.blueprints;

import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.text.Text;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * A Blueprint the player has not unlocked yet, picked among a pool, all equal. Not available when the player has them
 * all (or is offline). The pool is read at each roll, so a Blueprint registered later is in it.
 */
public final class BlueprintReward implements Reward {

    private final Blueprints blueprints;
    private final Predicate<Blueprint> pool;

    public BlueprintReward(Blueprints blueprints, Predicate<Blueprint> pool) {
        this.blueprints = blueprints;
        this.pool = pool;
    }

    @Override
    public boolean available(RollContext context) {
        return !locked(context.player()).isEmpty();
    }

    @Override
    public Drop roll(RollContext context, RandomGenerator random) {
        List<Blueprint> locked = locked(context.player());
        return new BlueprintDrop(locked.get(random.nextInt(locked.size())));
    }

    private List<Blueprint> locked(UUID player) {
        // What a player unlocked can only be read while they are online.
        if (Bukkit.getPlayer(player) == null) {
            return List.of();
        }
        return blueprints.all().stream()
                .filter(pool)
                .filter(blueprint -> !blueprints.isUnlocked(player, blueprint.id()))
                .toList();
    }

    private final class BlueprintDrop implements Drop {
        private final Blueprint blueprint;

        private BlueprintDrop(Blueprint blueprint) {
            this.blueprint = blueprint;
        }

        @Override
        public Component describe() {
            return Text.translatable(
                            "rune.reward.blueprint",
                            "Blueprint: %s",
                            Component.translatable(blueprint.translationKey(), blueprint.fallbackName()))
                    .color(rarity().color());
        }

        @Override
        public Rarity rarity() {
            return blueprints.rarityOf(blueprint.id());
        }

        @Override
        public ItemStack icon() {
            return blueprints.create(blueprint);
        }

        @Override
        public void give(Player player) {
            GiveSubcommand.give(player, blueprints.create(blueprint));
        }
    }
}
