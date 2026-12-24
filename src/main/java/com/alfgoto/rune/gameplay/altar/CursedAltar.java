package com.alfgoto.rune.gameplay.altar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;

/** The state of one altar. The rules are in {@link CursedAltars}. */
final class CursedAltar {

    /** A mob of the running wave and its type, so a mob that vanishes without dying can come back. */
    record WaveMob(Mob mob, EntityType type) {}

    final Location spot;
    /** What is shown: the displays and the Interaction. Never saved with the world. */
    final List<Entity> model = new ArrayList<>();
    /** Who paid and is still in: death, quitting or another world takes a player out. */
    final Set<UUID> payers = new LinkedHashSet<>();

    final Map<UUID, WaveMob> mobs = new HashMap<>();
    /** The wave that is on, from 1. 0 = nobody paid yet. */
    int wave;
    /** True once it was night while the altar stood: it is then gone at the next dawn. */
    boolean seenNight;

    CursedAltar(Location spot) {
        this.spot = spot;
    }

    boolean fighting() {
        return wave > 0;
    }
}
