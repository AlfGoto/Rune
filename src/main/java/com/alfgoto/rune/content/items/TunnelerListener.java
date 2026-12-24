package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.MinedFaceListener;
import com.alfgoto.rune.gameplay.veins.TunnelScan;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;

/**
 * The Tunneler Pickaxe Trait (docs/jobs/mining.md): mining a block with a tool that has the {@code tunneler}
 * effect also mines the 3x3 square around it, facing the side the player mined. With the Starbreaker's
 * {@code starbreaker} effect the square is 5x5, and when the player mines forward (a side face, not up or down)
 * it is centered on the block above the mined one, so a 5x5 tunnel needs no aiming at the upper row.
 * Only blocks a pickaxe mines are taken (never bedrock). The extra blocks go through {@link BlockBreaker}, so
 * each gives full Job XP, a Cache roll and wears the tool.
 */
final class TunnelerListener extends MinedFaceListener {

    static final String EFFECT_ID = "tunneler";
    /** The Starbreaker Relic's Trait flag: the same tunnel, 5x5 (docs/jobs/mining.md). */
    static final String WIDE_EFFECT_ID = "starbreaker";

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final BlockBreaker multiBreak;

    TunnelerListener(ItemRegistry items, ActiveEffects effects, BlockBreaker multiBreak) {
        this.items = items;
        this.effects = effects;
        this.multiBreak = multiBreak;
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        // Only the player's own break starts a tunnel: blocks broken by an effect never start another one.
        if (!BlockBreaker.startsArea(event)
                || items.of(event.item()).isEmpty()) {
            return;
        }
        BlockFace face = takeFace(event.player());
        var sources = effects.tool(event.player());
        int radius = Stacking.total(WIDE_EFFECT_ID, sources) > 0 ? 2 : 1;
        if (radius == 1 && Stacking.total(EFFECT_ID, sources) <= 0) {
            return;
        }
        if (face == null) {
            face = lookFace(event.player());
        }
        Block mined = event.block();
        List<Block> square;
        if (radius == 2 && face.getModY() == 0) {
            // Starbreaker mining forward: 5x5 around the block above (it holds the block above, not the mined one).
            Block center = mined.getRelative(BlockFace.UP);
            square = new ArrayList<>(TunnelScan.square(center, face, radius, TunnelerListener::isMineable));
            if (isMineable(center)) {
                square.add(center);
            }
            square.remove(mined);
        } else {
            square = TunnelScan.square(mined, face, radius, TunnelerListener::isMineable);
        }
        if (!square.isEmpty() && !BlockBreaker.isSingleBlock(event.player())) {
            EffectUsedEvent.fire(event.player(), radius == 2 ? WIDE_EFFECT_ID : EFFECT_ID,
                    mined.getLocation().add(0.5, 0.5, 0.5), square, radius);
        }
        multiBreak.breakAll(event.player(), square);
    }

    /** A block a pickaxe mines: no air, fluids or unbreakable blocks (bedrock...). */
    private static boolean isMineable(Block block) {
        return Tag.MINEABLE_PICKAXE.isTagged(block.getType()) && block.getType().getHardness() >= 0;
    }
}
