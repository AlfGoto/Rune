package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.jspecify.annotations.Nullable;

/**
 * Worm Form / Forme de ver (docs/jobs/excavation.md, D24): Epic Active shovel Rune. The click makes the player
 * smaller, faster and able to step up blocks (three {@link AttributeLayers} layers, so Growth, Shrink and Swiftness
 * keep working) for {@code value} seconds. The toggle Rank has no duration: a click turns it off. The cooldown
 * counts from the end of the effect ({@link CooldownService#startAfter}), so the Rune's own cooldown is 0.
 * Numbers: config {@code runes.worm_form}. Invisibility, the block trail and "no attack / no mining" (D25) are
 * not built yet.
 */
@AutoService(RuneModule.class)
public final class WormFormModule implements RuneModule {

    static final String ID = "worm_form";

    private final Map<UUID, Active> active = new HashMap<>();
    private @Nullable Runnable endAll;
    private @Nullable Consumer<Player> ender;

    /** A running Worm Form: its end task (none for the toggle Rank). */
    private record Active(@Nullable BukkitTask task) {}

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var recharge = config.runeNumber(ID, "recharge");
        var scaleModifier = config.runeNumber(ID, "scale-modifier");
        var speedBonus = config.runeNumber(ID, "speed-bonus");
        var stepHeightBonus = config.runeNumber(ID, "step-height-bonus");
        var toggleRank = config.runeNumber(ID, "toggle-rank");
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.SHOVEL))
                .job(CoreJobs.EXCAVATION)
                .require("recharge", "scale-modifier", "speed-bonus", "step-height-bonus", "toggle-rank")
                .describe("recharge")
                // The cooldown is started by this module when the effect ends, not by the click.
                .cooldown(RankValues.of(0, 0))
                .active(() -> effect(ctx, new Numbers(
                        recharge.getAsDouble(),
                        scaleModifier.getAsDouble(),
                        speedBonus.getAsDouble(),
                        stepHeightBonus.getAsDouble(),
                        (int) toggleRank.getAsDouble())))
                .register()
                .isPresent();
        if (registered) {
            ctx.listen(new Ender());
        }
    }

    @Override
    public void disable() {
        if (endAll != null) {
            endAll.run();
        }
    }

    private record Numbers(double recharge, double scale, double speed, double stepHeight, int toggleRank) {}

    private Effect<RuneClickEvent> effect(RuneContext ctx, Numbers numbers) {
        CooldownService cooldowns = ctx.get(CooldownService.class);
        AttributeLayers layers = new AttributeLayers(ctx.plugin());
        endAll = () -> List.copyOf(active.keySet()).forEach(id -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                end(layers, cooldowns, player, numbers);
            }
        });
        ender = player -> end(layers, cooldowns, player, numbers);
        return Effect.builder(ID, EffectTriggers.CLICK).does(context -> {
            Player player = context.player();
            boolean toggle = context.rank() >= numbers.toggleRank();
            if (active.containsKey(player.getUniqueId())) {
                // Only the toggle Rank can be clicked while it runs (a timed one is blocked by its cooldown).
                if (toggle) {
                    end(layers, cooldowns, player, numbers);
                }
                return;
            }
            start(ctx, layers, cooldowns, player, numbers, toggle ? 0 : context.value());
        });
    }

    private void start(
            RuneContext ctx,
            AttributeLayers layers,
            CooldownService cooldowns,
            Player player,
            Numbers numbers,
            double seconds) {
        layers.set(player, Attribute.SCALE, ID, numbers.scale(), AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        layers.set(
                player, Attribute.MOVEMENT_SPEED, ID, numbers.speed(), AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        layers.set(
                player, Attribute.STEP_HEIGHT, ID, numbers.stepHeight(), AttributeModifier.Operation.ADD_NUMBER);
        BukkitTask task = null;
        if (seconds > 0) {
            // Blocked during the effect, then the recharge: ready `recharge` seconds after the effect ends.
            cooldowns.startAfter(player, ID, seconds, numbers.recharge());
            task = Bukkit.getScheduler()
                    .runTaskLater(ctx.plugin(), () -> end(layers, cooldowns, player, numbers), Math.round(seconds * 20));
        }
        active.put(player.getUniqueId(), new Active(task));
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
    }

    /** Puts size, speed and step height back, and starts the recharge from now (the real end). */
    private void end(AttributeLayers layers, CooldownService cooldowns, Player player, Numbers numbers) {
        Active running = active.remove(player.getUniqueId());
        if (running == null) {
            return;
        }
        if (running.task() != null) {
            running.task().cancel();
        }
        layers.clear(player, Attribute.SCALE, ID);
        layers.clear(player, Attribute.MOVEMENT_SPEED, ID);
        layers.clear(player, Attribute.STEP_HEIGHT, ID);
        cooldowns.start(player, ID, numbers.recharge());
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
    }

    /** Ends Worm Form when the player dies or leaves. */
    private final class Ender implements Listener {
        @EventHandler
        public void onDeath(PlayerDeathEvent event) {
            stop(event.getEntity());
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            stop(event.getPlayer());
        }

        private void stop(Player player) {
            if (ender != null) {
                ender.accept(player);
            }
        }
    }
}
