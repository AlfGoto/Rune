package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Tempered Blade, Blaze Sword and Shadow Dagger (docs/jobs/combat-archery.md, "Combat weapons"). */
class RareCombatWeaponsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ActiveEffects effects;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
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

    private Player holding(String weapon) {
        Player player = server.addPlayer();
        player.getInventory().setItemInMainHand(items.create(items.get(weapon), 1));
        effects.refresh(player);
        return player;
    }

    /** Hits a zombie as {@code player} and returns the final damage. */
    private double hit(Player player, Zombie zombie, double damage) {
        var event = new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, damage);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    @Test
    void theThreeWeaponsAreRareWithTheDocumentedStats() {
        for (String id : new String[] {"tempered_blade", "blaze_sword", "shadow_dagger"}) {
            assertEquals(Rarity.RARE, items.get(id).rarity(), id);
        }
        assertEquals(ToolKind.SWORD, stats("tempered_blade").kind());
        assertEquals(7.0, stats("tempered_blade").damage());
        assertEquals(1.6, stats("tempered_blade").attackSpeed());
        assertEquals(ToolKind.SWORD, stats("blaze_sword").kind());
        assertEquals(7.0, stats("blaze_sword").damage());
        assertEquals(ToolKind.DAGGER, stats("shadow_dagger").kind());
        assertEquals(3.15, stats("shadow_dagger").damage(), 1e-9);
        assertEquals(3.2, stats("shadow_dagger").attackSpeed());
    }

    @Test
    void temperedBladeGivesFifteenPercentAttackSpeed() {
        Player player = holding("tempered_blade");
        assertEquals(15.0, Stacking.total(AttackSpeed.EFFECT, effects.tool(player)), 1e-9);
    }

    @Test
    void blazeSwordSetsTheTargetOnFireForFourSeconds() {
        Player player = holding("blaze_sword");
        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        zombie.setFireTicks(0);
        hit(player, zombie, 7);
        assertEquals(80, zombie.getFireTicks());
    }

    @Test
    void otherWeaponsDoNotBurn() {
        Player player = holding("tempered_blade");
        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        zombie.setFireTicks(0);
        hit(player, zombie, 7);
        assertTrue(zombie.getFireTicks() <= 0);
    }

    @Test
    void shadowDaggerDoublesTheDamageFromBehindOnly() {
        Player player = holding("shadow_dagger");
        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        Location l = player.getLocation();
        // Both face south (yaw 0): the player is behind the mob.
        l.setYaw(0);
        player.teleport(l);
        zombie.teleport(l);
        assertEquals(6.0, hit(player, zombie, 3.0), 1e-9);
        // The mob turns to face the player: no bonus.
        Location turned = zombie.getLocation();
        turned.setYaw(180);
        zombie.teleport(turned);
        assertEquals(3.0, hit(player, zombie, 3.0), 1e-9);
    }

    @Test
    void behindMeansLookingTheSameWayWithinTheAngle() {
        assertTrue(WeaponDamage.isBehind(new Vector(0, 0, 1), new Vector(0, 0, 1), 60));
        assertTrue(WeaponDamage.isBehind(new Vector(0, -0.5, 1), new Vector(0.5, 0, 1), 60));
        assertFalse(WeaponDamage.isBehind(new Vector(0, 0, 1), new Vector(1, 0, 0), 60));
        assertFalse(WeaponDamage.isBehind(new Vector(0, 0, 1), new Vector(0, 0, -1), 60));
        assertFalse(WeaponDamage.isBehind(new Vector(0, 1, 0), new Vector(0, 0, 1), 60));
    }

    @Test
    void recipesUnlockAtTheirCombatLevels() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertLevel(book, "tempered_blade", 11);
        assertLevel(book, "blaze_sword", 12);
        assertLevel(book, "shadow_dagger", 13);
    }

    private static void assertLevel(RecipeBook book, String id, int level) {
        var recipe = book.find(id).orElseThrow();
        assertEquals("combat", recipe.job().id(), id);
        assertEquals(level, recipe.level(), id);
        assertEquals(id, recipe.result());
    }
}
