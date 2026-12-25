package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.curses.GlassCurse;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.weapons.PlayerDamage;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.storage.PlayerStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Glass curse (docs/cursed-runes.md, "Glass"). */
class GlassRuneTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private Zombie zombie;
    private PlayerLoadout loadout;
    private RuneRegistry runes;
    private ActiveEffects effects;
    /** The damage of each hit, after every listener. */
    private final List<Double> hits = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads, in a world that has
        // populators (Custom ores).
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        loadout = plugin.context().get(PlayerLoadout.class);
        runes = plugin.context().get(RuneRegistry.class);
        effects = plugin.context().get(ActiveEffects.class);
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        zombie = world.spawn(new Location(world, 3, 5, 3), Zombie.class);
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler(priority = EventPriority.MONITOR)
                            public void onHit(EntityDamageByEntityEvent event) {
                                hits.add(event.getDamage());
                            }
                        },
                        plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** A Cursed Rune is locked after install (curse lock): move the clock past it, as a player waits. */
    private void unlock() {
        var world = server.getWorlds().get(0);
        world.setFullTime(world.getFullTime() + 100_000);
    }

    private void glass(int rank) {
        loadout.install(player.getUniqueId(), runes.get("glass"), rank);
        effects.refresh(player);
    }

    private double maxHealth() {
        return player.getAttribute(Attribute.MAX_HEALTH).getValue();
    }

    private double hit(Entity damager, DamageCause cause, DamageType type) {
        DamageSource source = DamageSource.builder(type)
                .withCausingEntity(player)
                .withDirectEntity(damager)
                .build();
        var event = new EntityDamageByEntityEvent(damager, zombie, cause, source, 10);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    @Test
    void damageByRank() {
        assertEquals(10, hit(player, DamageCause.ENTITY_ATTACK, DamageType.PLAYER_ATTACK), 1e-9);
        for (int rank = 1; rank <= 3; rank++) {
            unlock();
            loadout.uninstall(player.getUniqueId(), 1);
            glass(rank);
            assertEquals(10 + 5 * rank,hit(player, DamageCause.ENTITY_ATTACK, DamageType.PLAYER_ATTACK), 1e-9);
        }
    }

    @Test
    void maxHealthByRankAndCurrentHealthClamped() {
        double[] expected = {15, 10, 5};
        for (int rank = 1; rank <= 3; rank++) {
            unlock();
            loadout.uninstall(player.getUniqueId(), 1);
            glass(rank);
            player.setHealth(maxHealth());
            server.getScheduler().performTicks(4);
            assertEquals(expected[rank - 1], maxHealth(), 1e-9);
            assertEquals(expected[rank - 1], player.getHealth(), 1e-9);
        }
        unlock();
        loadout.uninstall(player.getUniqueId(), 1);
        effects.refresh(player);
        server.getScheduler().performTicks(4);
        assertEquals(20, maxHealth(), 1e-9);
    }

    @Test
    void cutsOtherHealthBonusesAndNeverGoesUnderOneHeart() {
        AttributeLayers layers = new AttributeLayers(plugin);
        GlassCurse curse = new GlassCurse(layers);
        layers.set(player, Attribute.MAX_HEALTH, "bonus", 20, AttributeModifier.Operation.ADD_NUMBER);
        curse.apply(player, 50);
        assertEquals(20, maxHealth(), 1e-9);
        // A second curse multiplies.
        layers.cut(player, Attribute.MAX_HEALTH, "other_curse", 50, GlassCurse.MIN_HEALTH);
        assertEquals(10, maxHealth(), 1e-9);
        layers.clear(player, Attribute.MAX_HEALTH, "other_curse");
        layers.set(player, Attribute.MAX_HEALTH, "bonus", -16, AttributeModifier.Operation.ADD_NUMBER);
        curse.apply(player, 75);
        assertEquals(GlassCurse.MIN_HEALTH, maxHealth(), 1e-9);
        curse.apply(player, 75);
        assertEquals(GlassCurse.MIN_HEALTH, maxHealth(), 1e-9);
        curse.apply(player, 0);
        assertEquals(4, maxHealth(), 1e-9);
    }

    @Test
    void countsOnceForArrowsAndBeams() {
        glass(3);
        Arrow arrow = zombie.getWorld().spawn(zombie.getLocation(), Arrow.class);
        arrow.setShooter(player);
        plugin.context().get(ShotWeapon.class).remember(arrow, 10);
        assertEquals(25, hit(arrow, DamageCause.PROJECTILE, DamageType.ARROW), 1e-9);
        // A laser or a weapon copy beam: an arrow's damage delivered by the player.
        assertEquals(25, hit(player, DamageCause.PROJECTILE, DamageType.ARROW), 1e-9);
    }

    @Test
    void countsOnceForWeaponCopies() {
        WeaponCopies copies = plugin.context().get(WeaponCopies.class);
        WeaponCopy copy = new WeaponCopy(new ItemStack(Material.IRON_SWORD), true, 4, 1.6, List.of());
        glass(3);
        ZombieMock target = hitMob();
        copies.hit(copy, player, target);
        assertEquals(List.of(10.0), hits);
        hits.clear();
        copies.strike(copy, player, target);
        assertEquals(List.of(10.0), hits);
        // The copy itself does not carry Glass: it can only count on the hit.
        assertEquals(4, copy.hitDamage(), 1e-9);
    }

    /** MockBukkit fires no damage event for these calls: this mob fires the one Paper would. */
    private ZombieMock hitMob() {
        ZombieMock mob = new ZombieMock(server, UUID.randomUUID()) {
            @Override
            public void damage(double amount, Entity attacker) {
                fire(this, amount, DamageSource.builder(DamageType.PLAYER_ATTACK)
                        .withCausingEntity(attacker)
                        .withDirectEntity(attacker)
                        .build());
            }

            @Override
            public void damage(double amount, DamageSource source) {
                fire(this, amount, source);
            }
        };
        mob.setLocation(zombie.getLocation());
        server.registerEntity(mob);
        return mob;
    }

    private void fire(Entity mob, double amount, DamageSource source) {
        server.getPluginManager()
                .callEvent(new EntityDamageByEntityEvent(
                        source.getDirectEntity(), mob, DamageCause.ENTITY_ATTACK, source, amount));
    }

    @Test
    void runesThatHurtByThemselvesDoNotCount() {
        glass(3);
        assertEquals(10, hit(player, DamageCause.ENTITY_ATTACK, DamageType.LIGHTNING_BOLT), 1e-9);
        assertEquals(10, hit(player, DamageCause.THORNS, DamageType.THORNS), 1e-9);
        var self = new EntityDamageByEntityEvent(
                player,
                player,
                DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.PLAYER_ATTACK)
                        .withCausingEntity(player)
                        .withDirectEntity(player)
                        .build(),
                1);
        assertNull(PlayerDamage.attacker(self));
    }

    @Test
    void hurtCrackOnlyWhenAnEntityHits() {
        List<String> looks = new ArrayList<>();
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onLook(EffectUsedEvent event) {
                                looks.add(event.effectId());
                            }
                        },
                        plugin);
        glass(1);
        DamageSource fire = DamageSource.builder(DamageType.ON_FIRE).build();
        server.getPluginManager().callEvent(new EntityDamageEvent(player, DamageCause.FIRE_TICK, fire, 1));
        assertEquals(List.of(), looks);
        DamageSource bite = DamageSource.builder(DamageType.MOB_ATTACK)
                .withCausingEntity(zombie)
                .withDirectEntity(zombie)
                .build();
        server.getPluginManager()
                .callEvent(new EntityDamageByEntityEvent(zombie, player, DamageCause.ENTITY_ATTACK, bite, 1));
        assertEquals(List.of(GlassRuneModule.HURT_LOOK), looks);
    }
}
