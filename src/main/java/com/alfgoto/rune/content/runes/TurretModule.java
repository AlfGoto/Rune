package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.AreaRing;
import com.alfgoto.rune.gameplay.weapons.BladeOrbits;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Turret (docs/jobs/combat-archery.md, Q7/Q8/Q30/Q44/Q45): Rare Active Rune, Max Rank 5. A <b>sword-like</b> turret
 * hits every mob in {@code radius}; a <b>bow</b> or crossbow turret (sneak + right-click) shoots a random hostile mob
 * in {@code bow-radius} at the bow's Attack Speed, and Multishot makes it shoot several <b>different</b> mobs. The
 * click places a copy of the sword on the block the player looks at
 * (not the top of a block: at their feet). The sword stays in the hand. Every tick of its own Attack Speed clock (times
 * {@code attack-speed-multiplier}) the copy hits <b>every</b> hostile mob within {@code radius} blocks, with the
 * damage and every effect of the sword ({@link WeaponCopies}, {@link WeaponCopy}). Clicking again removes it.
 *
 * <p>The value is the Rank; the duration by Rank is config {@code runes.turret.seconds-<rank>} (10 / 20 / 30 / 45 /
 * 60 s). The cooldown ({@code recharge}, 20 s) starts when the turret ends (time out, removed, owner gone), never at
 * the click, so the Rune's own cooldown is 0 and a second click can remove the turret. Numbers: config
 * {@code runes.turret}.
 */
@AutoService(RuneModule.class)
public final class TurretModule implements RuneModule {

    static final String ID = "turret";
    static final int MAX_RANK = 5;

    private final Map<UUID, Running> running = new HashMap<>();
    private @Nullable CooldownService cooldowns;
    private @Nullable WeaponCopies copies;
    private @Nullable RuneContext context;
    private @Nullable BladeOrbits orbits;
    private double radius;
    private double bowRadius;
    private double bowAttackSpeedMultiplier = 1;
    private double arrowSpeed = 3;
    private int bowRingParticles;
    private @Nullable ShotWeapon shots;
    private double recharge;
    private double placeRange;
    private double attackSpeedMultiplier = 1;
    private int ringParticles;
    private int ringInterval;
    private Color ringColor = Color.WHITE;

    /** A placed turret: the sword display, where it stands, the copy, its attack clock and its end task. */
    private static final class Running {
        final ItemDisplay display;
        final Location spot;
        final boolean bow;
        final WeaponCopy copy;
        final BukkitTask task;
        double charge = 1;
        int draws;

        Running(ItemDisplay display, Location spot, boolean bow, WeaponCopy copy, BukkitTask task) {
            this.display = display;
            this.spot = spot;
            this.bow = bow;
            this.copy = copy;
            this.task = task;
        }
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                HeartbeatModule.class,
                WeaponsModule.class,
                BladeOrbitModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var radiusConfig = config.runeNumber(ID, "radius");
        var rechargeConfig = config.runeNumber(ID, "recharge");
        var rangeConfig = config.runeNumber(ID, "place-range");
        String[] secondKeys = new String[MAX_RANK];
        for (int rank = 1; rank <= MAX_RANK; rank++) {
            secondKeys[rank - 1] = "seconds-" + rank;
        }
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE))
                .valueIsRank(MAX_RANK)
                .require(secondKeys)
                .require("radius", "recharge", "place-range", "attack-speed-multiplier", "bow-radius", "bow-attack-speed-multiplier", "bow-ring-particles", "arrow-speed", "ring-particles", "ring-interval-ticks", "ring-red", "ring-green", "ring-blue")
                .describe("radius", "recharge")
                .describe("duration", rank -> config.runeNumber(ID, "seconds-" + Math.max(1, Math.min(MAX_RANK, rank)))
                        .orElse(0))
                // The cooldown starts when the turret ends (this module), so a click can remove it meanwhile.
                .cooldown(RankValues.of(0, 0))
                .active(() -> effect(ctx))
                .register()
                .isPresent();
        if (!registered) {
            return;
        }
        this.radius = radiusConfig.getAsDouble();
        this.recharge = rechargeConfig.getAsDouble();
        this.placeRange = rangeConfig.getAsDouble();
        this.bowRadius = config.runeNumber(ID, "bow-radius").getAsDouble();
        this.bowAttackSpeedMultiplier = config.runeNumber(ID, "bow-attack-speed-multiplier").getAsDouble();
        this.arrowSpeed = config.runeNumber(ID, "arrow-speed").getAsDouble();
        this.bowRingParticles = (int) config.runeNumber(ID, "bow-ring-particles").getAsDouble();
        this.attackSpeedMultiplier = config.runeNumber(ID, "attack-speed-multiplier").orElse(1);
        this.ringParticles = (int) config.runeNumber(ID, "ring-particles").orElse(0);
        this.ringInterval = Math.max(1, (int) config.runeNumber(ID, "ring-interval-ticks").orElse(10));
        this.ringColor = Color.fromRGB(
                channel(config.runeNumber(ID, "ring-red").orElse(0)),
                channel(config.runeNumber(ID, "ring-green").orElse(0)),
                channel(config.runeNumber(ID, "ring-blue").orElse(0)));
        this.context = ctx;
        this.orbits = ctx.get(BladeOrbits.class);
        ctx.listen(new Ender());
        Heartbeat heartbeat = ctx.get(Heartbeat.class);
        heartbeat.every(1, (player, effects) -> tick(player));
        // One draw per turret on the shared Heartbeat: a ring of a few particles at the radius.
        heartbeat.every(ringInterval, (player, effects) -> drawRing(player));
    }

    /** The key of the turret's orbit (one turret per player), never the player's own orbit. */
    private static UUID orbitKey(Player player) {
        return BladeOrbits.key(player.getUniqueId(), ID);
    }

    private static int channel(double value) {
        return (int) Math.max(0, Math.min(255, value));
    }

    private void drawRing(Player player) {
        Running turret = running.get(player.getUniqueId());
        int particles = turret == null ? 0 : turret.bow ? bowRingParticles : ringParticles;
        if (turret == null || particles <= 0 || !turret.display.isValid()) {
            return;
        }
        // The ring turns a little each draw so the few particles light the whole edge over time.
        double rotation = turret.draws++ * Math.PI / particles;
        AreaRing.draw(turret.spot, turret.bow ? bowRadius : radius, particles, rotation, ringColor);
    }

    @Override
    public void disable() {
        List.copyOf(running.keySet()).forEach(id -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                end(player);
            } else {
                Running gone = running.remove(id);
                if (gone != null) {
                    gone.task.cancel();
                    gone.display.remove();
                }
            }
        });
    }

    private Effect<RuneClickEvent> effect(RuneContext ctx) {
        this.cooldowns = ctx.get(CooldownService.class);
        this.copies = ctx.get(WeaponCopies.class);
        this.shots = ctx.get(ShotWeapon.class);
        return Effect.builder(ID, EffectTriggers.CLICK).does(click -> {
            Player player = click.player();
            if (running.containsKey(player.getUniqueId())) {
                end(player); // the second use removes it
                return;
            }
            copies.copyOf(player, click.event().item()).filter(TurretModule::canTurret).ifPresent(copy -> {
                int rank = click.rank();
                double seconds = ctx.config().runeNumber(ID, "seconds-" + Math.min(MAX_RANK, rank)).orElse(0);
                start(player, copy, seconds);
            });
        });
    }

    /** A sword-like weapon hits; a bow or crossbow shoots. A wand (bow-like, no arrows) does nothing. */
    static boolean canTurret(WeaponCopy copy) {
        Material type = copy.weapon().getType();
        return copy.swordLike() || type == Material.BOW || type == Material.CROSSBOW;
    }

    private void start(Player player, WeaponCopy copy, double seconds) {
        Location spot = spotFor(player);
        ItemDisplay display = spot.getWorld().spawn(spot, ItemDisplay.class, shown -> {
            shown.setPersistent(false);
            shown.setItemStack(copy.weapon());
            shown.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            // The sword sprite points up-right: turned 45 degrees it stands blade up, a bit above the ground.
            shown.setTransformation(new Transformation(
                    new Vector3f(0, 0.7f, 0),
                    new AxisAngle4f((float) Math.toRadians(45), 0, 0, 1),
                    new Vector3f(1.4f, 1.4f, 1.4f),
                    new AxisAngle4f()));
        });
        BukkitTask task = Bukkit.getScheduler()
                .runTaskLater(context.plugin(), () -> end(player), Math.max(1, Math.round(seconds * 20)));
        running.put(player.getUniqueId(), new Running(display, spot, !copy.swordLike(), copy, task));
        EffectUsedEvent.fire(player, ID, spot, List.of(), copy.swordLike() ? radius : bowRadius);
    }

    /** The block the player looks at when they look at the top of it; otherwise their feet. */
    private Location spotFor(Player player) {
        RayTraceResult hit = player.rayTraceBlocks(placeRange);
        if (hit != null && standsOnGround(hit.getHitBlockFace()) && hit.getHitPosition() != null) {
            return hit.getHitPosition().toLocation(player.getWorld());
        }
        return player.getLocation();
    }

    /** Only the top face of a block is ground: any other face (a wall, a ceiling) or no block puts it at the feet. */
    static boolean standsOnGround(@Nullable BlockFace face) {
        return face == BlockFace.UP;
    }

    /** One tick: the copy's own Attack Speed clock; each full action hits every hostile mob in reach. */
    private void tick(Player player) {
        Running turret = running.get(player.getUniqueId());
        if (turret == null || copies == null) {
            return;
        }
        if (!turret.display.isValid()) {
            end(player);
            return;
        }
        // Blade Orbit on the sword (Q45): the turret has its own orbiting swords (same Rank, own hit limit).
        orbits.update(orbitKey(player), player, turret.copy, BladeOrbits.countOf(turret.copy), turret.spot);
        double multiplier = turret.bow ? bowAttackSpeedMultiplier : attackSpeedMultiplier;
        WeaponCopy.Step step = WeaponCopy.advance(turret.charge, turret.copy.perSecond(multiplier));
        turret.charge = step.charge();
        for (int i = 0; i < step.actions(); i++) {
            if (turret.bow) {
                if (!shoot(player, turret)) {
                    turret.charge = 1; // stays ready until a mob comes
                    break;
                }
                continue;
            }
            List<LivingEntity> targets = ZapTargets.hostilesNear(turret.spot, radius, Integer.MAX_VALUE);
            if (targets.isEmpty()) {
                turret.charge = 1; // stays ready until a mob comes
                break;
            }
            EffectUsedEvent.fire(player, ID, turret.spot, targets.stream().map(t -> t.getLocation().getBlock()).toList(), radius);
            targets.forEach(target -> copies.hitNoKnockback(turret.copy, player, target));
        }
    }

    /**
     * One bow action: picks random hostile mobs in reach that the bow can see, one per shot (1 + Multishot's extra),
     * never the same mob twice in one action, and shoots each. False when no mob is in sight.
     */
    private boolean shoot(Player player, Running turret) {
        Location muzzle = turret.spot.clone().add(0, 1.2, 0);
        List<LivingEntity> candidates = new ArrayList<>(ZapTargets.hostilesNear(turret.spot, bowRadius, Integer.MAX_VALUE));
        candidates.removeIf(mob -> !mob.hasLineOfSight(muzzle));
        if (candidates.isEmpty()) {
            return false;
        }
        List<LivingEntity> chosen = pickDifferent(candidates, 1 + Multishot.extra(turret.copy.sources()));
        EffectUsedEvent.fire(player, ID, turret.spot, chosen.stream().map(t -> t.getLocation().getBlock()).toList(), 1);
        chosen.forEach(target -> copies.shoot(turret.copy, player, muzzle, target, shots, arrowSpeed));
        return true;
    }

    /** Up to {@code shots} different mobs picked at random: never the same twice, fewer when fewer are there. */
    static <T> List<T> pickDifferent(List<T> candidates, int shots) {
        List<T> shuffled = new ArrayList<>(candidates);
        Collections.shuffle(shuffled);
        return List.copyOf(shuffled.subList(0, Math.max(0, Math.min(shuffled.size(), shots))));
    }

    /** Removes the turret and starts the cooldown from now (the real end). */
    private void end(Player player) {
        Running turret = running.remove(player.getUniqueId());
        if (turret == null) {
            return;
        }
        turret.task.cancel();
        turret.display.remove();
        orbits.remove(orbitKey(player));
        if (cooldowns != null) {
            cooldowns.start(player, ID, recharge);
        }
        EffectUsedEvent.fire(player, ID, turret.spot, List.of(), 0);
    }

    /** The turret goes with its owner: death, leaving, another world. */
    private final class Ender implements Listener {
        @EventHandler
        public void onDeath(PlayerDeathEvent event) {
            end(event.getEntity());
        }

        /** A turret arrow only hurts hostile mobs: never a player, a villager, a pet or a passive mob in the way. */
        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onArrowHit(EntityDamageByEntityEvent event) {
            if (copies.copyOfArrow(event.getDamager()) != null && !ZapTargets.isTarget(event.getEntity())) {
                event.setCancelled(true);
            }
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            end(event.getPlayer());
        }

        @EventHandler
        public void onWorldChange(PlayerChangedWorldEvent event) {
            end(event.getPlayer());
        }
    }
}
