package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.curses.GamblerRoll;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Zombie;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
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

/** The Gambler listener (docs/cursed-runes.md, "Gambler"): the roll multiplies last. Seeded dice. */
class GamblerModuleTest {

    private static final GamblerRoll.Numbers NUMBERS = new GamblerRoll.Numbers(3, 1, 20, 10);

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private Zombie zombie;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private ActiveEffects effects;
    private final Deque<Double> draws = new ArrayDeque<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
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
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(ActiveEffects.class);
        zombie = world.spawn(new Location(world, 3, 5, 3), Zombie.class);
        // Swap the plugin's Dice (real random) for one whose draws the test gives, at the same priority.
        for (var registered : EntityDamageByEntityEvent.getHandlerList().getRegisteredListeners()) {
            if (registered.getListener() instanceof GamblerModule.Dice) {
                HandlerList.unregisterAll(registered.getListener());
            }
        }
        RandomGenerator random = new RandomGenerator() {
            @Override
            public long nextLong() {
                throw new UnsupportedOperationException();
            }

            @Override
            public double nextDouble() {
                return draws.removeFirst();
            }
        };
        server.getPluginManager()
                .registerEvents(
                        new GamblerModule.Dice(
                                NUMBERS,
                                0.9,
                                effects,
                                plugin.context().get(WeaponCopies.class),
                                plugin.context().get(ShotWeapon.class),
                                loadout,
                                random),
                        plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void hold(String id) {
        ItemStack stack = items.create(items.get(id), 1);
        var gambler = plugin.context().get(RuneRegistry.class).get("gambler");
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(stack, gambler, 1));
        player.getInventory().setItemInMainHand(stack);
        effects.refresh(player);
    }

    private double hit(double damage) {
        DamageSource source = DamageSource.builder(DamageType.PLAYER_ATTACK)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        var event = new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, source, damage);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    @Test
    void theRollMultipliesTheDamage() {
        hold("ironbound_sword");
        // Not a miss (0.5 >= 0.2), then a luck of 0.5: x1.5 on 10.
        draws.add(0.5);
        draws.add(0.5);
        assertEquals(15, hit(10), 1e-9);
    }

    @Test
    void aMissIsZeroEvenWithWardensFang() {
        hold("wardens_fang");
        // Fang adds a share of the max health at HIGHEST; the roll comes after it. A miss (0.1 < 0.2) stays 0.
        draws.add(0.1);
        assertEquals(0, hit(10), 1e-9);
    }

    @Test
    void theRollMultipliesWardensFangExtraToo() {
        hold("wardens_fang");
        // Proves Fang adds damage here: a landed roll of x1.5 gives more than 10 x 1.5, so the order is Fang, then roll.
        draws.add(0.5);
        draws.add(0.5);
        assertTrue(hit(10) > 15 + 1e-9);
    }

    @Test
    void oneRollPerDamageEvent() {
        hold("ironbound_sword");
        draws.add(0.5);
        draws.add(0.5);
        hit(10);
        // Both draws used by one roll: a second roll for the same event would have thrown.
        assertEquals(0, draws.size());
    }
}
