package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.List;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** The Turret never pushes mobs back; Blade Orbit keeps the knockback. MockBukkit has no knockback, so a stub mob is used. */
class WeaponCopiesKnockbackTest {

    private static final Vector BEFORE = new Vector(0, 0, 0);
    private static final Vector PUSHED = new Vector(1, 0.4, 1);

    /** A mob whose damage() sets a new velocity, like knockback does. */
    private static LivingEntity mob(Vector[] velocity) {
        return (LivingEntity) Proxy.newProxyInstance(
                LivingEntity.class.getClassLoader(), new Class<?>[] {LivingEntity.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getVelocity" -> {
                            return velocity[0].clone();
                        }
                        case "setVelocity" -> {
                            velocity[0] = ((Vector) args[0]).clone();
                            return null;
                        }
                        case "damage" -> {
                            velocity[0] = PUSHED.clone();
                            return null;
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
                });
    }

    private static WeaponCopy copy() {
        return new WeaponCopy(null, true, 6, 1.6, List.of());
    }

    @Test
    void hitNoKnockbackPutsTheVelocityBack() {
        Vector[] velocity = {BEFORE.clone()};
        new WeaponCopies(null, null, null, null).hitNoKnockback(copy(), null, mob(velocity));
        assertEquals(BEFORE, velocity[0]);
    }

    @Test
    void hitKeepsTheKnockback() {
        Vector[] velocity = {BEFORE.clone()};
        new WeaponCopies(null, null, null, null).hit(copy(), null, mob(velocity));
        assertEquals(PUSHED, velocity[0]);
    }
}
