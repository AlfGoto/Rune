package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.fishing.FishingSpots;
import com.alfgoto.rune.gameplay.fishing.FishingSpotsModule;
import com.alfgoto.rune.gameplay.fishing.SpotProblem;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;

/**
 * Chum (docs/jobs/fishing/chum.md): an Active rod Rune. Sneak + right-click creates a Fishing Spot where the player
 * looks, with the rules of any spot ({@link FishingSpots#create}). A place that is not valid gives the reason in the
 * action bar and no cooldown. The cooldown is very long, never goes under {@code min-cooldown} with Recharge, and a
 * relog keeps it. Numbers: config {@code runes.chum}.
 */
@AutoService(RuneModule.class)
public final class ChumModule implements RuneModule {

    private static final String ID = "chum";
    private static final int MAX_RANK = 4;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                TriggersModule.class,
                FishingSpotsModule.class,
                FishingJobModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double[] seconds = new double[MAX_RANK];
        String[] cooldownKeys = new String[MAX_RANK];
        for (int rank = 1; rank <= MAX_RANK; rank++) {
            cooldownKeys[rank - 1] = "cooldown-" + rank;
            seconds[rank - 1] = number(ctx, cooldownKeys[rank - 1]);
        }
        RankValues cooldown = RankValues.listed(seconds);
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.FISHING_ROD))
                .job(FishingJobModule.FISHING)
                .valueIsRank(MAX_RANK)
                .require(cooldownKeys)
                .require("range", "min-cooldown")
                .describe("minutes", rank -> cooldown.at(rank) / 60)
                .cooldown(cooldown)
                .cooldownFloor(number(ctx, "min-cooldown"))
                .active(() -> effect(ctx))
                .register();
        ctx.get(CooldownService.class).keepThroughRelog(ID);
    }

    private static double number(RuneContext ctx, String key) {
        return ctx.config().runeNumber(ID, key).orElseThrow(
                () -> new IllegalStateException("Config 'runes.chum." + key + "' is missing"));
    }

    private static Effect<RuneClickEvent> effect(RuneContext ctx) {
        FishingSpots spots = ctx.get(FishingSpots.class);
        double range = number(ctx, "range");
        // `when` says why there can be no spot (no cooldown then), `does` creates it.
        return Effect.builder(ID, EffectTriggers.CLICK)
                .when(context -> {
                    Player player = context.player();
                    Optional<SpotProblem> problem = aim(player, range)
                            .map(spots::problemAt)
                            .orElse(Optional.of(SpotProblem.NO_WATER));
                    problem.ifPresent(why -> player.sendActionBar(message(why, (int) range)));
                    return problem.isEmpty();
                })
                .does(context -> {
                    Player player = context.player();
                    aim(player, range)
                            .flatMap(target -> spots.create(player, target))
                            .ifPresent(spot ->
                                    EffectUsedEvent.fire(player, ID, spot.center(), List.of(), 1.5));
                });
    }

    /** The block the player looks at, water included. Under water, the water around their eyes is ignored. */
    private static Optional<Location> aim(Player player, double range) {
        Location eye = player.getEyeLocation();
        FluidCollisionMode fluids = eye.getBlock().isLiquid() ? FluidCollisionMode.NEVER : FluidCollisionMode.ALWAYS;
        RayTraceResult hit =
                player.getWorld().rayTraceBlocks(eye, eye.getDirection(), range, fluids, true);
        return Optional.ofNullable(hit).map(RayTraceResult::getHitBlock).map(Block::getLocation);
    }

    private static Component message(SpotProblem problem, int range) {
        String key = "rune.feedback.chum." + problem.name().toLowerCase(java.util.Locale.ROOT);
        Component message = switch (problem) {
            case NO_WATER -> Component.translatable(key, "Look at water, at most %s blocks away", Component.text(range));
            case TOO_SMALL -> Component.translatable(key, "Not enough water: a Fishing Spot needs 3×3");
            case TOO_SHALLOW -> Component.translatable(key, "Too shallow: a Fishing Spot needs water 2 blocks deep");
            case COVERED -> Component.translatable(key, "Something is over the water");
            case UNDERGROUND -> Component.translatable(key, "This water needs the open sky, or a cave biome");
            case TAKEN -> Component.translatable(key, "There is already a Fishing Spot here");
        };
        return message.color(NamedTextColor.RED);
    }
}
