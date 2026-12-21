package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.HomingListener;
import com.alfgoto.rune.gameplay.weapons.HomingModule;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Arrow Rain (docs/jobs/combat-archery.md, Q15 / Q16): Epic Active Rune, bow-like, Max Rank 4. Sneak + right-click:
 * one volley centred where the player looks, up to {@code range} blocks. The value is the radius (3 / 5 / 7 / 9).
 * The edge of the circle shows at once; the arrows fall {@code delay-ticks} later and have landed {@code land-ticks}
 * after that (beams land at once). Nothing aimed: nothing happens and no cooldown starts. The volley is {@link ArrowRain}. Numbers: config {@code runes.arrow_rain}.
 */
@AutoService(RuneModule.class)
public final class ArrowRainModule implements RuneModule {

    static final String ID = "arrow_rain";
    static final String VOLLEY_ID = "arrow_rain_volley";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ItemsModule.class,
                WeaponsModule.class,
                HomingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.BOW_LIKE))
                .require("range", "arrows-per-radius", "height", "arrow-speed", "delay-ticks", "land-ticks", "stay-ticks")
                .active(() -> build(ctx))
                .register();
    }

    private Effect<RuneClickEvent> build(RuneContext ctx) {
        var config = ctx.config();
        double range = config.runeNumber(ID, "range").getAsDouble();
        int delayTicks = (int) config.runeNumber(ID, "delay-ticks").getAsDouble();
        int landTicks = (int) config.runeNumber(ID, "land-ticks").getAsDouble();
        int stayTicks = (int) config.runeNumber(ID, "stay-ticks").getAsDouble();
        ArrowRain.Settings settings = new ArrowRain.Settings(
                (int) config.runeNumber(ID, "arrows-per-radius").getAsDouble(),
                (int) config.runeNumber(ID, "height").getAsDouble(),
                config.runeNumber(ID, "arrow-speed").getAsDouble());
        WeaponCopies copies = ctx.get(WeaponCopies.class);
        ArrowRain rain = new ArrowRain(
                settings,
                copies,
                ctx.get(ShotWeapon.class),
                ctx.get(LaserShot.class),
                ctx.get(ItemRegistry.class),
                ctx.get(HomingListener.class));
        ctx.listen(rain);
        return effect(
                player -> ArrowRain.aim(player, range),
                (player, tool) -> copies.copyOf(player, tool),
                (player, copy, center, radius) -> {
                    EffectUsedEvent.fire(player, ID, center, List.of(), radius);
                    Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> {
                        if (!player.isOnline() || player.isDead() || !player.getWorld().equals(center.getWorld())) {
                            return;
                        }
                        ArrowRain.Volley volley = rain.volley(player, copy, center, radius);
                        if (volley.arrows().isEmpty()) {
                            rain.land(volley); // beams
                            return;
                        }
                        Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> rain.land(volley), landTicks);
                        Bukkit.getScheduler().runTaskLater(
                                ctx.plugin(), () -> volley.arrows().forEach(Entity::remove), stayTicks);
                    }, delayTicks);
                });
    }

    /** Starts one volley (the circle, then the arrows). */
    @FunctionalInterface
    interface Cast {
        void cast(Player player, WeaponCopy copy, Location center, int radius);
    }

    /** The weapon copy of the tool that was clicked, or empty when it is not a weapon. */
    @FunctionalInterface
    interface Copier {
        Optional<WeaponCopy> copy(Player player, ItemStack tool);
    }

    /**
     * The click Effect. Its Condition fails when nothing is aimed, so no cooldown starts ({@code aim} gives null at the
     * sky or too far).
     */
    static Effect<RuneClickEvent> effect(Function<Player, @Nullable Location> aim, Copier copier, Cast cast) {
        return Effect.builder(ID, EffectTriggers.CLICK)
                .when(context -> aim.apply(context.player()) != null)
                .when(context -> copier.copy(context.player(), context.event().item()).isPresent())
                .does(click -> {
                    Location center = aim.apply(click.player());
                    copier.copy(click.player(), click.event().item())
                            .ifPresent(copy -> cast.cast(
                                    click.player(), copy, center, (int) Math.round(click.value())));
                });
    }
}
