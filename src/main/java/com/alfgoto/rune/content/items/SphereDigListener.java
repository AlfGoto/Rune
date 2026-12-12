package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * The Tidecarver Relic Trait (docs/jobs/excavation.md): digging a block with a tool that has the
 * {@code tidecarver} effect also digs every shovel block in the sphere around it. The radius is the Trait value.
 * Only blocks a shovel mines are taken (never bedrock). The extra blocks go through {@link BlockBreaker}, so each
 * gives full Job XP, a Cache roll and wears the tool. Sneaking digs one block. The "no speed loss underwater"
 * part is the {@code no_water_penalty} Trait binding, handled by {@code HeldTraits}.
 */
final class SphereDigListener implements Listener {

    static final String EFFECT_ID = "tidecarver";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockBreaker multiBreak;
    private final Predicate<ItemStack> isBroken;

    SphereDigListener(ItemRegistry items, ToolLoadout loadout, BlockBreaker multiBreak, Predicate<ItemStack> isBroken) {
        this.items = items;
        this.loadout = loadout;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        // Only the player's own break starts a sphere: blocks broken by an effect never start another one.
        if (event.cause() != BreakCause.TOOL
                || BlockBreaker.isSingleBlock(event.player())
                || items.of(event.item()).isEmpty()) {
            return;
        }
        double radius = Stacking.total(EFFECT_ID, loadout.sources(event.item(), event.player()));
        if (radius < 1) {
            return;
        }
        multiBreak.breakAll(
                event.player(),
                sphere(event.block(), (int) radius, SphereDigListener::isDiggable),
                tool -> items.of(tool).isPresent() && !isBroken.test(tool));
    }

    /** The blocks within {@code radius} of {@code origin} that {@code accept} says yes to. Not the origin. */
    static List<Block> sphere(Block origin, int radius, Predicate<Block> accept) {
        List<Block> found = new ArrayList<>();
        int limit = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if ((x == 0 && y == 0 && z == 0) || x * x + y * y + z * z > limit) {
                        continue;
                    }
                    Block block = origin.getRelative(x, y, z);
                    if (accept.test(block)) {
                        found.add(block);
                    }
                }
            }
        }
        return found;
    }

    /** A block a shovel mines: no air, fluids or unbreakable blocks (bedrock...). */
    private static boolean isDiggable(Block block) {
        return Tag.MINEABLE_SHOVEL.isTagged(block.getType()) && block.getType().getHardness() >= 0;
    }
}
