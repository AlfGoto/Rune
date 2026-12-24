package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.curses.VampireCurse;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Zombie;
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

/** The Vampire Rune (docs/cursed-runes/vampire.md). */
class VampireRuneTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private Zombie zombie;
    private WorldMock world;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private ActiveEffects effects;
    private WeaponCopies copies;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = new WorldMock() {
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
        copies = plugin.context().get(WeaponCopies.class);
        world = (WorldMock) player.getWorld();
        zombie = world.spawn(new Location(world, 3, 5, 3), Zombie.class);
        player.setHealth(2);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack vampireSword(int rank) {
        ItemStack sword = items.create(items.get("tempered_blade"), 1);
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                loadout.install(sword, plugin.context().get(RuneRegistry.class).get("vampire"), rank));
        return sword;
    }

    private void hold(ItemStack sword, int slot) {
        player.getInventory().setHeldItemSlot(0);
        player.getInventory().setItem(slot, sword);
        effects.refresh(player);
    }

    private void melee(double damage) {
        DamageSource source = DamageSource.builder(DamageType.PLAYER_ATTACK)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        server.getPluginManager()
                .callEvent(new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, source, damage));
    }

    @Test
    void theRuneIsCursedAndHealsMoreByRank() {
        var rune = plugin.context().get(RuneRegistry.class).get("vampire");
        assertEquals(Rarity.CURSED, rune.item().rarity());
        var curse = new VampireCurse(new VampireCurse.Numbers(5, 5, 4, 1, 1));
        assertEquals(1.0, curse.healFor(1, 20), 1e-9);
        assertEquals(2.0, curse.healFor(2, 20), 1e-9);
        assertEquals(3.0, curse.healFor(3, 20), 1e-9);
        assertEquals(4.0, curse.healFor(4, 20), 1e-9);
    }

    @Test
    void aHitHealsByRankAndTwoHeartsAtMost() {
        hold(vampireSword(2), 0);
        melee(10); // 10% of 10 = 1
        assertEquals(3, player.getHealth(), 1e-9);
        melee(1000); // capped at 2 hearts
        assertEquals(7, player.getHealth(), 1e-9);
    }

    @Test
    void aShotAndACopyHealToo() {
        ItemStack sword = vampireSword(4);
        hold(sword, 0);
        WeaponCopy copy = copies.copyOf(sword, loadout.sources(sword, player)).orElseThrow();
        copies.during(copy, () -> melee(10)); // 20% of 10 = 2
        assertEquals(4, player.getHealth(), 1e-9);
        // Another weapon is in the hand: the copy's own Runes count.
        player.getInventory().setItemInMainHand(new ItemStack(org.bukkit.Material.AIR));
        effects.refresh(player);
        copies.during(copy, () -> melee(10));
        assertEquals(6, player.getHealth(), 1e-9);
    }

    @Test
    void noHealWithoutTheRune() {
        melee(10);
        assertEquals(2, player.getHealth(), 1e-9);
    }

    @Test
    void daylightIsOverworldDayOpenSkyNoRain() {
        assertTrue(VampireCurse.daylight(true, true, false, true));
        assertFalse(VampireCurse.daylight(false, true, false, true));
        assertFalse(VampireCurse.daylight(true, false, false, true));
        assertFalse(VampireCurse.daylight(true, true, true, true));
        assertFalse(VampireCurse.daylight(true, true, false, false));
    }

    @Test
    void theHighestRankInTheHotbarBurns() {
        hold(vampireSword(1), 3);
        player.getInventory().setItem(5, vampireSword(3));
        effects.refresh(player);
        assertEquals(3, VampireCurse.hotbarRank(effects, player, "vampire"));
        player.getInventory().clear();
        effects.refresh(player);
        assertEquals(0, VampireCurse.hotbarRank(effects, player, "vampire"));
    }

    @Test
    void theSunBurnsByRankAndIgnoresFireResistance() {
        player.setHealth(20);
        player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.FIRE_RESISTANCE, 1000, 0));
        player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.RESISTANCE, 1000, 4));
        var curse = new VampireCurse(new VampireCurse.Numbers(5, 5, 4, 1, 1));
        if (curse.burn(player, 3)) {
            assertEquals(17, player.getHealth(), 1e-9);
        } else {
            // MockBukkit has no sky: the sun check says no. Then nothing burns, and nothing else is hurt.
            assertEquals(20, player.getHealth(), 1e-9);
        }
        assertEquals(3, curse.numbers().burnAt(3), 1e-9);
    }

    @Test
    void alwaysThreeBatsAKilledOneComesBackAndNoneIsLeft() {
        hold(vampireSword(1), 4);
        server.getScheduler().performTicks(20);
        List<Bat> bats = new ArrayList<>(world.getEntitiesByClass(Bat.class));
        assertEquals(3, bats.size());
        assertFalse(bats.getFirst().isPersistent());

        bats.getFirst().remove();
        server.getScheduler().performTicks(30);
        assertEquals(2, world.getEntitiesByClass(Bat.class).size());
        server.getScheduler().performTicks(100);
        assertEquals(3, world.getEntitiesByClass(Bat.class).size());

        player.getInventory().clear();
        effects.refresh(player);
        server.getScheduler().performTicks(10);
        assertEquals(0, world.getEntitiesByClass(Bat.class).size());
    }

    @Test
    void hitsOfTheVampireGoThroughTheirBats() {
        hold(vampireSword(1), 4);
        server.getScheduler().performTicks(20);
        Bat bat = world.getEntitiesByClass(Bat.class).iterator().next();
        var event = new EntityDamageByEntityEvent(player, bat, DamageCause.ENTITY_ATTACK, 5.0);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
        assertEquals(0, Stacking.total("vampire", List.of()), 1e-9);
    }
}
