package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.durability.Unbreaking;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.generator.BlockPopulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Kingsblade (docs/jobs/combat-archery.md, "Combat weapons"). */
class LegendaryCombatWeaponsTest {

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

    private void hold(String weapon) {
        player.getInventory().setItemInMainHand(items.create(items.get(weapon), 1));
        effects.refresh(player);
    }

    /** A zombie at {@code healthPercent} % of its max health. */
    private Zombie zombie(double healthPercent) {
        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation().add(2, 0, 0), EntityType.ZOMBIE);
        zombie.setHealth(zombie.getAttribute(Attribute.MAX_HEALTH).getValue() * healthPercent / 100.0);
        return zombie;
    }

    private double hit(Zombie mob, DamageCause cause) {
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(player, mob, cause, 8.0);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    @Test
    void isALegendarySwordWithTheDocumentedStats() {
        assertEquals(Rarity.LEGENDARY, items.get("kingsblade").rarity());
        assertEquals(ToolKind.SWORD, stats("kingsblade").kind());
        assertEquals(8.0, stats("kingsblade").damage());
        hold("kingsblade");
        assertEquals(95.0, Stacking.total(Unbreaking.ID, effects.tool(player)), 1e-9);
        // +15% and none of the Obsidian Blade's slowness.
        assertEquals(1.84, WeaponStats.of(stats("kingsblade"), effects.tool(player)).attackSpeed(), 1e-9);
    }

    @Test
    void hitsOneAndAHalfTimesAsHardUnderThirtyPercentHealth() {
        hold("kingsblade");
        assertEquals(12.0, hit(zombie(25), DamageCause.ENTITY_ATTACK), 1e-9);
        assertEquals(8.0, hit(zombie(30), DamageCause.ENTITY_ATTACK), 1e-9);
        assertEquals(8.0, hit(zombie(100), DamageCause.ENTITY_ATTACK), 1e-9);
    }

    @Test
    void onlyMeleeHitsOfTheKingsbladeCount() {
        hold("kingsblade");
        assertEquals(8.0, hit(zombie(25), DamageCause.ENTITY_SWEEP_ATTACK), 1e-9);
        hold("obsidian_blade");
        assertEquals(8.0, hit(zombie(25), DamageCause.ENTITY_ATTACK), 1e-9);
    }

    @Test
    void aWeaponCopyKeepsTheTraitWhateverIsInTheHand() {
        hold("kingsblade");
        WeaponCopies copies = plugin.context().get(WeaponCopies.class);
        WeaponCopy copy = copies.copyOf(player, player.getInventory().getItemInMainHand()).orElseThrow();
        hold("obsidian_blade");
        Zombie weak = zombie(25);
        double[] dealt = new double[1];
        copies.during(copy, () -> dealt[0] = hit(weak, DamageCause.ENTITY_ATTACK));
        assertEquals(12.0, dealt[0], 1e-9);
    }

    @Test
    void isAnUpgradeOfTheObsidianBladeBehindABlueprint() {
        var recipe = plugin.context().get(RecipeBook.class).find("kingsblade").orElseThrow();
        assertTrue(recipe.blueprint());
        assertEquals("combat", recipe.job().id());
        assertEquals("obsidian_blade", recipe.ingredients().get('W').itemId());
        assertEquals("legendary_core", recipe.ingredients().get('L').itemId());
    }

    @Test
    void theBlueprintIsOnlyInOminousVaults() {
        var entries = RuneConfig.defaults().structureLoot().entries().stream()
                .filter(e -> e.id().equals("kingsblade"))
                .toList();
        assertEquals(1, entries.size());
        var entry = entries.get(0);
        assertTrue(entry.blueprint());
        assertEquals("minecraft:chests/trial_chambers/reward_ominous", entry.table());
        assertEquals(0.015, entry.chance(), 1e-9);
        assertEquals("combat", entry.job());
        assertEquals(20, entry.minLevel());
    }
}
