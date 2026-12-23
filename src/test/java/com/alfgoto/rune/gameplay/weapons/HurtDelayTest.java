package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** A hit of a player leaves no hurt delay on a mob; a weak click, other damage and players keep it. */
class HurtDelayTest {

    private ServerMock server;
    private PlayerMock player;
    private Zombie zombie;
    private float attackBar = 1;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = new PlayerMock(server, "hitter") {
            @Override
            public float getAttackCooldown() {
                return attackBar;
            }
        };
        server.addPlayer(player);
        MockBukkit.load(RunePlugin.class);
        zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        server.getScheduler().performOneTick();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void hit(LivingEntity target, DamageCause cause, DamageType type) {
        target.setNoDamageTicks(15);
        DamageSource source = DamageSource.builder(type)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        server.getPluginManager().callEvent(new EntityDamageByEntityEvent(player, target, cause, source, 4.0));
    }

    @Test
    void aZapLeavesNoDelayThenTheMobIsNormalAgain() {
        hit(zombie, DamageCause.LIGHTNING, DamageType.LIGHTNING_BOLT);
        assertEquals(0, zombie.getNoDamageTicks());
        assertEquals(0, zombie.getMaximumNoDamageTicks()); // what the game sets the delay to, after the event
        server.getScheduler().performOneTick();
        assertEquals(20, zombie.getMaximumNoDamageTicks());
    }

    @Test
    void aFullSwingLeavesNoDelayButAWeakClickDoes() {
        attackBar = 0.4f;
        server.getPluginManager().callEvent(new PrePlayerAttackEntityEvent(player, zombie, true));
        hit(zombie, DamageCause.ENTITY_ATTACK, DamageType.PLAYER_ATTACK);
        assertEquals(20, zombie.getMaximumNoDamageTicks());
        assertEquals(15, zombie.getNoDamageTicks());

        attackBar = 1;
        server.getPluginManager().callEvent(new PrePlayerAttackEntityEvent(player, zombie, true));
        hit(zombie, DamageCause.ENTITY_ATTACK, DamageType.PLAYER_ATTACK);
        assertEquals(0, zombie.getMaximumNoDamageTicks());
    }

    @Test
    void playersAndOtherDamageKeepTheDelay() {
        PlayerMock other = server.addPlayer();
        hit(other, DamageCause.PROJECTILE, DamageType.ARROW);
        assertEquals(15, other.getNoDamageTicks());

        zombie.setNoDamageTicks(15);
        server.getPluginManager().callEvent(new EntityDamageEvent(
                zombie, DamageCause.LAVA, DamageSource.builder(DamageType.LAVA).build(), 4.0));
        assertEquals(15, zombie.getNoDamageTicks());
        assertEquals(20, zombie.getMaximumNoDamageTicks());
    }
}
