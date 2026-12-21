package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.items.RareArcheryWeaponsModule;
import com.alfgoto.rune.content.items.WandsModule;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.HomingListener;
import com.alfgoto.rune.gameplay.weapons.HomingModule;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Allay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/**
 * Allay Marksman (docs/jobs/combat-archery.md, Q19/Q32/Q45): Epic Allay Rune, no Rank, bow-like weapons. While the
 * weapon is in the hotbar or offhand (held or not), the Allay shoots the hostile mob <b>nearest to the player</b> (that
 * it can see) with a {@link WeaponCopy} of the weapon: arrows, or beams for a wand or a bow with the Laser Rune. It has
 * <b>its own draw</b> ({@link Clock}): it shoots whenever the copy is fully drawn (or its laser is ready), whatever
 * the player does. A ready shot waits while no mob is near. No ammo is used. Numbers: config
 * {@code runes.allay_marksman}.
 */
@AutoService(RuneModule.class)
public final class AllayMarksmanModule implements RuneModule {

    static final String ID = "allay_marksman";

    /** Gravity of an arrow, in blocks per tick per tick. */
    private static final double ARROW_GRAVITY = 0.05;

    /** After a miss, ticks before a ready copy looks for a mob again (an entity scan is not free). */
    private static final int RETRY_TICKS = 5;

    private final Map<UUID, Clock> clocks = new HashMap<>();

    /**
     * How a copy shoots: beams or arrows, the beam's look and range, shots (reloads) per second, Multishot's extra
     * projectiles and the bolts of one reload (Repeater, else 1).
     */
    record Shot(boolean beam, String look, double range, double perSecond, int extra, int bolts) {}

    /** The copy's own draw: full = ready. A Repeater then gives its bolts one by one before it reloads. */
    static final class Clock {
        private double charge = 1;
        private int bolts;
        private int wait;
        private int retry;

        /** One tick. True when a shot is due now; then call {@link #fired} or {@link #hold}. */
        boolean tick(double perSecond) {
            if (retry > 0) {
                retry--;
                return false;
            }
            if (bolts > 0) {
                wait = Math.max(0, wait - 1);
                return wait == 0;
            }
            WeaponCopy.Step step = WeaponCopy.advance(charge, perSecond);
            charge = step.charge();
            return step.actions() > 0;
        }

        /** The due shot could not happen (no mob): it stays ready and is due again {@link #RETRY_TICKS} later. */
        void hold() {
            if (bolts == 0) {
                charge = 1;
            }
            retry = RETRY_TICKS - 1;
        }

        /** The due shot happened: {@code boltsPerReload} shots come from one full draw, {@code gap} ticks apart. */
        void fired(int boltsPerReload, int gap) {
            bolts = bolts > 0 ? bolts - 1 : Math.max(1, boltsPerReload) - 1;
            wait = gap;
        }
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ItemsModule.class,
                AllayModule.class,
                HeartbeatModule.class,
                WeaponsModule.class,
                HomingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                .model(ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.BOW_LIKE))
                .look(RuneLook.ALLAY)
                .require("range", "arrow-speed", "bolt-gap-ticks")
                .describe("range")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        var marksman = new Marksman(ctx);
        AllayService allay = ctx.get(AllayService.class);
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        allay.registerHeld(ID, Material.BOW);
        ctx.listen(marksman);
        ctx.get(Heartbeat.class).every(1, (player, sources) -> {
            if (player.isDead()) {
                return;
            }
            var body = allay.allayOf(player);
            var tool = body.isEmpty() ? Optional.<ActiveEffects.HotbarTool>empty() : effects.allayTool(player, ID);
            if (tool.isEmpty()) {
                clocks.remove(player.getUniqueId());
                return;
            }
            marksman.copies
                    .copyOf(player.getInventory().getItem(tool.get().slot()), tool.get().sources())
                    .filter(copy -> !copy.swordLike())
                    .ifPresent(copy -> marksman.tick(player, body.get(), copy));
        });
    }

    /** What shoots: holds the services and numbers of one enabled module. */
    private final class Marksman implements Listener {

        private final RuneConfig config;
        private final ItemRegistry items;
        private final AllayService allay;
        private final WeaponCopies copies;
        private final ShotWeapon shots;
        private final LaserShot laser;
        private final HomingListener homing;
        private final NamespacedKey arrowKey;
        private final double range;
        private final double arrowSpeed;
        private final int boltGap;

        Marksman(RuneContext ctx) {
            this.config = ctx.config();
            this.items = ctx.get(ItemRegistry.class);
            this.allay = ctx.get(AllayService.class);
            this.copies = ctx.get(WeaponCopies.class);
            this.shots = ctx.get(ShotWeapon.class);
            this.laser = ctx.get(LaserShot.class);
            this.homing = ctx.get(HomingListener.class);
            this.arrowKey = new NamespacedKey(ctx.plugin(), ID);
            this.range = config.runeNumber(ID, "range").orElseThrow();
            this.arrowSpeed = config.runeNumber(ID, "arrow-speed").orElseThrow();
            this.boltGap = (int) config.runeNumber(ID, "bolt-gap-ticks").orElseThrow();
        }

        void tick(Player player, Allay body, WeaponCopy copy) {
            Optional<RuneItem> item = items.of(copy.weapon());
            if (item.isEmpty() || !body.getWorld().equals(player.getWorld())) {
                return;
            }
            Shot shot = shotOf(config, item.get(), items.toolStats(item.get()).orElseThrow().kind(), copy);
            Clock clock = clocks.computeIfAbsent(player.getUniqueId(), id -> new Clock());
            if (!clock.tick(shot.perSecond())) {
                return;
            }
            Location muzzle = body.getEyeLocation();
            Optional<LivingEntity> target = ZapTargets.hostilesNear(player.getLocation(), range, Integer.MAX_VALUE)
                    .stream()
                    .filter(mob -> !shot.beam() || centre(mob).distance(muzzle.toVector()) <= shot.range())
                    .filter(mob -> mob.hasLineOfSight(muzzle))
                    .findFirst();
            if (target.isEmpty()) {
                clock.hold();
                return;
            }
            allay.show(player, copy.weapon().getType());
            if (shot.beam()) {
                beams(player, muzzle, target.get(), copy, shot);
            } else {
                arrows(player, muzzle, target.get(), copy, shot);
            }
            clock.fired(shot.bolts(), boltGap);
        }

        private void arrows(Player player, Location muzzle, LivingEntity target, WeaponCopy copy, Shot shot) {
            Vector aim = aim(muzzle.toVector(), centre(target), arrowSpeed);
            double step = config.runeNumber(Multishot.EFFECT, "spread-degrees").orElseThrow();
            List<AbstractArrow> arrows = new ArrayList<>();
            for (int i = 0; i <= shot.extra(); i++) {
                // The first goes at the mob, Multishot's extra ones fan out around it, like the player's shot.
                double yaw = i == 0 ? 0 : Multishot.yawOffset(i - 1, step);
                Vector turned = aim.clone().rotateAroundY(Math.toRadians(yaw));
                AbstractArrow arrow = copies.shoot(copy, player, muzzle, turned, shots, arrowSpeed);
                arrow.getPersistentDataContainer().set(arrowKey, PersistentDataType.BYTE, (byte) 1);
                arrows.add(arrow);
            }
            homing.track(player, arrows, copy.sources());
            EffectUsedEvent.fire(player, ID, muzzle, List.of(), 0);
        }

        private void beams(Player player, Location muzzle, LivingEntity target, WeaponCopy copy, Shot shot) {
            Vector direction = centre(target).subtract(muzzle.toVector());
            Location from = muzzle.clone();
            if (direction.lengthSquared() > 1e-6) {
                from.setDirection(direction);
            }
            double step = config.runeNumber(LaserRuneModule.ID, "multishot-spread-degrees").orElseThrow();
            for (int i = 0; i <= shot.extra(); i++) {
                double yaw = i == 0 ? 0 : Multishot.yawOffset(i - 1, step);
                copies.beam(copy, player, from, laser, shot.look(), shot.range(), yaw);
            }
        }

        /** The Allay's arrows fly through everything but hostile mobs: the player, pets, villagers, Allays. */
        @EventHandler(priority = EventPriority.HIGH)
        public void onArrowHit(ProjectileHitEvent event) {
            if (event.getHitEntity() != null
                    && event.getEntity().getPersistentDataContainer().has(arrowKey, PersistentDataType.BYTE)
                    && !ZapTargets.isTarget(event.getHitEntity())) {
                event.setCancelled(true);
            }
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            clocks.remove(event.getPlayer().getUniqueId());
        }
    }

    /**
     * How {@code copy} shoots, like its weapon does in the player's hand. A wand: one beam of its own range (the Laser
     * Rune and Multishot do nothing on it). A bow or crossbow with the Laser Rune: beams of that Rank's range, ready
     * again after the laser cooldown. Else arrows, one draw per action of its Attack Speed.
     */
    static Shot shotOf(RuneConfig config, RuneItem item, ToolKind kind, WeaponCopy copy) {
        List<Stacking.Source> sources = copy.sources();
        if (kind == ToolKind.WAND) {
            double reach = Stacking.total(WandsModule.RANGE_EFFECT, sources);
            return new Shot(true, WandsModule.lookId(item.rarity()), reach, copy.perSecond(), 0, 1);
        }
        int extra = Multishot.extra(sources);
        int rank = (int) Stacking.total(LaserRuneModule.ID, sources);
        if (rank > 0) {
            double seconds = LaserShot.cooldownSeconds(
                    config.runeNumber(LaserRuneModule.ID, "cooldown-seconds").orElse(1),
                    Stacking.total(AttackSpeed.EFFECT, sources));
            return new Shot(true, LaserRuneModule.ID, LaserRuneModule.range(config, rank), 1 / seconds, extra, 1);
        }
        int bolts = (int) Math.max(1, Stacking.total(RareArcheryWeaponsModule.BOLTS_EFFECT, sources));
        return new Shot(false, "", 0, copy.perSecond(), extra, bolts);
    }

    private static Vector centre(LivingEntity mob) {
        return mob.getBoundingBox().getCenter();
    }

    /** The aim from {@code from} at {@code to}, raised by what an arrow of {@code speed} falls on the way. */
    static Vector aim(Vector from, Vector to, double speed) {
        double ticks = from.distance(to) / Math.max(0.1, speed);
        return to.clone().add(new Vector(0, ARROW_GRAVITY * ticks * ticks / 2, 0)).subtract(from);
    }
}
