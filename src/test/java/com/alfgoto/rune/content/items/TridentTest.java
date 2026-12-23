package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.Burning;
import com.alfgoto.rune.gameplay.weapons.ThrownTridents;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.entity.Zombie;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseLootEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootContext;
import org.bukkit.loot.LootTable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.TridentMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Trident (docs/jobs/combat-archery/trident.md). */
class TridentTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private ActiveEffects effects;
    private ThrownTridents tridents;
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
        // No block in sight, so a turret goes at the player's feet (MockBukkit has no ray trace).
        player = new PlayerMock(server, "thrower") {
            @Override
            public RayTraceResult rayTraceBlocks(double maxDistance) {
                return null;
            }
        };
        server.addPlayer(player);
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(ActiveEffects.class);
        tridents = plugin.context().get(ThrownTridents.class);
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

    /** What MockBukkit's trident lacks: the item, Loyalty, the pickup status and the owner. */
    private final class Thrown extends TridentMock {
        private ItemStack item;
        private int loyalty;
        private boolean dealtDamage;
        private boolean removed;
        private AbstractArrow.PickupStatus pickup = AbstractArrow.PickupStatus.ALLOWED;

        private Thrown(ItemStack item) {
            super(TridentTest.this.server, UUID.randomUUID());
            this.item = item.clone();
        }

        @Override
        public ItemStack getItemStack() {
            return item.clone();
        }

        @Override
        public void setItemStack(ItemStack stack) {
            item = stack.clone();
        }

        @Override
        public void setLoyaltyLevel(int level) {
            loyalty = level;
        }

        @Override
        public boolean hasDealtDamage() {
            return dealtDamage;
        }

        @Override
        public void setHasDealtDamage(boolean dealt) {
            dealtDamage = dealt;
        }

        @Override
        public AbstractArrow.PickupStatus getPickupStatus() {
            return pickup;
        }

        @Override
        public UUID getOwnerUniqueId() {
            return player.getUniqueId();
        }

        @Override
        public boolean isValid() {
            return !removed;
        }

        @Override
        public void remove() {
            removed = true;
        }
    }

    /** A Trident in the main hand, with each of {@code runes} at Rank 1. */
    private ItemStack hold(String... runes) {
        ItemStack stack = items.create(items.get("trident"), 1);
        for (String rune : runes) {
            assertEquals(
                    ToolLoadout.Result.INSTALLED,
                    loadout.install(stack, plugin.context().get(RuneRegistry.class).get(rune), 1),
                    rune);
        }
        player.getInventory().setItemInMainHand(stack);
        effects.refresh(player);
        return stack;
    }

    /** Throws the trident in the main hand, as the server does; the hand is then empty. */
    private Thrown throwTrident() {
        Thrown trident = new Thrown(player.getInventory().getItemInMainHand());
        trident.setLocation(player.getLocation());
        trident.setShooter(player);
        server.registerEntity(trident);
        server.getPluginManager().callEvent(new ProjectileLaunchEvent(trident));
        player.getInventory().setItemInMainHand(null);
        effects.refresh(player);
        return trident;
    }

    private Zombie zombie() {
        ZombieMock zombie = new ZombieMock(server, UUID.randomUUID());
        zombie.setLocation(player.getLocation());
        server.registerEntity(zombie);
        return zombie;
    }

    private EntityDamageByEntityEvent hit(Entity damager, Entity victim, DamageCause cause, DamageType type) {
        DamageSource source = DamageSource.builder(type)
                .withCausingEntity(player)
                .withDirectEntity(damager)
                .build();
        var event = new EntityDamageByEntityEvent(damager, victim, cause, source, 9);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private double thrownHit(Trident trident, Entity victim) {
        return hit(trident, victim, DamageCause.PROJECTILE, DamageType.TRIDENT).getDamage();
    }

    private void die(Zombie zombie, Entity damager, DamageCause cause, DamageType type) {
        DamageSource source = DamageSource.builder(type)
                .withCausingEntity(player)
                .withDirectEntity(damager)
                .build();
        zombie.setLastDamageCause(new EntityDamageByEntityEvent(damager, zombie, cause, source, 9));
        zombie.setKiller(player);
        server.getPluginManager().callEvent(new EntityDeathEvent(zombie, source, new ArrayList<>()));
    }

    private boolean isRuneTrident(ItemStack stack) {
        return items.of(stack).filter(item -> item.id().equals("trident")).isPresent();
    }

    private long tridentsInInventory() {
        return java.util.Arrays.stream(player.getInventory().getContents()).filter(this::isRuneTrident).count();
    }

    /** The listener never reads the table (MockBukkit has no vanilla one). */
    private static LootTable anyTable() {
        return new LootTable() {
            @Override
            public Collection<ItemStack> populateLoot(Random random, LootContext context) {
                return List.of();
            }

            @Override
            public void fillInventory(Inventory inventory, Random random, LootContext context) {}

            @Override
            public NamespacedKey getKey() {
                return NamespacedKey.minecraft("chests/buried_treasure");
            }
        };
    }

    private static ItemStack enchantedVanilla() {
        ItemStack stack = new ItemStack(Material.TRIDENT);
        stack.addUnsafeEnchantment(Enchantment.RIPTIDE, 3);
        return stack;
    }

    @Test
    void theTridentHasTheVanillaLookAndNoEnchantment() {
        ItemStack stack = items.create(items.get("trident"), 1);
        assertEquals("minecraft:trident", stack.getItemMeta().getItemModel().toString());
        assertTrue(stack.getEnchantments().isEmpty());
    }

    @Test
    void theDrownedDropsTheRuneTrident() {
        List<ItemStack> drops = new ArrayList<>(List.of(enchantedVanilla(), new ItemStack(Material.ROTTEN_FLESH)));
        server.getPluginManager().callEvent(new EntityDeathEvent(
                zombie(), DamageSource.builder(DamageType.GENERIC).build(), drops));
        assertTrue(isRuneTrident(drops.get(0)));
        assertTrue(drops.get(0).getEnchantments().isEmpty());
        assertEquals(Material.ROTTEN_FLESH, drops.get(1).getType());
    }

    @Test
    void chestsGiveTheRuneTrident() {
        LootGenerateEvent event = new LootGenerateEvent(
                player.getWorld(),
                null,
                null,
                anyTable(),
                new LootContext.Builder(player.getLocation()).build(),
                new ArrayList<>(List.of(enchantedVanilla())),
                false);
        server.getPluginManager().callEvent(event);
        assertTrue(isRuneTrident(event.getLoot().getFirst()));
        assertTrue(event.getLoot().getFirst().getEnchantments().isEmpty());
    }

    @Test
    void vaultsGiveTheRuneTrident() {
        var block = player.getWorld().getBlockAt(0, 64, 0);
        var event = new BlockDispenseLootEvent(
                player,
                block,
                new ArrayList<>(List.of(enchantedVanilla())),
                anyTable());
        server.getPluginManager().callEvent(event);
        assertTrue(isRuneTrident(event.getDispensedLoot().getFirst()));
        assertTrue(event.getDispensedLoot().getFirst().getEnchantments().isEmpty());
    }

    @Test
    void aThrownTridentGetsLoyaltyAndKeepsItsRunes() {
        hold("damage", "wither");
        Thrown trident = throwTrident();
        assertEquals(3, trident.loyalty);
        assertTrue(trident.getItemStack().getEnchantments().isEmpty());
        assertEquals(2, loadout.installed(trident.getItemStack()).size());
    }

    @Test
    void aTridentStillOutTooLongIsHandedBackWithItsRunes() {
        hold("damage");
        // It stays next to the player, as if stuck in a block there: too long still hands it back.
        Thrown trident = throwTrident();
        for (int i = 0; i <= 15 * 20; i++) {
            tridents.tick(player);
        }
        assertTrue(trident.removed);
        assertEquals(1, tridentsInInventory());
        ItemStack back = java.util.Arrays.stream(player.getInventory().getContents())
                .filter(this::isRuneTrident)
                .findFirst()
                .orElseThrow();
        assertEquals("damage", loadout.installed(back).getFirst().rune().id());
    }

    @Test
    void aTridentTooFarIsHandedBack() {
        hold();
        Thrown trident = throwTrident();
        trident.setLocation(player.getLocation().add(200, 0, 0));
        tridents.tick(player);
        assertTrue(trident.removed);
        assertEquals(1, tridentsInInventory());
    }

    @Test
    void aTridentFallingIntoTheVoidTurnsBack() {
        hold();
        Thrown trident = throwTrident();
        var below = player.getLocation();
        below.setY(player.getWorld().getMinHeight() - 1);
        player.teleport(below.clone().add(0, 40, 0));
        trident.setLocation(below);
        trident.setVelocity(new Vector(0, -2, 0));
        tridents.tick(player);
        assertTrue(trident.dealtDamage);
        assertEquals(new Vector(), trident.getVelocity());
        assertFalse(trident.removed);
    }

    @Test
    void leavingHandsTheTridentBackOnce() {
        hold();
        Thrown trident = throwTrident();
        server.getPluginManager().callEvent(new PlayerQuitEvent(
                player, net.kyori.adventure.text.Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        server.getPluginManager().callEvent(new PlayerQuitEvent(
                player, net.kyori.adventure.text.Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        assertTrue(trident.removed);
        assertEquals(1, tridentsInInventory());
    }

    @Test
    void watchersFollowTheWayOutUntilItHitsSomething() {
        List<org.bukkit.Location> seen = new ArrayList<>();
        tridents.addFlightWatcher((owner, trident, from, to) -> {
            seen.add(to);
            return false;
        });
        hold();
        Thrown trident = throwTrident();
        tridents.tick(player);
        trident.dealtDamage = true;
        tridents.tick(player); // the tick it hits still counts
        tridents.tick(player); // on the way back
        assertEquals(2, seen.size());
    }

    @Test
    void aThrowAWatcherUsedUpIsNotWatchedAgain() {
        List<org.bukkit.Location> seen = new ArrayList<>();
        tridents.addFlightWatcher((owner, trident, from, to) -> {
            seen.add(to);
            return true;
        });
        hold();
        throwTrident();
        tridents.tick(player);
        tridents.tick(player);
        assertEquals(1, seen.size());
    }

    @Test
    void aCreativeThrowIsNeverGivenBackTwice() {
        hold();
        Thrown trident = throwTrident();
        trident.pickup = AbstractArrow.PickupStatus.CREATIVE_ONLY;
        tridents.recallAll(player);
        assertTrue(trident.removed);
        assertEquals(0, tridentsInInventory());
    }

    @Test
    void onlySwordRunesFit() {
        ItemStack trident = hold();
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        for (String id : List.of("damage", "smite", "wither", "fire_aspect", "turret", "attack_speed")) {
            assertTrue(loadout.fits(trident, runes.get(id)), id);
        }
        for (String id : List.of("laser", "infinity", "homing", "arrow_rain")) {
            assertFalse(loadout.fits(trident, runes.get(id)), id);
        }
    }

    @Test
    void theThrownHitKeepsItsDamageAfterASwap() {
        hold("damage", "smite");
        Thrown trident = throwTrident();
        player.getInventory().setItemInMainHand(new ItemStack(Material.STICK));
        effects.refresh(player);
        assertEquals(8 * 1.2 * 1.2, thrownHit(trident, zombie()), 1e-9);
    }

    @Test
    void theThrownTridentBurnsAndWithersAfterASwap() {
        hold("wither", "fire_aspect");
        Thrown trident = throwTrident();
        Target target = new Target();
        target.setLocation(player.getLocation());
        server.registerEntity(target);
        thrownHit(trident, target);
        assertTrue(plugin.context().get(Burning.class).isBurning(target));
        server.getScheduler().performTicks(20);
        assertTrue(target.taken.contains(DamageType.ON_FIRE), "fire");
        assertTrue(target.taken.contains(DamageType.MAGIC), "wither");
    }

    @Test
    void theMeleeHitBurnsAndWithers() {
        hold("wither", "fire_aspect");
        Target target = new Target();
        target.setLocation(player.getLocation());
        server.registerEntity(target);
        hit(player, target, DamageCause.ENTITY_ATTACK, DamageType.PLAYER_ATTACK);
        assertTrue(plugin.context().get(Burning.class).isBurning(target));
        server.getScheduler().performTicks(20);
        assertTrue(target.taken.contains(DamageType.MAGIC), "wither");
    }

    @Test
    void aVanillaTridentNeverUsesTheHeldRunes() {
        Thrown vanilla = new Thrown(new ItemStack(Material.TRIDENT));
        vanilla.setLocation(player.getLocation());
        vanilla.setShooter(player);
        server.registerEntity(vanilla);
        server.getPluginManager().callEvent(new ProjectileLaunchEvent(vanilla));
        hold("fire_aspect");
        Zombie mob = zombie();
        thrownHit(vanilla, mob);
        assertFalse(plugin.context().get(Burning.class).isBurning(mob));
        assertEquals(0, vanilla.loyalty);
        die(mob, vanilla, DamageCause.PROJECTILE, DamageType.TRIDENT);
        assertTrue(kills.isEmpty());
    }

    @Test
    void aThrownKillGivesCombatXpAndMasteryOnTheFlyingTrident() {
        hold();
        Thrown trident = throwTrident();
        die(zombie(), trident, DamageCause.PROJECTILE, DamageType.TRIDENT);
        assertEquals("combat", kills.getFirst().job().id());
        assertTrue(kills.getFirst().xp() > 0);
        assertEquals(1, plugin.context().get(ToolMastery.class).progress(trident.getItemStack()), 1e-9);
    }

    @Test
    void aMeleeKillGivesCombatXp() {
        hold();
        die(zombie(), player, DamageCause.ENTITY_ATTACK, DamageType.PLAYER_ATTACK);
        assertEquals("combat", kills.getFirst().job().id());
        assertEquals(
                1,
                plugin.context()
                        .get(ToolMastery.class)
                        .progress(player.getInventory().getItemInMainHand()),
                1e-9);
    }

    private PlayerInteractEvent rightClick(Player who) {
        var event = new PlayerInteractEvent(
                who,
                Action.RIGHT_CLICK_AIR,
                who.getInventory().getItemInMainHand(),
                null,
                org.bukkit.block.BlockFace.SELF,
                EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void sneakRightClickFiresTheRuneAndDoesNotThrow() {
        hold("turret");
        player.setSneaking(true);
        PlayerInteractEvent event = rightClick(player);
        assertEquals(Event.Result.DENY, event.useItemInHand());
        // The turret stands: a display of the trident.
        assertEquals(1, player.getWorld().getEntitiesByClass(org.bukkit.entity.ItemDisplay.class).size());
    }

    @Test
    void rightClickAloneOnlyThrows() {
        hold("turret");
        PlayerInteractEvent event = rightClick(player);
        assertNotEquals(Event.Result.DENY, event.useItemInHand());
        assertTrue(player.getWorld().getEntitiesByClass(org.bukkit.entity.ItemDisplay.class).isEmpty());
    }

    @Test
    void sneakingWithNoSkillStillThrows() {
        hold();
        player.setSneaking(true);
        assertNotEquals(Event.Result.DENY, rightClick(player).useItemInHand());
    }

    /**
     * MockBukkit has no last damage and no damage from a source without an entity: this mob takes the fire and the
     * wounds like the server does, and remembers what dealt them.
     */
    private final class Target extends ZombieMock {
        private final List<DamageType> taken = new ArrayList<>();
        private double lastDamage;

        private Target() {
            super(TridentTest.this.server, UUID.randomUUID());
        }

        @Override
        public void damage(double amount, DamageSource source) {
            taken.add(source.getDamageType());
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
}
