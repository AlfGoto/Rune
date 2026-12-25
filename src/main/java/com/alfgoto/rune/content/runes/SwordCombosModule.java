package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.weapons.BladeOrbits;
import com.alfgoto.rune.gameplay.weapons.SwordBudget;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.gameplay.woodcutting.ThrownSwordHooks;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Sword combos (docs/jobs/combat-archery/sword-combos.md): a thrown sword (Boomerang and each Multishot copy) hits as the
 * weapon's copy, so Veinstrike starts from it, and carries its own Blade Orbit while it flies. It also provides the
 * {@link SwordBudget} that caps the orbiting swords in the air (the parked Flying Sword uses it too).
 * Numbers: config {@code runes.sword_combos}.
 */
@AutoService(RuneModule.class)
public final class SwordCombosModule implements RuneModule {

    static final String ID = "sword_combos";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(WeaponsModule.class, BladeOrbitModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        SwordBudget budget = ctx.provide(
                SwordBudget.class,
                new SwordBudget(new SwordBudget.Limits(
                        (int) config.runeNumber(ID, "max-swords-per-orbit").getAsDouble(),
                        (int) config.runeNumber(ID, "max-swords-per-player").getAsDouble(),
                        (int) config.runeNumber(ID, "max-swords-in-air").getAsDouble())));
        ctx.provide(
                ThrownSwordHooks.class, new Thrown(ctx.get(WeaponCopies.class), ctx.get(BladeOrbits.class), budget));
    }

    /** The orbit of one thrown sword: the copy is taken once, at the first tick of the flight. */
    private record Flight(@Nullable UUID key, @Nullable WeaponCopy copy) {}

    private static final class Thrown implements ThrownSwordHooks {
        private final WeaponCopies copies;
        private final BladeOrbits orbits;
        private final SwordBudget budget;
        private final Map<UUID, Flight> flights = new HashMap<>();

        Thrown(WeaponCopies copies, BladeOrbits orbits, SwordBudget budget) {
            this.copies = copies;
            this.orbits = orbits;
            this.budget = budget;
        }

        @Override
        public void hit(Player owner, ItemStack weapon, LivingEntity target, Runnable plainHit) {
            WeaponCopy copy = copies.copyOf(owner, weapon).orElse(null);
            if (copy == null) {
                plainHit.run();
            } else {
                copies.during(copy, plainHit);
            }
        }

        @Override
        public void flying(UUID flight, Player owner, ItemStack weapon, Location at) {
            Flight mine = flights.get(flight);
            if (mine == null) {
                WeaponCopy copy = copies.copyOf(owner, weapon).filter(WeaponCopy::swordLike).orElse(null);
                mine = copy == null || BladeOrbits.countOf(copy) <= 0
                        ? new Flight(null, null) // no orbit on this sword: never look again
                        : new Flight(BladeOrbits.key(flight, "thrown"), copy);
                flights.put(flight, mine);
            }
            if (mine.key() == null || mine.copy() == null) {
                return;
            }
            int count = budget.grant(mine.key(), owner.getUniqueId(), BladeOrbits.countOf(mine.copy()));
            orbits.update(mine.key(), owner, mine.copy(), count, at.clone().subtract(0, orbits.height(), 0));
        }

        @Override
        public void landed(UUID flight) {
            Flight mine = flights.remove(flight);
            if (mine != null && mine.key() != null) {
                orbits.remove(mine.key());
                budget.release(mine.key());
            }
        }
    }
}
