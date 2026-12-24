package com.alfgoto.rune.content.quests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.quests.Quest;
import com.alfgoto.rune.gameplay.quests.QuestBook;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.weapons.Withering;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.visuals.menu.MenuStrings;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class ArcheryQuestsModuleTest {

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private PlayerMock player;
    private QuestTypeRegistry types;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit reports what it lacks by SKIPPING the test, so keep this setup: the player joins before the
        // plugin loads (no getVirtualHost for the pack join listener), in a world that has populators (Custom ores).
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }

            @Override
            public RayTraceResult rayTraceBlocks(
                    Location start, Vector direction, double distance, FluidCollisionMode fluids, boolean passable) {
                return null; // an empty world: no block stops the laser
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, 64, 0));
        types = plugin.context().get(QuestTypeRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private JobActionEvent kill(EntityType mob, double distance, ItemStack weapon, boolean full) {
        return JobActionEvent.kill(
                player, CombatJobsModule.ARCHERY, 4, new Location(world, distance, 64, 0), weapon, mob, full, 1);
    }

    private QuestType type(String id) {
        return types.registry().get(id);
    }

    @Test
    void baseSizesMatchTheDesign() {
        assertEquals(20, type("archery_hunt").baseSize());
        assertEquals(30, type("archery_weapon").baseSize());
        assertEquals(6, type("archery_variety").baseSize());
        assertEquals(10, type("archery_distance").baseSize());
        for (String id : new String[] {"archery_hunt", "archery_weapon", "archery_variety", "archery_distance"}) {
            assertEquals(CombatJobsModule.ARCHERY, type(id).job());
        }
    }

    @Test
    void huntCountsSkeletonsOnly() {
        QuestType hunt = type("archery_hunt");
        assertTrue(hunt.objective().counts(kill(EntityType.SKELETON, 5, null, true)));
        assertTrue(hunt.objective().counts(kill(EntityType.STRAY, 5, null, true)));
        assertFalse(hunt.objective().counts(kill(EntityType.ZOMBIE, 5, null, true)));
        assertFalse(hunt.objective().counts(kill(EntityType.SKELETON, 5, null, false)), "reduced XP");
    }

    @Test
    void weaponCountsTheHuntersBowOnly() {
        QuestType weapon = type("archery_weapon");
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack hunters = items.create(items.get("hunters_bow"), 1);
        ItemStack recurve = items.create(items.get("recurve_bow"), 1);
        assertTrue(weapon.objective().counts(kill(EntityType.ZOMBIE, 5, hunters, true)));
        assertFalse(weapon.objective().counts(kill(EntityType.ZOMBIE, 5, recurve, true)));
        assertFalse(weapon.objective().counts(kill(EntityType.ZOMBIE, 5, null, true)));
        assertFalse(weapon.objective().counts(kill(EntityType.ZOMBIE, 5, hunters, false)), "reduced XP");
    }

    @Test
    void varietyKeysByMobType() {
        QuestType variety = type("archery_variety");
        JobActionEvent zombie = kill(EntityType.ZOMBIE, 5, null, true);
        JobActionEvent creeper = kill(EntityType.CREEPER, 5, null, true);
        assertTrue(variety.objective().counts(zombie));
        assertEquals("ZOMBIE", variety.distinct().apply(zombie));
        assertEquals("CREEPER", variety.distinct().apply(creeper));
        assertFalse(variety.objective().counts(kill(EntityType.ZOMBIE, 5, null, false)), "reduced XP");
    }

    @Test
    void distanceGrowsWithTheQuestTier() {
        QuestType distance = type("archery_distance");
        int[] blocks = {15, 20, 25, 30, 35};
        for (Rarity tier : Rarity.normal()) {
            int needed = blocks[tier.ordinal()];
            assertTrue(distance.objective().counts(kill(EntityType.ZOMBIE, needed, null, true), tier), tier.id());
            assertFalse(distance.objective().counts(kill(EntityType.ZOMBIE, needed - 1, null, true), tier), tier.id());
            assertFalse(distance.objective().counts(kill(EntityType.ZOMBIE, needed, null, false), tier), "reduced XP");
            assertEquals(String.valueOf(needed), distance.nameValue(tier));
        }
    }

    @Test
    void theQuestNameShowsItsDistance() {
        QuestBook book = plugin.context().get(QuestBook.class);
        Quest quest = book.set(player.getUniqueId(), 1, type("archery_distance"), Rarity.EPIC);
        assertEquals(List.of("30"), quest.nameArgs());
        assertEquals("Kill from 30+ blocks", MenuStrings.forLocale(Locale.US)
                .get(quest.type().translationKey(), quest.type().fallbackName(), quest.nameArgs().toArray()));
        assertEquals("Tuer à 30+ blocs", MenuStrings.forLocale(Locale.FRANCE)
                .get(quest.type().translationKey(), quest.type().fallbackName(), quest.nameArgs().toArray()));
    }

    @Test
    void aWandLaserKillFiresAnArcheryKillAndAdvancesTheDistanceQuest() {
        QuestBook book = plugin.context().get(QuestBook.class);
        book.set(player.getUniqueId(), 1, type("archery_distance"), Rarity.COMMON);
        List<JobActionEvent> kills = recordKills();
        Zombie zombie = zombie(35);
        zombie.setHealth(1);

        fireWand();

        assertTrue(zombie.isDead(), "the laser killed the zombie");
        assertEquals(1, kills.size());
        JobActionEvent kill = kills.get(0);
        assertEquals(CombatJobsModule.ARCHERY, kill.job());
        assertEquals(EntityType.ZOMBIE, kill.mob());
        assertEquals(35, kill.location().getZ(), 1e-9);
        assertTrue(kill.fullXp());
        assertEquals(1, book.progress(player.getUniqueId(), 1));
    }

    @Test
    void aWitherWoundKillOfAWandGivesArcheryCredit() {
        QuestBook book = plugin.context().get(QuestBook.class);
        book.set(player.getUniqueId(), 1, type("archery_distance"), Rarity.COMMON);
        List<JobActionEvent> kills = recordKills();
        Zombie zombie = zombie(35);
        zombie.setHealth(1);
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack wand = items.create(items.get("arcane_wand"), 1);
        // The wand is not in the hand when the wound kills: the wound remembers its own weapon.
        player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_SWORD));

        plugin.context().get(Withering.class).wither(zombie, player, 10, 1, wand);
        server.getScheduler().performTicks(21);

        assertTrue(zombie.isDead(), "the wound killed the zombie");
        assertEquals(1, kills.size());
        assertEquals(CombatJobsModule.ARCHERY, kills.get(0).job());
        assertEquals(EntityType.ZOMBIE, kills.get(0).mob());
        assertTrue(kills.get(0).fullXp());
        assertEquals(1, book.progress(player.getUniqueId(), 1));
    }

    private Zombie zombie(double z) {
        HurtableZombie zombie = new HurtableZombie(server);
        zombie.setLocation(new Location(world, 0, 64, z));
        server.registerEntity(zombie);
        return zombie;
    }

    /** MockBukkit has no {@code damage(amount, source)}: this one does what the server does for it. */
    private static final class HurtableZombie extends ZombieMock {

        private final ServerMock server;

        HurtableZombie(ServerMock server) {
            super(server, UUID.randomUUID());
            this.server = server;
        }

        @Override
        @SuppressWarnings("removal")
        public void damage(double amount, DamageSource source) {
            EntityDamageByEntityEvent hit = new EntityDamageByEntityEvent(
                    source.getDirectEntity(), this, EntityDamageEvent.DamageCause.CUSTOM, source, amount);
            server.getPluginManager().callEvent(hit);
            setLastDamageCause(hit);
            setKiller((Player) source.getCausingEntity());
            setHealth(Math.max(0, getHealth() - hit.getFinalDamage()));
        }
    }

    /** A plain right-click with an Arcane Wand, looking along +Z. */
    private void fireWand() {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack wand = items.create(items.get("arcane_wand"), 1);
        player.getInventory().setItemInMainHand(wand);
        server.getPluginManager()
                .callEvent(new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR, wand, null, BlockFace.SELF));
    }

    private List<JobActionEvent> recordKills() {
        List<JobActionEvent> kills = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onAction(JobActionEvent event) {
                kills.add(event);
            }
        }, plugin);
        return kills;
    }
}
