package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Bukkit;

/** Weapon rules: the dagger's move speed and the bow-like shots. Base stats are in {@code ToolStats}. */
@AutoService(RuneModule.class)
public final class WeaponsModule implements RuneModule {

    /** Checks every 2 ticks (10 times a second). */
    private static final int PERIOD_TICKS = 2;

    private DaggerSpeed dagger;
    private AttackSpeed attackSpeed;
    private HurtDelay hurtDelay;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, HeartbeatModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        WeaponAttributes attributes = new WeaponAttributes(items, ctx.get(ToolLoadout.class));
        items.addRedrawer(attributes);
        ctx.listen(attributes);
        ShotWeapon shots = ctx.provide(ShotWeapon.class, new ShotWeapon(ctx.plugin()));
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        HomingTargets homing = ctx.provide(
                HomingTargets.class,
                new HomingTargets(
                        ctx.config().runeNumber(Homing.EFFECT, "cone-degrees").orElseThrow(),
                        ctx.config().runeNumber(Homing.EFFECT, "range").orElseThrow()));
        ctx.provide(LaserShot.class, new LaserShot(effects, homing));
        // Index 0 = Uncommon, the Iron Crossbow's Rarity: its rocket with no Damage Rune hits like vanilla.
        double rocketBase = ctx.config().tools().crossbowDamageByRarity().getFirst();
        ctx.listen(new BowShotListener(items, shots, effects, rocketBase));
        FlatArrows flat = new FlatArrows(
                ctx.plugin(), effects, Math.round(ctx.config().traitNumber(FlatArrows.EFFECT, "flight_seconds") * 20));
        ctx.listen(flat);
        RocketVolley volley = new RocketVolley(ctx.plugin());
        ctx.listen(volley);
        WeaponCopies copies = ctx.provide(WeaponCopies.class, new WeaponCopies(items, effects, flat, volley));
        SwingStrength swings = ctx.provide(SwingStrength.class, new SwingStrength());
        ctx.listen(swings);
        hurtDelay = new HurtDelay(copies, swings, task -> Bukkit.getScheduler().runTask(ctx.plugin(), task));
        ctx.listen(hurtDelay);
        ctx.get(BrokenToolListener.class).ignoreAttackWhen(copies::isCopyHit);
        double backstabAngle = ctx.config().traitNumber("shadow_dagger", "behind_angle");
        ctx.listen(new WeaponDamageListener(effects, copies, backstabAngle));
        ctx.listen(new InfinityListener(ctx.plugin(), items, effects));
        double spread = ctx.config().runeNumber(Multishot.EFFECT, "spread-degrees").orElse(2.4);
        double jitter = ctx.config().runeNumber(Multishot.EFFECT, "pitch-jitter-degrees").orElse(0.9);
        ctx.listen(new MultishotListener(items, effects, volley, spread, jitter));
        dagger = new DaggerSpeed(ctx.plugin(), items, ctx.config().tools());
        Heartbeat heartbeat = ctx.get(Heartbeat.class);
        heartbeat.every(PERIOD_TICKS, (player, active) -> dagger.tick(player));
        attackSpeed = ctx.provide(AttackSpeed.class, new AttackSpeed(ctx.plugin(), items));
        ctx.listen(attackSpeed);
        heartbeat.every(1, attackSpeed::tick);
        ctx.listen(new CopyArrowListener(copies));
    }

    @Override
    public void disable() {
        if (hurtDelay != null) {
            hurtDelay.close();
        }
        if (attackSpeed != null) {
            attackSpeed.clear();
        }
        if (dagger != null) {
            dagger.clear();
        }
    }
}
