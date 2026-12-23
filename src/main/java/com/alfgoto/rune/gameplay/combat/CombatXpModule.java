package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.danger.DangerLevel;
import com.alfgoto.rune.gameplay.danger.DangerModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.weapons.Burning;
import com.alfgoto.rune.gameplay.weapons.BurningModule;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.gameplay.weapons.WitherModule;
import com.alfgoto.rune.gameplay.weapons.Withering;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Job XP for kills: Combat for sword-like weapons, Archery for arrows. Config: {@code combat.kill-xp}. */
@AutoService(RuneModule.class)
public final class CombatXpModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(JobsModule.class, DangerModule.class, ItemsModule.class, WeaponsModule.class, WitherModule.class,
                BurningModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        KillXpSettings settings = KillXpSettings.read(ctx.plugin().getConfig());
        DangerLevel danger = ctx.get(DangerLevel.class);
        WeaponCopies copies = ctx.get(WeaponCopies.class);
        ShotWeapon shots = ctx.get(ShotWeapon.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        KillWeapon weapons = ctx.provide(KillWeapon.class, new KillWeapon(
                KillXpListener.swordLike(items),
                KillXpListener.bowLike(items),
                copies::hittingWeapon,
                ctx.get(Withering.class)::hurtingWeapon,
                shot -> {
                    var copy = copies.copyOfArrow(shot);
                    return copy != null ? copy.weapon() : shots.weaponOf(shot).orElse(null);
                },
                ctx.get(Burning.class)::hurtingWeapon));
        ctx.listen(new KillXpListener(
                ctx.plugin(),
                settings,
                location -> danger.at(location).total(),
                weapons,
                ctx.get(JobRegistry.class),
                ctx.get(JobProgress.class)));
    }
}
