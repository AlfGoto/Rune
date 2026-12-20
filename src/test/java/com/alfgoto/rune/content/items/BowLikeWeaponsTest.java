package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Bow and crossbow Rune weapons (docs/jobs/combat-archery.md, "Weapon families" and "Base stats"). */
class BowLikeWeaponsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ShotWeapon shots;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        shots = plugin.context().get(ShotWeapon.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ToolStats stats(RuneItem item) {
        return items.toolStats(item).orElseThrow();
    }

    private RuneItem bow(Rarity rarity) {
        return RuneItem.tool("tmp_bow_" + rarity.name().toLowerCase(), rarity, ToolKind.BOW, "test_bow", com.alfgoto.rune.gameplay.items.ToolSpec.DEFAULT);
    }

    private RuneItem crossbow(Rarity rarity) {
        return RuneItem.tool(
                "tmp_crossbow_" + rarity.name().toLowerCase(), rarity, ToolKind.CROSSBOW, "test_crossbow", com.alfgoto.rune.gameplay.items.ToolSpec.DEFAULT);
    }

    @Test
    void arrowDamageOfAFullDrawFollowsTheRarity() {
        double[] expected = {6, 7, 8, 9, 10};
        for (Rarity rarity : Rarity.values()) {
            assertEquals(expected[rarity.ordinal()], stats(bow(rarity)).damage(), rarity.name());
        }
        assertEquals(1.0, stats(items.get("test_bow")).attackSpeed());
    }

    @Test
    void crossbowBoltsDealTenElevenTwelveAndReloadAtPointEight() {
        assertEquals(10.0, stats(crossbow(Rarity.UNCOMMON)).damage());
        assertEquals(11.0, stats(crossbow(Rarity.RARE)).damage());
        assertEquals(12.0, stats(crossbow(Rarity.EPIC)).damage());
        ToolStats test = stats(items.get("test_crossbow"));
        assertEquals(ToolKind.CROSSBOW, test.kind());
        assertEquals(10.0, test.damage());
        assertEquals(0.8, test.attackSpeed());
    }

    @Test
    void theStacksAreVanillaBowsWithOnlyTheDurabilityChanged() {
        ItemStack bowStack = items.create(items.get("test_bow"), 1);
        assertEquals(Material.BOW, bowStack.getType());
        assertEquals(131, bowStack.getData(DataComponentTypes.MAX_DAMAGE));
        assertFalse(bowStack.hasData(DataComponentTypes.ATTRIBUTE_MODIFIERS));
        assertEquals(Material.CROSSBOW, items.create(items.get("test_crossbow"), 1).getType());
    }

    /** A skeleton as the shooter: MockBukkit players cannot join in this plugin's test setup. */
    private Skeleton shooter() {
        World world = server.addSimpleWorld("bow_like");
        return world.spawn(new Location(world, 0, 64, 0), Skeleton.class);
    }

    private Arrow shoot(Skeleton player, ItemStack weapon, float force) {
        Arrow arrow = player.getWorld().spawn(player.getLocation(), Arrow.class);
        server.getPluginManager()
                .callEvent(new EntityShootBowEvent(player, weapon, null, arrow, EquipmentSlot.HAND, force, false));
        return arrow;
    }

    private double hit(Arrow arrow, Skeleton shooter, double vanillaDamage) {
        Zombie zombie = shooter.getWorld().spawn(shooter.getLocation(), Zombie.class);
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(
                arrow, zombie, EntityDamageEvent.DamageCause.PROJECTILE, org.bukkit.damage.DamageSource.builder(
                                org.bukkit.damage.DamageType.ARROW).build(), vanillaDamage);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    @Test
    void aFullDrawFromARuneBowHitsForTheCommonDamageWhateverVanillaRolled() {
        Skeleton player = shooter();
        Arrow arrow = shoot(player, items.create(items.get("test_bow"), 1), 1.0f);
        assertEquals(6.0, hit(arrow, player, 9.0));
    }

    @Test
    void aHalfDrawHitsForHalfTheDamageAndACrossbowBoltForItsOwn() {
        Skeleton player = shooter();
        assertEquals(3.0, hit(shoot(player, items.create(items.get("test_bow"), 1), 0.5f), player, 9.0));
        assertEquals(10.0, hit(shoot(player, items.create(items.get("test_crossbow"), 1), 1.0f), player, 9.0));
    }

    @Test
    void aShotArrowKnowsItsWeapon() {
        Skeleton player = shooter();
        ItemStack weapon = items.create(items.get("test_bow"), 1);
        Arrow arrow = shoot(player, weapon, 1.0f);
        ItemStack remembered = shots.weaponOf(arrow).orElseThrow();
        assertEquals("test_bow", items.of(remembered).orElseThrow().id());
        assertEquals(6.0, shots.damageOf(arrow).orElseThrow());
    }

    @Test
    void aVanillaBowIsLeftAlone() {
        Skeleton player = shooter();
        Arrow arrow = shoot(player, new ItemStack(Material.BOW), 1.0f);
        assertTrue(shots.weaponOf(arrow).isEmpty());
        assertTrue(shots.damageOf(arrow).isEmpty());
        assertEquals(9.0, hit(arrow, player, 9.0));
    }

    @Test
    void aBowLikeFitInstallsOnBothAndNotOnASword() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        Rune rune = runes.register(new Rune(
                new RuneItem("test_bow_like_rune", Rarity.COMMON, Material.PAPER, "test_rune"),
                Effect.named("test_bow_like_rune").with(5, 5, 4),
                Set.of(Fit.BOW_LIKE)));
        for (String id : new String[] {"test_bow", "test_crossbow"}) {
            ItemStack tool = items.create(items.get(id), 1);
            assertTrue(loadout.fits(tool, rune), id);
            assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(tool, rune, 1), id);
        }
        assertFalse(loadout.fits(items.create(items.get("test_sword"), 1), rune));
    }
}
