package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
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
import org.mockbukkit.mockbukkit.entity.SkeletonMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Veinstrike (docs/jobs/combat-archery/veinstrike.md). */
class VeinstrikeTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private ActiveEffects effects;
    private WeaponCopies copies;
    private PlayerMock player;
    private float attackBar = 1;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addWorld(new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        });
        player = new PlayerMock(server, "hitter") {
            @Override
            public float getAttackCooldown() {
                return attackBar;
            }
        };
        server.addPlayer(player);
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(ActiveEffects.class);
        copies = plugin.context().get(WeaponCopies.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** A zombie that takes a hit like on a server: the damage event, then the health (MockBukkit fires no event). */
    private final class Target extends ZombieMock {
        private double lastDamage;

        @Override
        public double getLastDamage() {
            return lastDamage;
        }

        @Override
        public void setLastDamage(double damage) {
            lastDamage = damage;
        }

        private Target() {
            super(VeinstrikeTest.this.server, UUID.randomUUID());
        }

        @Override
        public void damage(double amount, Entity source) {
            var event = new EntityDamageByEntityEvent(source, this, DamageCause.ENTITY_ATTACK, amount);
            VeinstrikeTest.this.server.getPluginManager().callEvent(event);
            if (!event.isCancelled()) {
                setHealth(Math.max(0, getHealth() - event.getDamage()));
            }
        }

        /** Wither and Fire Aspect. */
        @Override
        public void damage(double amount, DamageSource source) {
            setHealth(Math.max(0, getHealth() - amount));
        }
    }

    private Target zombie(double x) {
        Target zombie = new Target();
        zombie.setLocation(player.getLocation().add(x, 0, 0));
        server.registerEntity(zombie);
        return zombie;
    }

    private static double lost(ZombieMock zombie) {
        return 20 - zombie.getHealth();
    }

    private static long hurt(List<? extends ZombieMock> zombies) {
        return zombies.stream().filter(zombie -> lost(zombie) > 0).count();
    }

    private void ticks(int ticks) {
        server.getScheduler().performTicks(ticks);
    }

    private Rune veinstrike() {
        return plugin.context().get(RuneRegistry.class).get("veinstrike");
    }

    private void holdSword(int rank) {
        ItemStack sword = items.create(items.get("tempered_blade"), 1);
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(sword, veinstrike(), rank));
        player.getInventory().setItemInMainHand(sword);
        effects.refresh(player);
    }

    /** The vanilla hit on {@code target}: the event only, so the first mob's health does not move. */
    private void hitEvent(Entity target, DamageCause cause) {
        server.getPluginManager().callEvent(new EntityDamageByEntityEvent(player, target, cause, 7.0));
    }

    private void swing(Entity target) {
        server.getPluginManager().callEvent(new PrePlayerAttackEntityEvent(player, target, true));
        hitEvent(target, DamageCause.ENTITY_ATTACK);
    }

    /** A copy of a sword with these effects only. */
    private WeaponCopy copy(Stacking.Source... sources) {
        return copies.copyOf(items.create(items.get("test_sword"), 1), List.of(sources)).orElseThrow();
    }

    /** What a Turret or Blade Orbit does: the copy hits {@code target}. */
    private void copyHit(WeaponCopy copy, Entity target) {
        copies.during(copy, () -> hitEvent(target, DamageCause.ENTITY_ATTACK));
    }

    private static Stacking.Source source(String effect, double value) {
        return new Stacking.Source(effect, value);
    }

    @Test
    void theRuneIsLegendaryAndReaches4Then8Then16() {
        Rune rune = veinstrike();
        assertEquals(Rarity.LEGENDARY, rune.item().rarity());
        assertEquals(4, rune.effect().valueAt(1), 1e-9);
        assertEquals(8, rune.effect().valueAt(2), 1e-9);
        assertEquals(16, rune.effect().valueAt(3), 1e-9);
        assertEquals(java.util.OptionalInt.of(3), rune.effect().values().maxRank());
    }

    @Test
    void theVeinSpreadsRingAfterRingAndStopsAtTheMost() {
        var links = VeinstrikeChain.spread(0, 4, n -> List.of(n + 1, Math.max(0, n - 1)));
        assertEquals(List.of(1, 2, 3), links.stream().map(VeinstrikeChain.Link::to).toList());
        assertEquals(List.of(1, 2, 3), links.stream().map(VeinstrikeChain.Link::ring).toList());
        assertEquals(List.of(0, 1, 2), links.stream().map(VeinstrikeChain.Link::from).toList());
    }

    @Test
    void onlyLinkedMobsOfTheSameTypeAreHit() {
        holdSword(2);
        Target first = zombie(1);
        Target next = zombie(3.5);
        Target further = zombie(6);
        Target alone = zombie(10);
        SkeletonMock skeleton = new SkeletonMock(server, UUID.randomUUID());
        skeleton.setLocation(player.getLocation().add(2, 0, 0));
        server.registerEntity(skeleton);

        swing(first);
        ticks(3);
        assertTrue(lost(next) > 0, "the first ring");
        assertEquals(0, lost(further), 1e-9, "the second ring comes later");
        ticks(10);

        assertTrue(lost(further) > 0, "linked through the one before");
        assertEquals(0, lost(alone), 1e-9, "too far from the others");
        assertEquals(skeleton.getMaxHealth(), skeleton.getHealth(), 1e-9);
    }

    @Test
    void eachRankHasItsOwnMost() {
        int[] most = {4, 8, 16};
        for (int rank = 1; rank <= 3; rank++) {
            List<Stacking.Source> sources = List.of(source("veinstrike", most[rank - 1]));
            List<Target> pack = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                pack.add(zombie(100 * rank + i * 0.1));
            }
            copyHit(copy(sources.toArray(Stacking.Source[]::new)), pack.getFirst());
            ticks(20);
            assertEquals(most[rank - 1] - 1, hurt(pack), "linked mobs at Rank " + rank + ", plus the first");
        }
    }

    @Test
    void onlyAFullSwingStartsIt() {
        holdSword(1);
        Target first = zombie(1);
        Target next = zombie(2);

        attackBar = 0.5f;
        swing(first);
        ticks(10);
        assertEquals(0, lost(next), 1e-9, "a weak click");

        attackBar = 1;
        ticks(1);
        hitEvent(first, DamageCause.ENTITY_ATTACK);
        ticks(10);
        assertEquals(0, lost(next), 1e-9, "a Rune's own damage, no swing");

        server.getPluginManager().callEvent(new PrePlayerAttackEntityEvent(player, first, true));
        hitEvent(first, DamageCause.ENTITY_SWEEP_ATTACK);
        ticks(10);
        assertEquals(0, lost(next), 1e-9, "a sweep hit");

        swing(first);
        ticks(10);
        assertTrue(lost(next) > 0);
    }

    @Test
    void aLinkedHitNeverStartsAnother() {
        holdSword(1);
        List<Target> line = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            line.add(zombie(1 + i * 2.5));
        }
        swing(line.getFirst());
        ticks(100);
        assertEquals(3, hurt(line));
    }

    @Test
    void damagePercentAndSmiteCountOnce() {
        WeaponCopy copy = copy(source("veinstrike", 4), source("damage", 50), source("smite", 20));
        Target first = zombie(1);
        Target next = zombie(2);

        copyHit(copy, first);
        ticks(10);

        assertEquals(copy.hitDamage() * 1.2, lost(next), 1e-9);
    }

    @Test
    void witherWorksOnLinkedMobs() {
        WeaponCopy copy = copy(source("veinstrike", 4), source("wither", 50));
        Target first = zombie(1);
        Target next = zombie(2);

        copyHit(copy, first);
        ticks(300);

        assertEquals(copy.hitDamage() * 1.5, lost(next), 1e-6);
    }

    @Test
    void fireAspectWorksOnLinkedMobs() {
        WeaponCopy copy = copy(source("veinstrike", 4), source("fire_aspect", 1));
        Target first = zombie(1);
        Target next = zombie(2);

        copyHit(copy, first);
        ticks(10);

        assertTrue(next.getFireTicks() > 0);
    }

    @Test
    void theServerWideLimitMakesTheNextHitsWait() {
        WeaponCopy copy = copy(source("veinstrike", 16));
        List<Target> pack = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            pack.add(zombie(1 + i * 0.1));
        }
        copyHit(copy, pack.get(0));
        copyHit(copy, pack.get(0));
        double hit = copy.hitDamage();

        ticks(2);
        assertEquals(24, Math.round(pack.stream().mapToDouble(VeinstrikeTest::lost).sum() / hit));
        ticks(1);
        assertEquals(30, Math.round(pack.stream().mapToDouble(VeinstrikeTest::lost).sum() / hit));
    }
}
