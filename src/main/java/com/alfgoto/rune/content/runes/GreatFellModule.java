package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.trees.TreeScan;
import com.alfgoto.rune.foundations.trees.TreesModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Great Fell (docs/jobs/woodcutting.md), an Active Rune, Legendary, axe only. The value is the radius in blocks
 * around the player (config {@code runes.great_fell}). The click fells every tree with a natural log in that
 * radius, whole (trunk and canopy), through {@link BlockBreaker}: full Job XP and a Cache roll for every block, and
 * tool wear, stopping when the axe is Broken. No tree in range: nothing happens and no cooldown.
 */
@AutoService(RuneModule.class)
public final class GreatFellModule implements RuneModule {

    static final String ID = "great_fell";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                ItemsModule.class,
                EffectsModule.class,
                TriggersModule.class,
                BlockBreakerModule.class,
                TreesModule.class);
    }

    /** Sounds and particles around the player when Great Fell fires: a burst, and a ring at the radius. */
    private static void announce(Player player, int radius) {
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), radius);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.AXE))
                .require("tree-cap", "max-blocks", "cooldown-per-rank")
                .active(() -> effect(ctx))
                .register();
    }

    private static Effect<RuneClickEvent> effect(RuneContext ctx) {
        var treeCap = ctx.config().runeNumber(ID, "tree-cap").getAsDouble();
        var maxBlocks = ctx.config().runeNumber(ID, "max-blocks").getAsDouble();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        TreeScan scan = ctx.get(TreeScan.class);
        BlockBreaker multiBreak = ctx.get(BlockBreaker.class);
        var isBroken = ctx.get(BrokenToolListener.class);
        // `when` finds the trees (same click), `does` fells them.
        Map<UUID, List<Block>> found = new HashMap<>();
        return Effect.builder(ID, EffectTriggers.CLICK)
                        .when(context -> {
                            UUID player = context.player().getUniqueId();
                            List<Block> blocks = scan.scanForest(
                                    context.player().getLocation().getBlock(),
                                    (int) context.value(),
                                    (int) treeCap,
                                    (int) maxBlocks);
                            if (blocks.isEmpty()) {
                                found.remove(player);
                                context.player()
                                        .sendActionBar(Component.translatable(
                                                        "rune.feedback.great_fell_none",
                                                        "No tree within %s blocks",
                                                        Component.text((int) context.value()))
                                                .color(NamedTextColor.RED));
                                return false;
                            }
                            found.put(player, blocks);
                            return true;
                        })
                        .does(context -> {
                            List<Block> blocks = found.remove(context.player().getUniqueId());
                            if (blocks != null) {
                                announce(context.player(), (int) context.value());
                                multiBreak.breakAll(
                                        context.player(),
                                        blocks,
                                        tool -> items.of(tool).isPresent() && !isBroken.isBroken(tool));
                            }
                        });
    }
}
