package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.Burning;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Fire Aspect and the Blaze Sword (docs/jobs/combat-archery.md, "Decisions": Fire Aspect). */
class FireAspectTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private ActiveEffects effects;
    private Burning burning;
    private PlayerMock player;
    private final List<JobActionEvent> kills = new ArrayList<>();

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
        loadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(ActiveEffects.class);
        burning = plugin.context().get(Burning.class);
        server.getPluginManager().registerEvents(new Recorder(), MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private final class Recorder implements Listener {
        @EventHandler
        public void onAction(JobActionEvent event) {
            if (event.mob() != null) {
                kills.add(event);
            }
        }
    }

    private Rune fireAspect() {
        return plugin.context().get(RuneRegistry.class).get("fire_aspect");
    }

    /** Puts the weapon {@code id} in the hand, with Fire Aspect at {@code rank} (0 = no Rune). */
    private ItemStack hold(String id, int rank) {
        ItemStack stack = items.create(items.get(id), 1);
        if (rank > 0) {
            assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(stack, fireAspect(), rank));
        }
        player.getInventory().setItemInMainHand(stack);
        effects.refresh(player);
        return stack;
    }

    private void holdStick() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.STICK));
        effects.refresh(player);
    }

    /**
     * MockBukkit has no last damage and no damage from a source without an entity: this mob takes the fire like the
     * server does (a {@code FIRE_TICK} event, then the health).
     */
    private static final class Target extends ZombieMock {
        private double lastDamage;

        private Target(ServerMock server) {
            super(server, UUID.randomUUID());
        }

        @Override
        public void damage(double amount, DamageSource source) {
            var event = new EntityDamageEvent(this, DamageCause.FIRE_TICK, source, amount);
            Bukkit.getPluginManager().callEvent(event);
            if (!event.isCancelled()) {
                setHealth(Math.max(0, getHealth() - event.getDamage()));
            }
        }

        @Override
        public double getLastDamage() {
            return lastDamage;
        }

        @Override
        public void setLastDamage(double damage) {
            lastDamage = damage;
        }
    }

    private Zombie zombie() {
        Target zombie = new Target(server);
        zombie.setLocation(player.getLocation());
        server.registerEntity(zombie);
        return zombie;
    }

    private void melee(Zombie zombie) {
        server.getPluginManager()
                .callEvent(new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, 5.0));
    }

    private void ticks(int ticks) {
        server.getScheduler().performTicks(ticks);
    }

    private static double lost(Zombie zombie) {
        return 20 - zombie.getHealth();
    }

    private boolean fireTickCancelled(Zombie zombie, DamageCause cause) {
        var event = new EntityDamageEvent(zombie, cause, DamageSource.builder(DamageType.ON_FIRE).build(), 1.0);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    @Test
    void theRuneIsUncommonForBothFamiliesAndScalesWithoutMaxRank() {
        Rune rune = fireAspect();
        assertEquals(Rarity.UNCOMMON, rune.item().rarity());
        assertEquals(1, rune.effect().valueAt(1), 1e-9);
        assertEquals(30, rune.effect().valueAt(30), 1e-9);
        assertEquals(java.util.OptionalInt.empty(), rune.effect().values().maxRank());
    }

    @Test
    void rankNBurnsForNDamageASecondDuringFourSeconds() {
        hold("test_sword", 3);
        Zombie zombie = zombie();
        melee(zombie);
        assertEquals(80, zombie.getFireTicks());
        ticks(20);
        assertEquals(3, lost(zombie), 1e-9);
        ticks(60);
        assertEquals(12, lost(zombie), 1e-9);
        assertFalse(burning.isBurning(zombie));
        ticks(100);
        assertEquals(12, lost(zombie), 1e-9);
    }

    @Test
    void aNewHitRestartsTheTimeAndNeverStacks() {
        hold("test_sword", 2);
        Zombie twice = zombie();
        melee(twice);
        melee(twice);
        ticks(200);
        assertEquals(8, lost(twice), 1e-9);

        Zombie again = zombie();
        melee(again);
        ticks(40);
        melee(again);
        ticks(200);
        assertEquals(12, lost(again), 1e-9, "6 seconds of fire, still 2 a second");
    }

    @Test
    void hittingFastDoesNotStopTheBurn() {
        hold("test_sword", 1);
        Zombie zombie = zombie();
        for (int i = 0; i < 8; i++) {
            melee(zombie);
            ticks(5);
        }
        assertEquals(2, lost(zombie), 1e-9, "2 seconds of hits, 1 a second");
    }

    @Test
    void waterOrRainPutsItOut() {
        hold("test_sword", 3);
        Zombie zombie = zombie();
        melee(zombie);
        zombie.setFireTicks(0);
        ticks(100);
        assertEquals(0, lost(zombie), 1e-9);
        assertFalse(burning.isBurning(zombie));
    }

    @Test
    void onlyThisFireIsChanged() {
        hold("test_sword", 3);
        Zombie burnt = zombie();
        Zombie other = zombie();
        other.setFireTicks(80);
        assertFalse(fireTickCancelled(other, DamageCause.FIRE_TICK), "another fire is left alone");
        melee(burnt);
        assertTrue(fireTickCancelled(burnt, DamageCause.FIRE_TICK), "replaced by the Rune's damage");
        assertFalse(fireTickCancelled(burnt, DamageCause.LAVA));
        assertFalse(fireTickCancelled(burnt, DamageCause.FIRE));
        ticks(100);
        assertFalse(fireTickCancelled(burnt, DamageCause.FIRE_TICK));
    }

    @Test
    void aWeaponWithoutItDoesNotBurn() {
        hold("test_sword", 0);
        Zombie zombie = zombie();
        melee(zombie);
        assertFalse(burning.isBurning(zombie));
    }

    @Test
    void anArrowUsesTheBowThatShotItEvenAfterASwitch() {
        ItemStack bow = hold("test_bow", 2);
        Arrow arrow = (Arrow) player.getWorld().spawnEntity(player.getLocation(), EntityType.ARROW);
        arrow.setShooter(player);
        arrow.setWeapon(bow);
        holdStick();
        Zombie zombie = zombie();
        server.getPluginManager()
                .callEvent(new EntityDamageByEntityEvent(arrow, zombie, DamageCause.PROJECTILE, 5.0));
        ticks(20);
        assertEquals(2, lost(zombie), 1e-9);
    }

    @Test
    void aLaserShotBurns() {
        hold("apprentice_wand", 2);
        Zombie zombie = zombie();
        DamageSource beam = DamageSource.builder(DamageType.ARROW)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        server.getPluginManager()
                .callEvent(new EntityDamageByEntityEvent(player, zombie, DamageCause.PROJECTILE, beam, 4.0));
        ticks(20);
        assertEquals(2, lost(zombie), 1e-9);
    }

    @Test
    void aWeaponCopyUsesItsOwnRune() {
        ItemStack sword = hold("test_sword", 3);
        WeaponCopies copies = plugin.context().get(WeaponCopies.class);
        var copy = copies.copyOf(sword, effects.tool(player)).orElseThrow();
        holdStick();
        Zombie zombie = zombie();
        copies.during(copy, () -> melee(zombie)); // what WeaponCopies.hit does, with the event MockBukkit skips
        ticks(20);
        assertEquals(3, lost(zombie), 1e-9);
    }

    @Test
    void theBlazeSwordAddsToTheRune() {
        hold("blaze_sword", 0);
        Zombie alone = zombie();
        melee(alone);
        ticks(100);
        assertEquals(4, lost(alone), 1e-9);

        hold("blaze_sword", 1);
        Zombie both = zombie();
        melee(both);
        ticks(100);
        assertEquals(8, lost(both), 1e-9);
    }

    @Test
    void aFireKillCountsForTheSwordThatLitItAfterASwitch() {
        ItemStack sword = hold("test_sword", 1);
        Zombie zombie = zombie();
        zombie.setHealth(1);
        melee(zombie);
        holdStick();
        ticks(20);
        assertTrue(zombie.isDead());
        assertEquals(1, kills.size());
        assertEquals("combat", kills.get(0).job().id());
        assertEquals(sword, kills.get(0).tool());
        assertTrue(kills.get(0).xp() > 0);
    }

    @Test
    void aFireKillByThePhantomDaggerCloaks() {
        hold("phantom_dagger", 1);
        Zombie zombie = zombie();
        zombie.setHealth(1);
        melee(zombie);
        holdStick();
        ticks(20);
        assertTrue(player.hasPotionEffect(PotionEffectType.INVISIBILITY));
    }

    @Test
    void aFireKillByABowCountsForArchery() {
        ItemStack bow = hold("test_bow", 1);
        Zombie zombie = zombie();
        zombie.setHealth(1);
        Arrow arrow = (Arrow) player.getWorld().spawnEntity(player.getLocation(), EntityType.ARROW);
        arrow.setShooter(player);
        arrow.setWeapon(bow);
        server.getPluginManager()
                .callEvent(new EntityDamageByEntityEvent(arrow, zombie, DamageCause.PROJECTILE, 5.0));
        hold("test_sword", 0);
        ticks(20);
        assertEquals(1, kills.size());
        assertEquals("archery", kills.get(0).job().id());
    }
}
