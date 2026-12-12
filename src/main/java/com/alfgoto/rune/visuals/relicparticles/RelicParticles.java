package com.alfgoto.rune.visuals.relicparticles;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RelicParticle;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * The one repeating task for every Relic particle: every pulse, a player who holds a Relic in the main hand
 * gets that Relic's few particles around the item, seen by everyone nearby. Players holding nothing relevant
 * (or the Relic in the off hand or the inventory) are skipped. The particles themselves are chosen on the
 * Relic's definition ({@link ToolSpec#particles()}). Reads gameplay data, changes none.
 */
public final class RelicParticles implements Runnable {

    /** Draws one particle for a player. A seam so tests can watch what would be shown. */
    @FunctionalInterface
    public interface Emitter {
        void emit(Player player, RelicParticle particle);
    }

    private static final double SPREAD = 0.25;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final Emitter emitter;
    private final Supplier<Double> roll;

    public RelicParticles(Plugin plugin, ItemRegistry items) {
        this(plugin, items, RelicParticles::spawn, new Random()::nextDouble);
    }

    RelicParticles(Plugin plugin, ItemRegistry items, Emitter emitter, Supplier<Double> roll) {
        this.plugin = plugin;
        this.items = items;
        this.emitter = emitter;
        this.roll = roll;
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            pulse(player);
        }
    }

    /** One pulse for one player: only the main hand counts. */
    void pulse(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        for (RelicParticle particle : particlesOf(held)) {
            if (particle.chance() >= 1 || roll.get() < particle.chance()) {
                emitter.emit(player, particle);
            }
        }
    }

    private List<RelicParticle> particlesOf(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return List.of();
        }
        Optional<RuneItem> item = items.of(stack);
        return item.flatMap(RuneItem::toolSpec).map(ToolSpec::particles).orElse(List.of());
    }

    /** Spawns the particle around the held item: in front of the player, at hand height. */
    private static void spawn(Player player, RelicParticle particle) {
        Location at = player.getEyeLocation().add(player.getLocation().getDirection().multiply(0.6)).add(0, -0.5, 0);
        // A Material stands for the block data of that block (falling dust); built here, not at class load
        Object data = particle.data() instanceof Material block ? block.createBlockData() : particle.data();
        player.getWorld().spawnParticle(particle.particle(), at, particle.count(), SPREAD, SPREAD, SPREAD, 0, data);
    }
}
