package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.quicksand.SwallowModule;
import com.alfgoto.rune.gameplay.quicksand.Swallows;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.jspecify.annotations.Nullable;

/**
 * Quicksand (docs/jobs/excavation/quicksand.md): Epic Active shovel Rune. The click opens a circle of quicksand where
 * the player looks (else at their feet); {@link Swallows} does the rest. Value = radius; numbers in config
 * {@code runes.quicksand}.
 */
@AutoService(RuneModule.class)
public final class QuicksandModule implements RuneModule {

    static final String ID = "quicksand";
    /** How far below the feet the ground is looked for (a click while jumping). */
    private static final int FEET_DEPTH = 3;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, CoreJobsModule.class, SwallowModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.SHOVEL))
                .job(CoreJobs.EXCAVATION)
                .require("reach", "seconds", "seconds-per-rank")
                .describe("seconds", rank -> seconds(
                        config.runeNumber(ID, "seconds").orElse(0),
                        config.runeNumber(ID, "seconds-per-rank").orElse(0),
                        rank))
                .active(() -> effect(ctx))
                .register();
    }

    static double seconds(double base, double perRank, int rank) {
        return base + perRank * (Math.max(1, rank) - 1);
    }

    private static Effect<RuneClickEvent> effect(RuneContext ctx) {
        var reach = ctx.config().runeNumber(ID, "reach");
        var base = ctx.config().runeNumber(ID, "seconds");
        var perRank = ctx.config().runeNumber(ID, "seconds-per-rank");
        Swallows swallows = ctx.get(Swallows.class);
        return Effect.builder(ID, EffectTriggers.CLICK)
                .when(context -> {
                    if (ground(context.player(), reach.getAsDouble()) != null) {
                        return true;
                    }
                    context.player()
                            .sendActionBar(Component.translatable(
                                            "rune.feedback.quicksand_no_ground", "No ground here")
                                    .color(NamedTextColor.RED));
                    return false;
                })
                .does(context -> {
                    Location center = ground(context.player(), reach.getAsDouble());
                    if (center != null) {
                        double seconds = seconds(base.getAsDouble(), perRank.getAsDouble(), context.rank());
                        swallows.open(context.player(), center, (int) context.value(),
                                (int) Math.round(seconds * 20));
                    }
                });
    }

    /** The point on top of the ground the circle is centred on: the block looked at, else under the feet; or null. */
    private static @Nullable Location ground(Player player, double reach) {
        Location eye = player.getEyeLocation();
        RayTraceResult hit =
                player.getWorld().rayTraceBlocks(eye, eye.getDirection(), reach, FluidCollisionMode.NEVER, true);
        // Only the top of a block is ground: a wall or a ceiling puts it at the feet.
        if (hit != null && hit.getHitBlockFace() == BlockFace.UP) {
            return hit.getHitPosition().toLocation(player.getWorld());
        }
        Location feet = player.getLocation();
        for (int depth = 0; depth <= FEET_DEPTH; depth++) {
            Location below = feet.clone().subtract(0, depth + 0.1, 0);
            if (below.getBlock().getType().isSolid()) {
                Location top = feet.clone();
                top.setY(below.getBlockY() + 1.0);
                return top;
            }
        }
        return null;
    }
}
