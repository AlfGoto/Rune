package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.durability.Unbreaking;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.generator.BlockPopulator;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;

/** Obsidian Blade and Phantom Dagger (docs/jobs/combat-archery.md, "Combat weapons"). */
class EpicCombatWeaponsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ActiveEffects effects;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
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
        effects = plugin.context().get(ActiveEffects.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ToolStats stats(String id) {
        return items.toolStats(items.get(id)).orElseThrow();
    }

    private PlayerMock holding(String weapon) {
        player.getInventory().setItemInMainHand(items.create(items.get(weapon), 1));
        effects.refresh(player);
        return player;
    }

    private Zombie zombie(PlayerMock player) {
        return (Zombie) player.getWorld().spawnEntity(player.getLocation().add(2, 0, 0), EntityType.ZOMBIE);
    }

    private void kill(PlayerMock player, DamageCause cause) {
        ZombieMock mob = (ZombieMock) zombie(player);
        mob.setLastDamageCause(new EntityDamageByEntityEvent(player, mob, cause, 100));
        mob.setKiller(player);
        server.getPluginManager().callEvent(new EntityDeathEvent(
                mob, DamageSource.builder(DamageType.PLAYER_ATTACK).build(), new ArrayList<>()));
    }

    private boolean invisible(PlayerMock player) {
        return player.hasPotionEffect(PotionEffectType.INVISIBILITY);
    }

    private boolean targetCancelled(Zombie mob, PlayerMock player) {
        var event = new EntityTargetEvent(mob, player, EntityTargetEvent.TargetReason.CLOSEST_PLAYER);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    @Test
    void bothAreEpicWithTheDocumentedStats() {
        assertEquals(Rarity.EPIC, items.get("obsidian_blade").rarity());
        assertEquals(Rarity.EPIC, items.get("phantom_dagger").rarity());
        assertEquals(ToolKind.SWORD, stats("obsidian_blade").kind());
        assertEquals(8.0, stats("obsidian_blade").damage());
        assertEquals(ToolKind.DAGGER, stats("phantom_dagger").kind());
        assertEquals(3.6, stats("phantom_dagger").damage(), 1e-9);
        assertEquals(3.2, stats("phantom_dagger").attackSpeed());
    }

    @Test
    void obsidianBladeHasUnbreakingAndIsSlower() {
        PlayerMock player = holding("obsidian_blade");
        assertEquals(95.0, Stacking.total(Unbreaking.ID, effects.tool(player)), 1e-9);
        assertEquals(1.28, WeaponStats.of(stats("obsidian_blade"), effects.tool(player)).attackSpeed(), 1e-9);
    }

    @Test
    void phantomDaggerKillGivesThreeSecondsOfInvisibility() {
        PlayerMock player = holding("phantom_dagger");
        kill(player, DamageCause.ENTITY_ATTACK);
        assertEquals(60, player.getPotionEffect(PotionEffectType.INVISIBILITY).getDuration());
    }

    @Test
    void mobsLoseTrackUntilItEnds() {
        PlayerMock player = holding("phantom_dagger");
        Zombie hunter = zombie(player);
        hunter.setTarget(player);
        kill(player, DamageCause.ENTITY_ATTACK);
        assertNull(hunter.getTarget());
        assertTrue(targetCancelled(hunter, player));
        server.getScheduler().performTicks(61);
        assertFalse(targetCancelled(hunter, player));
    }

    @Test
    void mobsFartherThanTheRadiusKeepTheirTarget() {
        PlayerMock player = holding("phantom_dagger");
        // 42 blocks away on the diagonal: inside the 64 block box, outside the 32 block radius.
        Zombie far = (Zombie) player.getWorld()
                .spawnEntity(player.getLocation().add(30, 0, 30), EntityType.ZOMBIE);
        far.setTarget(player);
        kill(player, DamageCause.ENTITY_ATTACK);
        assertEquals(player, far.getTarget());
    }

    @Test
    void otherWeaponsAndOtherDamageGiveNothing() {
        holding("shadow_dagger");
        kill(player, DamageCause.ENTITY_ATTACK);
        assertFalse(invisible(player));

        holding("phantom_dagger");
        kill(player, DamageCause.THORNS);
        assertFalse(invisible(player));
    }

    @Test
    void recipesUnlockAtTheirCombatLevels() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertEquals(18, book.find("obsidian_blade").orElseThrow().level());
        assertEquals(20, book.find("phantom_dagger").orElseThrow().level());
        assertEquals("combat", book.find("phantom_dagger").orElseThrow().job().id());
    }
}
