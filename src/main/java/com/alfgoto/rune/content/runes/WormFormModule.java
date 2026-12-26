package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsChangedEvent;
import com.alfgoto.rune.gameplay.runes.Activation;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RelicUse;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolHider;
import com.alfgoto.rune.gameplay.runes.ToolHiderModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityExhaustionEvent.ExhaustionReason;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Worm Form / Forme de ver (docs/jobs/excavation.md, D24): Epic Active shovel Rune. The click makes the player
 * smaller, faster and able to step up blocks (three {@link AttributeLayers} layers, so Growth, Shrink and Swiftness
 * keep working) for {@code value} seconds. The toggle Rank has no duration: a click turns it off. The cooldown
 * counts from the end of the effect ({@link Activations#ended}), so the Rune's own cooldown is 0.
 * Numbers: config {@code runes.worm_form}. D25: the player is invisible with no tool or armor shown, and a worm of
 * brown {@link BlockDisplay} segments (not saved, seen by everyone) follows the path of the player, with dirt
 * particles (effect {@code worm_form_trail}) on its body. It cannot attack or mine, and movement hunger is
 * multiplied by {@code exhaustion-multiplier}.
 */
@AutoService(RuneModule.class)
public final class WormFormModule implements RuneModule {

    static final String ID = "worm_form";

    /**
     * The Trait effect id of the God Emperor of Sand Relic: Worm Form at the toggle Rank, built in. Its value is the
     * Rank. The Relic has no installed Rune, so this module is an {@code Activations} click source ({@code relicUses}).
     */
    public static final String RELIC_ID = "worm_form_relic";

    private static final double HEAD_SIZE = 0.9;
    private static final double TAIL_SIZE = 0.5;
    /** Distance between two segment centers, as a part of their average size (they overlap a little). */
    private static final double SPACING = 0.8;
    private static final Material HEAD_BLOCK = Material.PACKED_MUD;
    private static final List<Material> BODY_BLOCKS = List.of(Material.COARSE_DIRT, Material.ROOTED_DIRT);
    private static final List<EquipmentSlot> GEAR = List.of(EquipmentSlot.HAND, EquipmentSlot.OFF_HAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final Set<ExhaustionReason> MOVEMENT = EnumSet.of(ExhaustionReason.WALK,
            ExhaustionReason.SPRINT, ExhaustionReason.CROUCH, ExhaustionReason.JUMP, ExhaustionReason.JUMP_SPRINT,
            ExhaustionReason.SWIM, ExhaustionReason.WALK_UNDERWATER, ExhaustionReason.WALK_ON_WATER);

    private final Map<UUID, Active> active = new HashMap<>();
    private @Nullable ToolHider hider;
    private @Nullable AttributeLayers layers;
    private @Nullable Activations activations;
    private @Nullable Numbers numbers;
    private @Nullable ActiveEffects activeEffects;
    private @Nullable RuneContext context;

    /** A running Worm Form: its end task (none for the toggle Rank) and its worm. */
    private record Active(@Nullable BukkitTask task, Worm worm) {}

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, TriggersModule.class,
                HeartbeatModule.class, ToolHiderModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var recharge = config.runeNumber(ID, "recharge");
        var scaleModifier = config.runeNumber(ID, "scale-modifier");
        var speedBonus = config.runeNumber(ID, "speed-bonus");
        var stepHeightBonus = config.runeNumber(ID, "step-height-bonus");
        var toggleRank = config.runeNumber(ID, "toggle-rank");
        var segments = config.runeNumber(ID, "segments");
        var updateInterval = config.runeNumber(ID, "update-interval");
        var exhaustionMultiplier = config.runeNumber(ID, "exhaustion-multiplier");
        var invisibilityTicks = config.runeNumber(ID, "invisibility-ticks");
        var base = config.runeNumber(ID, "base");
        var perRank = config.runeNumber(ID, "per-rank");
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.SHOVEL))
                .job(CoreJobs.EXCAVATION)
                .require("recharge", "scale-modifier", "speed-bonus", "step-height-bonus", "toggle-rank",
                        "segments", "update-interval", "exhaustion-multiplier", "invisibility-ticks")
                .describe("recharge")
                // Not used at the toggle Rank (its description has no duration).
                .describe("duration", rank -> rank >= (int) toggleRank.getAsDouble()
                        ? 0
                        : base.getAsDouble() + perRank.getAsDouble() * (rank - 1))
                // The cooldown is started by this module when the effect ends, not by the click.
                .cooldown(RankValues.of(0, 0))
                .cooldownAtEnd()
                // The held tool is invisible while Worm Form runs (the shared ToolHider does it).
                .hidesTool()
                // A second click turns it off (no echo then). The echo waits for the end.
                .runningWhile(active::containsKey)
                .active(() -> effect(ctx, new Numbers(
                        recharge.getAsDouble(),
                        scaleModifier.getAsDouble(),
                        speedBonus.getAsDouble(),
                        stepHeightBonus.getAsDouble(),
                        (int) toggleRank.getAsDouble(),
                        Math.max(1, (int) segments.getAsDouble()),
                        Math.max(1, (int) updateInterval.getAsDouble()),
                        exhaustionMultiplier.getAsDouble(),
                        (int) invisibilityTicks.getAsDouble())))
                .register()
                // The toggle Rank has its own description: no duration, "toggle on/off".
                .map(rune -> rune.withToggleDescription((int) toggleRank.getAsDouble()))
                .isPresent();
        if (registered) {
            this.hider = ctx.get(ToolHider.class);
            hider.activeWhen(ID, player -> active.containsKey(player.getUniqueId()));
            ctx.listen(new Ender());
            this.context = ctx;
            ctx.get(Activations.class).addClickSource(this::relicUses);
            // A right-click on a block must not path or till it when the Relic toggles Worm Form.
            ctx.get(Triggers.class).addClickUse((player, tool) -> holdsRelic(player));
            // The Relic has no Rune for the ToolHider to find: it hides the held Relic with its own rule.
            hider.hideWhen((player, tool) -> active.containsKey(player.getUniqueId()) && holdsRelic(player));
            // Every tick: the head is exactly on the player, with no lag.
            ctx.get(Heartbeat.class).every(1, (player, effects) -> {
                Active running = active.get(player.getUniqueId());
                if (running != null) {
                    follow(player, running.worm());
                }
            });
        }
    }

    @Override
    public void disable() {
        if (layers != null && activations != null && numbers != null) {
            List.copyOf(active.keySet()).forEach(id -> {
                Player player = Bukkit.getPlayer(id);
                if (player != null) {
                    end(player);
                }
            });
        }
    }

    private record Numbers(
            double recharge, double scale, double speed, double stepHeight, int toggleRank,
            int segments, int updateInterval, double exhaustionMultiplier, int invisibilityTicks) {}

    private Effect<RuneClickEvent> effect(RuneContext ctx, Numbers numbers) {
        this.activations = ctx.get(Activations.class);
        this.layers = new AttributeLayers(ctx.plugin());
        this.numbers = numbers;
        this.activeEffects = ctx.get(ActiveEffects.class);
        return Effect.builder(ID, EffectTriggers.CLICK).does(context -> {
            Player player = context.player();
            if (holdsRelic(player)) {
                return; // the Relic's own click (relicUses) handles it: never toggle twice
            }
            boolean toggle = context.rank() >= numbers.toggleRank();
            if (active.containsKey(player.getUniqueId())) {
                // Only the toggle Rank can be clicked while it runs (a click on a timed one does nothing while it runs).
                if (toggle) {
                    end(player);
                }
                return;
            }
            start(ctx, player, toggle ? 0 : context.value());
        });
    }

    /** Whether the held tool of {@code player} is the Relic (a Trait with Worm Form built in, not Broken). */
    private boolean holdsRelic(Player player) {
        return activeEffects != null && Stacking.total(RELIC_ID, activeEffects.tool(player)) > 0;
    }

    /** The God Emperor of Sand: a right-click toggles Worm Form (the toggle Rank, no duration). No echo. */
    private List<Activation> relicUses(RuneClickEvent event) {
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || numbers == null || context == null || !holdsRelic(player)) {
            return List.of();
        }
        BooleanSupplier toggle = () -> {
            if (active.containsKey(player.getUniqueId())) {
                end(player);
            } else {
                start(context, player, 0);
            }
            return true;
        };
        return List.of(RelicUse.of(context.get(ItemRegistry.class), event.item(), ID, 0, toggle, () -> false)
                .withStillRunning(() -> active.containsKey(player.getUniqueId()))
                .withCooldownAtEnd());
    }

    private void start(RuneContext ctx, Player player, double seconds) {
        if (layers == null || numbers == null) {
            return;
        }
        layers.set(player, Attribute.SCALE, ID, numbers.scale(), AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        layers.set(
                player, Attribute.MOVEMENT_SPEED, ID, numbers.speed(), AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        layers.set(
                player, Attribute.STEP_HEIGHT, ID, numbers.stepHeight(), AttributeModifier.Operation.ADD_NUMBER);
        BukkitTask task = null;
        if (seconds > 0) {
            task = Bukkit.getScheduler()
                    .runTaskLater(ctx.plugin(), () -> end(player), Math.round(seconds * 20));
        }
        var worm = new Worm(player, numbers.segments());
        active.put(player.getUniqueId(), new Active(task, worm));
        refreshInvisibility(player);
        hideGear(player);
        if (hider != null) {
            hider.sync(player);
        }
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
    }

    /** Short Invisibility, refreshed by the Heartbeat: a crash cannot leave a player invisible for long. */
    private void refreshInvisibility(Player player) {
        if (numbers != null) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.INVISIBILITY, numbers.invisibilityTicks(), 0, false, false, false));
        }
    }

    /**
     * One Heartbeat step: keeps the player invisible and without gear, moves the worm along the path of the
     * player, and shows dirt particles on its body while it moves.
     */
    private void follow(Player player, Worm worm) {
        if (!player.isOnline() || numbers == null) {
            return;
        }
        // Invisibility and gear do not need to be sent every tick.
        boolean slow = worm.tick++ % numbers.updateInterval() == 0;
        if (slow) {
            refreshInvisibility(player);
            hideGear(player);
        }
        if (worm.follow(player) && slow) {
            EffectUsedEvent.fire(player, ID + "_trail", worm.middle(), List.of(), 0);
        }
    }

    /** Armor and held items still show on an invisible player: send empty ones to everyone who sees them. */
    private void hideGear(Player player) {
        Map<EquipmentSlot, ItemStack> empty = new EnumMap<>(EquipmentSlot.class);
        GEAR.forEach(slot -> empty.put(slot, ItemStack.empty()));
        for (Player viewer : player.getTrackedBy()) {
            viewer.sendEquipmentChange(player, empty);
        }
    }

    /** Sends the real gear back to the players who see the player. */
    private void showGear(Player player) {
        Map<EquipmentSlot, ItemStack> real = new EnumMap<>(EquipmentSlot.class);
        GEAR.forEach(slot -> real.put(slot, player.getEquipment().getItem(slot)));
        for (Player viewer : player.getTrackedBy()) {
            viewer.sendEquipmentChange(player, real);
        }
    }

    /** Puts size, speed and step height back, and starts the recharge from now (the real end). */
    private void end(Player player) {
        Active running = active.remove(player.getUniqueId());
        if (running == null || layers == null || activations == null || numbers == null) {
            return;
        }
        if (running.task() != null) {
            running.task().cancel();
        }
        running.worm().remove();
        player.removePotionEffect(PotionEffectType.INVISIBILITY);
        // Not active any more: the ToolHider gives the real model back.
        if (hider != null) {
            hider.sync(player);
        }
        showGear(player);
        layers.clear(player, Attribute.SCALE, ID);
        layers.clear(player, Attribute.MOVEMENT_SPEED, ID);
        layers.clear(player, Attribute.STEP_HEIGHT, ID);
        activations.ended(player, ID, numbers.recharge());
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
    }

    /**
     * The worm: a few {@link BlockDisplay} segments, not saved (gone after a crash or restart), seen by everyone.
     * The head is on the player every tick (the player is the worm); every other segment follows the one in front of it (snake movement). The
     * display's own teleport interpolation makes it smooth between two Heartbeat steps.
     */
    private static final class Worm {
        private final double[] sizes;
        private int tick;
        private float yaw;
        private final List<BlockDisplay> parts = new ArrayList<>();
        private final List<Vector> spots = new ArrayList<>();
        private @Nullable Vector lastHead;

        Worm(Player player, int segments) {
            this.yaw = player.getLocation().getYaw();
            this.sizes = new double[segments];
            for (int i = 0; i < segments; i++) {
                sizes[i] = segments == 1 ? HEAD_SIZE : HEAD_SIZE - (HEAD_SIZE - TAIL_SIZE) * i / (segments - 1);
            }
            spawn(player.getLocation());
        }

        private void spawn(Location at) {
            for (int i = 0; i < sizes.length; i++) {
                float size = (float) sizes[i];
                Material block = i == 0 ? HEAD_BLOCK : BODY_BLOCKS.get((i - 1) % BODY_BLOCKS.size());
                parts.add(at.getWorld().spawn(at, BlockDisplay.class, display -> {
                    display.setPersistent(false);
                    display.setBlock(block.createBlockData());
                    // Centered on the spot, standing on it.
                    display.setTransformation(new Transformation(
                            new Vector3f(-size / 2, 0, -size / 2), new AxisAngle4f(),
                            new Vector3f(size, size, size), new AxisAngle4f()));
                    display.setTeleportDuration(1);
                }));
                spots.add(at.toVector());
            }
            lastHead = null;
        }

        /** Moves the worm after the player. Returns true when the head moved (it gets particles). */
        boolean follow(Player player) {
            Location head = player.getLocation();
            boolean lost = parts.isEmpty() || parts.stream().anyMatch(part -> !part.isValid());
            if (lost || !parts.get(0).getWorld().equals(head.getWorld())
                    || parts.get(0).getLocation().distanceSquared(head) > 256) {
                // A teleport or an unloaded chunk: start again on the player instead of crossing the map.
                remove();
                spawn(head);
                return false;
            }
            Vector at = head.toVector();
            boolean moved = lastHead == null || lastHead.distanceSquared(at) > 0.0025;
            if (lastHead != null) {
                double dx = at.getX() - lastHead.getX();
                double dz = at.getZ() - lastHead.getZ();
                if (dx * dx + dz * dz > 0.0004) {
                    // Facing the movement direction (Minecraft yaw: 0 = south, -x = east).
                    yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                }
            }
            lastHead = at.clone();
            spots.get(0).copy(at);
            for (int i = 1; i < spots.size(); i++) {
                Vector ahead = spots.get(i - 1);
                Vector spot = spots.get(i);
                double gap = (sizes[i - 1] + sizes[i]) / 2 * SPACING;
                Vector away = spot.clone().subtract(ahead);
                double length = away.length();
                if (length > gap) {
                    spot.copy(ahead.clone().add(away.multiply(gap / length)));
                }
            }
            for (int i = 0; i < parts.size(); i++) {
                Vector spot = spots.get(i);
                float partYaw = yaw;
                if (i > 0) {
                    Vector ahead = spots.get(i - 1);
                    double dx = ahead.getX() - spot.getX();
                    double dz = ahead.getZ() - spot.getZ();
                    if (dx * dx + dz * dz > 1.0E-6) {
                        partYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                    }
                }
                parts.get(i).teleport(new Location(head.getWorld(), spot.getX(), spot.getY(), spot.getZ(), partYaw, 0));
            }
            return moved;
        }

        /** The center of the middle segment: where the dirt particles show. */
        Location middle() {
            int i = parts.size() / 2;
            return parts.get(i).getLocation().add(0, sizes[i] / 2, 0);
        }

        void remove() {
            parts.forEach(BlockDisplay::remove);
            parts.clear();
            spots.clear();
        }
    }

    /** Ends Worm Form when the player dies, leaves or changes world, or when the toggle Rank is no longer held. */
    private final class Ender implements Listener {
        /** No attacking while in Worm Form: travel and escape only. */
        @EventHandler(ignoreCancelled = true)
        public void onAttack(EntityDamageByEntityEvent event) {
            Entity damager = event.getDamager();
            if (damager instanceof Projectile projectile) {
                damager = projectile.getShooter() instanceof Entity shooter ? shooter : null;
            }
            if (damager instanceof Player player && active.containsKey(player.getUniqueId())) {
                event.setCancelled(true);
            }
        }

        /** No mining while in Worm Form. */
        @EventHandler(ignoreCancelled = true)
        public void onBreak(BlockBreakEvent event) {
            if (active.containsKey(event.getPlayer().getUniqueId())) {
                event.setCancelled(true);
            }
        }

        @EventHandler(ignoreCancelled = true)
        public void onDamageBlock(BlockDamageEvent event) {
            if (active.containsKey(event.getPlayer().getUniqueId())) {
                event.setCancelled(true);
            }
        }

        /** Moving costs the same hunger per second as walking: movement exhaustion is multiplied. */
        @EventHandler(ignoreCancelled = true)
        public void onExhaustion(EntityExhaustionEvent event) {
            if (numbers != null && event.getEntity() instanceof Player player
                    && active.containsKey(player.getUniqueId()) && MOVEMENT.contains(event.getExhaustionReason())) {
                event.setExhaustion((float) (event.getExhaustion() * numbers.exhaustionMultiplier()));
            }
        }

        @EventHandler
        public void onWorldChange(PlayerChangedWorldEvent event) {
            end(event.getPlayer());
        }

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
            boolean held = holdsRelic(player)
                    || activeEffects.tool(player).stream().anyMatch(source -> source.effectId().equals(ID));
            if (!held) {
                end(player);
            }
        }
    }
}
