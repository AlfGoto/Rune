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
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Tempered Blade, Blaze Sword and Shadow Dagger (docs/jobs/combat-archery.md, "Combat weapons"). */
class RareCombatWeaponsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ActiveEffects effects;
    private Player player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        server.addWorld(new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        });
        player = server.addPlayer();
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
    void weaponCopyUsesItsOwnBlazeEffectInsteadOfTheHeldItem() {
        Player player = holding("blaze_sword");
        WeaponCopies copies = plugin.context().get(WeaponCopies.class);

        var blazeCopy = copies.copyOf(player.getInventory().getItemInMainHand(), effects.tool(player)).orElseThrow();
        player.getInventory().setItemInMainHand(new ItemStack(Material.STICK));
        effects.refresh(player);
        Zombie first = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        first.setFireTicks(0);
        copies.during(blazeCopy, () -> hit(player, first, 7)); // a copy hit (MockBukkit fires no event)
        assertEquals(80, first.getFireTicks(), "the copy keeps the Blaze Sword effect while the player holds a stick");

        player.getInventory().setItemInMainHand(items.create(items.get("tempered_blade"), 1));
        effects.refresh(player);
        var plainCopy = copies.copyOf(player.getInventory().getItemInMainHand(), effects.tool(player)).orElseThrow();
        player.getInventory().setItemInMainHand(items.create(items.get("blaze_sword"), 1));
        effects.refresh(player);
        Zombie second = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        second.setFireTicks(0);
        copies.during(plainCopy, () -> hit(player, second, 7));
        assertTrue(second.getFireTicks() <= 0, "holding the Blaze Sword does not give its effect to another copy");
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
