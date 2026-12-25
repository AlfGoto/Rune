package com.alfgoto.rune.content.bearers;

import com.alfgoto.rune.gameplay.bearers.BearerAbility;
import org.bukkit.Material;
import org.bukkit.entity.Bogged;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Stray;

/**
 * Multishot on a Rune Bearer (docs/rune-bearers.md): a skeleton with a bow shoots extra arrows. The work is done by
 * {@link MultishotBearerListener} when it shoots; there is nothing to do on a beat.
 */
final class MultishotBearer implements BearerAbility {

    static final String ID = "multishot";

    @Override
    public String runeId() {
        return ID;
    }

    @Override
    public boolean canCarry(Mob mob) {
        boolean skeleton = mob instanceof Skeleton || mob instanceof Stray || mob instanceof Bogged;
        return skeleton && mob.getEquipment().getItemInMainHand().getType() == Material.BOW;
    }

    /** A stray: it does not burn in daylight. */
    @Override
    public EntityType testMob() {
        return EntityType.STRAY;
    }

    @Override
    public int periodTicks() {
        return 1200;
    }

    @Override
    public void act(Mob bearer, int rank) {
        // Nothing on a beat: it acts when it shoots.
    }
}
