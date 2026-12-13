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
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsChangedEvent;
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
    private @Nullable AttributeLayers layers;
    private @Nullable CooldownService cooldowns;
    private @Nullable Numbers numbers;
    private @Nullable ActiveEffects activeEffects;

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
        var base = config.runeNumber(ID, "base");
        var perRank = config.runeNumber(ID, "per-rank");
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.SHOVEL))
                .job(CoreJobs.EXCAVATION)
                .require("recharge", "scale-modifier", "speed-bonus", "step-height-bonus", "toggle-rank")
                .describe("recharge")
                // Not used at the toggle Rank (its description has no duration).
                .describe("duration", rank -> rank >= (int) toggleRank.getAsDouble()
                        ? 0
                        : base.getAsDouble() + perRank.getAsDouble() * (rank - 1))
                // The cooldown is started by this module when the effect ends, not by the click.
                .cooldown(RankValues.of(0, 0))
                .active(() -> effect(ctx, new Numbers(
                        recharge.getAsDouble(),
                        scaleModifier.getAsDouble(),
                        speedBonus.getAsDouble(),
                        stepHeightBonus.getAsDouble(),
                        (int) toggleRank.getAsDouble())))
                .register()
                // The toggle Rank has its own description: no duration, "toggle on/off".
                .map(rune -> rune.withToggleDescription((int) toggleRank.getAsDouble()))
                .isPresent();
        if (registered) {
            ctx.listen(new Ender());
        }
    }

    @Override
    public void disable() {
        if (layers != null && cooldowns != null && numbers != null) {
            List.copyOf(active.keySet()).forEach(id -> {
                Player player = Bukkit.getPlayer(id);
                if (player != null) {
                    end(player);
                }
            });
        }
    }

    private record Numbers(double recharge, double scale, double speed, double stepHeight, int toggleRank) {}

    private Effect<RuneClickEvent> effect(RuneContext ctx, Numbers numbers) {
        this.cooldowns = ctx.get(CooldownService.class);
        this.layers = new AttributeLayers(ctx.plugin());
        this.numbers = numbers;
        this.activeEffects = ctx.get(ActiveEffects.class);
        return Effect.builder(ID, EffectTriggers.CLICK).does(context -> {
            Player player = context.player();
            boolean toggle = context.rank() >= numbers.toggleRank();
            if (active.containsKey(player.getUniqueId())) {
                // Only the toggle Rank can be clicked while it runs (a timed one is blocked by its cooldown).
                if (toggle) {
                    end(player);
                }
                return;
            }
            start(ctx, player, toggle ? 0 : context.value());
        });
    }

    private void start(RuneContext ctx, Player player, double seconds) {
        if (layers == null || cooldowns == null || numbers == null) {
            return;
        }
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
                    .runTaskLater(ctx.plugin(), () -> end(player), Math.round(seconds * 20));
        }
        active.put(player.getUniqueId(), new Active(task));
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
    }

    /** Puts size, speed and step height back, and starts the recharge from now (the real end). */
    private void end(Player player) {
        Active running = active.remove(player.getUniqueId());
        if (running == null || layers == null || cooldowns == null || numbers == null) {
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

    /** Ends Worm Form when the player dies or leaves, or when the toggle Rank is no longer on the held tool. */
    private final class Ender implements Listener {
        @EventHandler
        public void onDeath(PlayerDeathEvent event) {
            end(event.getEntity());
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            end(event.getPlayer());
        }

        @EventHandler
        public void onActiveEffectsChanged(ActiveEffectsChangedEvent event) {
            Player player = event.player();
            Active running = active.get(player.getUniqueId());
            // A timed Worm Form runs to its end; only the toggle (no task) needs the Rune on the held tool.
            if (running == null || running.task() != null || activeEffects == null) {
                return;
            }
            boolean held = activeEffects.tool(player).stream().anyMatch(source -> source.effectId().equals(ID));
            if (!held) {
                end(player);
            }
        }
    }
}
