package com.alfgoto.rune.content.bearers;

import com.alfgoto.rune.gameplay.bearers.BearerAbility;
import com.alfgoto.rune.gameplay.weapons.BladeOrbits;
import java.util.Locale;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;

/**
 * Blade Orbit on a Rune Bearer (docs/rune-bearers.md): a zombie holds a sword and copies of it turn around it and cut
 * players who come close. The orbit is the shared {@link BladeOrbits}; the swords only hurt players. They go away
 * with the Bearer ({@link #onRemoved}).
 */
final class BladeOrbitBearer implements BearerAbility {

    static final String ID = BladeOrbits.EFFECT;

    /** Numbers of config {@code blade-orbit-bearer}. */
    record Settings(int baseSwords, double damage, Material sword, Set<String> angryOnly) {}

    private final Settings settings;
    private final BladeOrbits orbits;

    BladeOrbitBearer(Settings settings, BladeOrbits orbits) {
        this.settings = settings;
        this.orbits = orbits;
    }

    @Override
    public String runeId() {
        return ID;
    }

    /** The zombie family (husk, drowned...). */
    @Override
    public boolean canCarry(Mob mob) {
        return mob instanceof Zombie;
    }

    @Override
    public EntityType testMob() {
        return EntityType.HUSK;
    }

    /** Every tick: the swords turn smoothly. */
    @Override
    public int periodTicks() {
        return 1;
    }

    @Override
    public void act(Mob bearer, int rank) {
        // Neutral mobs (zombified piglin): the swords only turn while it is angry at a player.
        if (settings.angryOnly().contains(bearer.getType().name().toLowerCase(Locale.ROOT))
                && !(bearer.getTarget() instanceof Player)) {
            orbits.remove(bearer.getUniqueId());
            return;
        }
        var equipment = bearer.getEquipment();
        if (equipment == null) {
            return;
        }
        ItemStack hand = equipment.getItemInMainHand();
        if (!hand.getType().name().endsWith("_SWORD")) {
            hand = new ItemStack(settings.sword());
            equipment.setItemInMainHand(hand);
            equipment.setItemInMainHandDropChance(0f);
        }
        orbits.updateAgainstPlayers(bearer.getUniqueId(), bearer, hand, swords(rank), settings.damage());
    }

    /** Rank 1 / 2 / 3 = 2 / 3 / 4 swords. */
    int swords(int rank) {
        return Math.min(BladeOrbits.MAX_RANK, settings.baseSwords() + rank);
    }

    @Override
    public void onRemoved(Mob bearer) {
        orbits.remove(bearer.getUniqueId());
    }
}
