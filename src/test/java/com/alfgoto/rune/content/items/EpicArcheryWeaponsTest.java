package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.Infinity;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.CowMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Siege Crossbow and Storm Bow (docs/jobs/combat-archery.md, "Archery weapons"). */
class EpicArcheryWeaponsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ActiveEffects effects;

    private Player player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit reports what it lacks by SKIPPING the test, so keep this setup: the player joins before the
        // plugin loads (no getVirtualHost for the pack join listener), in a world that has populators (Custom ores).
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
        player.teleport(new Location(world, 0, 64, 0));
        items = plugin.context().get(ItemRegistry.class);
        effects = plugin.context().get(ActiveEffects.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ToolStats stats(String id) {
        return items.toolStats(items.get(id)).orElseThrow();
    }

    private Player holding(String id) {
        player.getInventory().setItemInMainHand(items.create(items.get(id), 1));
        effects.refresh(player);
        return player;
    }

    private Arrow shoot(Player player) {
        Arrow arrow = player.getWorld().spawn(player.getLocation(), Arrow.class);
        arrow.setShooter(player);
        server.getPluginManager().callEvent(new EntityShootBowEvent(
                player, player.getInventory().getItemInMainHand(), null, arrow, EquipmentSlot.HAND, 1f, false));
        return arrow;
    }

    @Test
    void rarityKindAndStats() {
        assertEquals(Rarity.EPIC, items.get("siege_crossbow").rarity());
        assertEquals(Rarity.EPIC, items.get("storm_bow").rarity());
        assertEquals(ToolKind.CROSSBOW, stats("siege_crossbow").kind());
        assertEquals(ToolKind.BOW, stats("storm_bow").kind());
        assertEquals(12.0, stats("siege_crossbow").damage(), 1e-9);
        assertEquals(0.8, stats("siege_crossbow").attackSpeed(), 1e-9);
        assertEquals(9.0, stats("storm_bow").damage(), 1e-9);
        assertEquals(1.0, stats("storm_bow").attackSpeed(), 1e-9);
    }

    @Test
    void stormBowHasLightningAndBuiltInInfinity() {
        Player player = holding("storm_bow");
        assertEquals(15.0, Stacking.total(ArrowLightningListener.EFFECT, effects.tool(player)), 1e-9);
        assertEquals(0.70, Infinity.chance(effects.tool(player)), 1e-9);
    }

    @Test
    void siegeCrossbowBoltsPierceEveryMob() {
        // One player: shoot with the Siege Crossbow first, then with the Iron Crossbow.
        assertEquals(127, shoot(holding("siege_crossbow")).getPierceLevel());
        assertEquals(0, shoot(holding("iron_crossbow")).getPierceLevel());
    }

    @Test
    void aTurretBoltFromASiegeCrossbowPiercesToo() {
        WeaponCopies copies = plugin.context().get(WeaponCopies.class);
        Player player = holding("siege_crossbow");
        WeaponCopy copy = copies.copyOf(player, player.getInventory().getItemInMainHand()).orElseThrow();
        Zombie zombie = player.getWorld().spawn(player.getLocation().add(5, 0, 0), Zombie.class);
        Arrow arrow = copies.shoot(
                copy, player, player.getLocation(), zombie, plugin.context().get(ShotWeapon.class), 3);
        assertEquals(127, arrow.getPierceLevel());
    }

    /**
     * Shoots and lands one arrow on a zombie (or on the cow next to it), with a fixed roll. Returns the damage taken by
     * that zombie, the cow, and a second zombie in the corner of the scan box (2.8 blocks away).
     */
    private double[] land(double roll, boolean onCow) {
        Player player = holding("storm_bow");
        World world = player.getWorld();
        Location spot = new Location(world, 20, 64, 20);
        // MockBukkit has no damage(amount, source): these two only record it.
        double[] taken = new double[3];
        ZombieMock zombie = new ZombieMock(server, UUID.randomUUID()) {
            @Override
            public void damage(double amount, DamageSource source) {
                taken[0] += amount;
            }
        };
        zombie.setLocation(spot);
        server.registerEntity(zombie);
        CowMock cow = new CowMock(server, UUID.randomUUID()) {
            @Override
            public void damage(double amount, DamageSource source) {
                taken[1] += amount;
            }
        };
        cow.setLocation(spot.clone().add(1, 0, 0));
        server.registerEntity(cow);
        ZombieMock corner = new ZombieMock(server, UUID.randomUUID()) {
            @Override
            public void damage(double amount, DamageSource source) {
                taken[2] += amount;
            }
        };
        corner.setLocation(spot.clone().add(2, 0, 2));
        server.registerEntity(corner);
        ArrowLightningListener listener = new ArrowLightningListener(
                plugin, effects, plugin.context().get(WeaponCopies.class), 2, 6, () -> roll);
        Arrow arrow = world.spawn(spot, Arrow.class);
        arrow.setShooter(player);
        listener.onShoot(new EntityShootBowEvent(
                player, player.getInventory().getItemInMainHand(), null, arrow, EquipmentSlot.HAND, 1f, false));
        ProjectileHitEvent hit = new ProjectileHitEvent(arrow, onCow ? cow : zombie);
        listener.onLand(hit);
        listener.onLand(hit); // one roll per arrow
        server.getScheduler().performOneTick();
        return taken;
    }

    @Test
    void lightningStrikesHostileMobsWhereTheArrowLands() {
        double[] lost = land(14.9, false);
        assertEquals(6.0, lost[0], 1e-9);
        assertEquals(0.0, lost[1], 1e-9);
        assertEquals(0.0, lost[2], 1e-9, "the radius is a sphere");
    }

    @Test
    void lightningHitsThePassiveMobTheArrowHit() {
        double[] lost = land(14.9, true);
        assertEquals(6.0, lost[0], 1e-9);
        assertEquals(6.0, lost[1], 1e-9);
    }

    @Test
    void noLightningWhenTheRollMisses() {
        assertEquals(0.0, land(15.0, false)[0], 1e-9);
    }

    @Test
    void recipesUnlockAtTheirArcheryLevels() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertLevel(book, "siege_crossbow", 19);
        assertLevel(book, "storm_bow", 20);
    }

    private static void assertLevel(RecipeBook book, String id, int level) {
        CraftingRecipe recipe = book.find(id).orElseThrow();
        assertEquals("archery", recipe.job().id(), id);
        assertEquals(level, recipe.level(), id);
        assertEquals(id, recipe.result());
    }
}
