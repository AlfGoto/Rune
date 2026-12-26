package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.items.CombatRelicsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.curses.GamblerRoll;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.PlayerDamage;
import com.alfgoto.rune.gameplay.weapons.PlayerDamageModule;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The Gambler Rune: Cursed, on weapons. Each damage event of the weapon rolls once ({@link GamblerRoll}), after every
 * damage % and extra, so the roll multiplies the result. Numbers: config, "runes.gambler".
 */
@AutoService(RuneModule.class)
public final class GamblerModule implements RuneModule {

    static final String ID = "gambler";

    /** The look of a roll: {@code radius} of the event is the luck (0 to 1). */
    static final String ROLL_LOOK = "gambler";

    static final String MISS_LOOK = "gambler_miss";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                PlayerDamageModule.class,
                WeaponsModule.class,
                // Its listener must come first at the same priority: Warden's Fang adds its extra at HIGHEST.
                CombatRelicsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE))
                .valueIsRank(3)
                .require("max", "max-per-rank", "miss", "miss-per-rank", "jackpot-luck")
                .describe("max", rank -> numbers(ctx).maxAt(rank))
                .describe("miss", rank -> numbers(ctx).missAt(rank))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ctx.listen(new Dice(
                numbers(ctx),
                ctx.config().runeNumber(ID, "jackpot-luck").orElse(1),
                ctx.get(ActiveEffects.class),
                ctx.get(WeaponCopies.class),
                ctx.get(ShotWeapon.class),
                ctx.get(ToolLoadout.class),
                ThreadLocalRandom.current()));
    }

    private static GamblerRoll.Numbers numbers(RuneContext ctx) {
        var config = ctx.config();
        return new GamblerRoll.Numbers(
                config.runeNumber(ID, "max").orElse(1),
                config.runeNumber(ID, "max-per-rank").orElse(0),
                config.runeNumber(ID, "miss").orElse(0),
                config.runeNumber(ID, "miss-per-rank").orElse(0));
    }

    /** The Rank of Gambler among {@code sources}; 0 without it. */
    static int rank(List<Stacking.Source> sources) {
        return (int) Math.round(Stacking.total(ID, sources));
    }

    /**
     * Rolls the dice on each weapon hit. HIGHEST, after the damage % (NORMAL) and after Warden's Fang (HIGHEST, its
     * module is enabled first), so it is the last word: a miss stays 0.
     */
    static final class Dice implements Listener {

        private final GamblerRoll.Numbers numbers;
        private final double jackpotLuck;
        private final ActiveEffects effects;
        private final WeaponCopies copies;
        private final ShotWeapon shots;
        private final ToolLoadout loadout;
        private final RandomGenerator random;

        Dice(
                GamblerRoll.Numbers numbers,
                double jackpotLuck,
                ActiveEffects effects,
                WeaponCopies copies,
                ShotWeapon shots,
                ToolLoadout loadout,
                RandomGenerator random) {
            this.numbers = numbers;
            this.jackpotLuck = jackpotLuck;
            this.effects = effects;
            this.copies = copies;
            this.shots = shots;
            this.loadout = loadout;
            this.random = random;
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onHit(EntityDamageByEntityEvent event) {
            Player player = PlayerDamage.attacker(event);
            if (player == null) {
                return;
            }
            int rank = rank(weaponSources(event, player));
            if (rank < 1) {
                return;
            }
            GamblerRoll.Result result = GamblerRoll.roll(numbers, rank, random);
            event.setDamage(event.getDamage() * result.factor());
            var at = event.getEntity().getLocation().add(0, 1, 0);
            if (result.miss()) {
                EffectUsedEvent.fire(player, MISS_LOOK, at, List.of(), 0);
            } else {
                // Luck over the jackpot line is told to the look as 1: the gold burst.
                double told = result.luck() >= jackpotLuck ? 1 : Math.min(result.luck(), 0.99);
                EffectUsedEvent.fire(player, ROLL_LOOK, at, List.of(), told);
            }
        }

        /** The Runes of the weapon behind this hit: the copy that hits, the weapon that shot, else the held one. */
        private List<Stacking.Source> weaponSources(EntityDamageByEntityEvent event, Player player) {
            WeaponCopy hitting = copies.hittingCopy();
            if (hitting != null) {
                return hitting.sources();
            }
            Entity damager = event.getDamager();
            if (!(damager instanceof Player)) {
                WeaponCopy shot = copies.copyOfArrow(damager);
                if (shot != null) {
                    return shot.sources();
                }
                ItemStack weapon = shots.weaponOf(damager).orElse(null);
                return weapon == null ? List.of() : loadout.sources(weapon, player);
            }
            return effects.tool(player);
        }
    }
}
