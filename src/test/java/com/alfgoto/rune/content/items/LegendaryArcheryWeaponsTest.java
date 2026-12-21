package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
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
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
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
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Skypiercer and Starfall Wand (docs/jobs/combat-archery.md, "Archery weapons"). */
class LegendaryArcheryWeaponsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ActiveEffects effects;
    private Player player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // Same setup as EpicArcheryWeaponsTest: the player joins before the plugin loads, in a world with populators.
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
        assertEquals(Rarity.LEGENDARY, items.get("skypiercer").rarity());
        assertEquals(Rarity.LEGENDARY, items.get("starfall_wand").rarity());
        assertEquals(ToolKind.BOW, stats("skypiercer").kind());
        assertEquals(ToolKind.WAND, stats("starfall_wand").kind());
        assertEquals(8.0, stats("starfall_wand").damage(), 1e-9);
        assertEquals(2.0, stats("starfall_wand").attackSpeed(), 1e-9);
    }

    @Test
    void skypiercerKeepsTheBonusesOfItsLineWithoutTheSlowness() {
        var sources = effects.tool(holding("skypiercer"));
        WeaponStats total = WeaponStats.of(stats("skypiercer"), sources);
        assertEquals(12.5, total.damage(), 1e-9);
        assertEquals(1.15, total.attackSpeed(), 1e-9);
        assertEquals(50.0, Stacking.total(ArrowSpeedListener.EFFECT, sources), 1e-9);
        assertEquals(15.0, Stacking.total(ArrowLightningListener.EFFECT, sources), 1e-9);
        assertEquals(1.0, Infinity.chance(sources), 1e-9);
    }

    @Test
    void starfallWandLaserReaches200Blocks() {
        assertEquals(200.0, Stacking.total(WandsModule.RANGE_EFFECT, effects.tool(holding("starfall_wand"))), 1e-9);
    }

    @Test
    void skypiercerArrowsNeverFallUntilTheyLand() {
        Arrow arrow = shoot(holding("skypiercer"));
        assertFalse(arrow.hasGravity());
        server.getPluginManager().callEvent(new ProjectileHitEvent(arrow, player.getLocation().getBlock()));
        assertTrue(arrow.hasGravity());
    }

    @Test
    void otherBowsShootArrowsThatFall() {
        assertTrue(shoot(holding("storm_bow")).hasGravity());
    }

    @Test
    void anArrowStillFlyingIsRemovedAfterTheFlightTime() {
        Arrow arrow = shoot(holding("skypiercer"));
        server.getScheduler().performTicks(199);
        assertTrue(arrow.isValid());
        server.getScheduler().performTicks(5);
        assertFalse(arrow.isValid());
    }

    @Test
    void aTurretArrowFromASkypiercerNeverFalls() {
        Player player = holding("skypiercer");
        WeaponCopies copies = plugin.context().get(WeaponCopies.class);
        WeaponCopy copy = copies.copyOf(player, player.getInventory().getItemInMainHand()).orElseThrow();
        Zombie zombie = player.getWorld().spawn(player.getLocation().add(5, 0, 0), Zombie.class);
        Arrow arrow = copies.shoot(
                copy, player, player.getLocation(), zombie, plugin.context().get(ShotWeapon.class), 3);
        assertFalse(arrow.hasGravity());
    }

    @Test
    void recipesAreUnlockedByTheirBlueprint() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        for (String id : List.of("skypiercer", "starfall_wand")) {
            CraftingRecipe recipe = book.find(id).orElseThrow();
            assertEquals("archery", recipe.job().id(), id);
            assertTrue(recipe.blueprint(), id);
            assertTrue(plugin.context().get(Blueprints.class).find(id).isPresent(), id);
        }
    }
}
