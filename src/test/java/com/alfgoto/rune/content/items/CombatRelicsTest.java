package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.Withering;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.List;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Combat Relics: Wither Blade, Warden's Fang, their Traits and where they are found. */
class CombatRelicsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        server.addSimpleWorld("combat_relics");
        items = plugin.context().get(ItemRegistry.class);
        server.getScheduler().performOneTick();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Zombie zombieHitBy(String itemId) {
        player.getInventory().setItemInMainHand(items.create(items.get(itemId), 1));
        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        server.getPluginManager().callEvent(
                new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, 4.0));
        return zombie;
    }

    @Test
    void bothAreLegendaryNotCraftableAndTheRightKind() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertEquals(Rarity.LEGENDARY, items.get("wither_blade").rarity());
        assertEquals(Rarity.LEGENDARY, items.get("wardens_fang").rarity());
        assertEquals(ToolKind.SWORD, items.get("wither_blade").toolSpec().orElseThrow().kind());
        assertEquals(ToolKind.DAGGER, items.get("wardens_fang").toolSpec().orElseThrow().kind());
        assertTrue(book.find("wither_blade").isEmpty());
        assertTrue(book.find("wardens_fang").isEmpty());
    }

    @Test
    void witherBladeWithersLikeTheWitherRuneAndNotWithTheVanillaEffect() {
        Zombie zombie = zombieHitBy("wither_blade");
        assertEquals(null, zombie.getPotionEffect(PotionEffectType.WITHER));
        double percent = Stacking.total(
                Withering.WITHER, plugin.context().get(ActiveEffects.class).tool(player));
        assertEquals(50.0, percent, 1.0E-9);
        double before = zombie.getHealth();
        server.getScheduler().performTicks(20);
        assertTrue(zombie.getHealth() < before);
    }

    @Test
    void wardensFangDealsFivePercentOfMaxHealthMore() {
        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        player.getInventory().setItemInMainHand(items.create(items.get("wardens_fang"), 1));
        EntityDamageByEntityEvent event =
                new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, 4.0);
        server.getPluginManager().callEvent(event);
        double max = zombie.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
        assertEquals(4.0 + max * 0.05, event.getDamage(), 1.0E-6);
    }

    @Test
    void wardensFangFollowsTheAttackBarOfTheSwing() {
        PlayerMock tired = new PlayerMock(server, "tired") {
            @Override
            public float getAttackCooldown() {
                return 0.5f;
            }
        };
        server.addPlayer(tired);
        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        tired.getInventory().setItemInMainHand(items.create(items.get("wardens_fang"), 1));
        server.getPluginManager().callEvent(new PrePlayerAttackEntityEvent(tired, zombie, true));
        EntityDamageByEntityEvent event =
                new EntityDamageByEntityEvent(tired, zombie, DamageCause.ENTITY_ATTACK, 4.0);
        server.getPluginManager().callEvent(event);
        double max = zombie.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
        assertEquals(4.0 + max * 0.025, event.getDamage(), 1.0E-6);
    }

    /** The damage of a hit by a copy of {@code weapon} while the player holds nothing. */
    private double copyHit(String weapon) {
        WeaponCopies copies = plugin.context().get(WeaponCopies.class);
        var stack = items.create(items.get(weapon), 1);
        player.getInventory().setItemInMainHand(stack);
        var copy = copies.copyOf(player, stack).orElseThrow();
        player.getInventory().setItemInMainHand(null);
        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        EntityDamageByEntityEvent event =
                new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, 4.0);
        copies.during(copy, () -> server.getPluginManager().callEvent(event));
        return event.getDamage();
    }

    @Test
    void aWeaponCopyCarriesSmiteAndWardensFangWithAnotherItemInHand() {
        assertEquals(4.0 * 1.2, copyHit("bone_sword"), 1.0E-6); // built-in Smite +20%, a zombie is undead
        assertEquals(4.0 + 20 * 0.05, copyHit("wardens_fang"), 1.0E-6);
        assertEquals(4.0, copyHit("test_sword"), 1.0E-6);
    }

    @Test
    void oblivionKeepsBothTraitsAndIsCraftedFromBothRelics() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertEquals(Rarity.LEGENDARY, items.get("oblivion").rarity());
        assertEquals(ToolKind.SWORD, items.get("oblivion").toolSpec().orElseThrow().kind());
        var recipe = book.find("oblivion").orElseThrow();
        assertEquals("combat", recipe.job().id());
        assertEquals("wither_blade", recipe.ingredients().get('W').itemId());
        assertEquals("wardens_fang", recipe.ingredients().get('F').itemId());
        assertTrue(server.getRecipe(book.key("oblivion")) != null);

        Zombie zombie = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        player.getInventory().setItemInMainHand(items.create(items.get("oblivion"), 1));
        EntityDamageByEntityEvent event =
                new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, 4.0);
        server.getPluginManager().callEvent(event);
        var tool = plugin.context().get(ActiveEffects.class).tool(player);
        assertEquals(50.0, com.alfgoto.rune.gameplay.effects.Stacking.total(Withering.WITHER, tool), 1.0E-9);
        double max = zombie.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
        assertEquals(4.0 + max * 0.05, event.getDamage(), 1.0E-6);
    }

    @Test
    void aPlainWeaponHasNeitherTrait() {
        Zombie zombie = zombieHitBy("test_sword");
        assertEquals(null, zombie.getPotionEffect(PotionEffectType.WITHER));
    }

    @Test
    void foundInTheRightChestsAndLegendaryCombatQuests() {
        var entries = RuneConfig.defaults().structureLoot().entries();
        assertLoot(entries, "minecraft:chests/nether_bridge", "wither_blade", 0.01);
        assertLoot(entries, "rune:quests/combat", "wither_blade", 0.02);
        assertLoot(entries, "minecraft:chests/ancient_city", "wardens_fang", 0.01);
        assertLoot(entries, "rune:quests/combat", "wardens_fang", 0.02);
    }

    private static void assertLoot(
            List<com.alfgoto.rune.foundations.config.StructureLootConfig.Entry> entries,
            String table,
            String item,
            double chance) {
        var entry = entries.stream()
                .filter(e -> e.table().equals(table) && e.id().equals(item))
                .findFirst()
                .orElseThrow();
        assertEquals(chance, entry.chance(), 1.0E-9);
        assertEquals("combat", entry.job());
        assertEquals(25, entry.minLevel());
    }
}
