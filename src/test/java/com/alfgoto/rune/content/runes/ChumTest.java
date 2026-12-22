package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.fishing.FishingSpots;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.TranslatableComponent;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Chum (docs/jobs/fishing/chum.md): a spot where the player looks, or a message and no cooldown. */
class ChumTest {

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private PlayerMock player;
    /** The block the player looks at (MockBukkit has no block ray trace). */
    private Block looked;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        world = new WorldMock() {
            @Override
            public RayTraceResult rayTraceBlocks(
                    Location start, Vector direction, double range, FluidCollisionMode fluids, boolean passable) {
                return looked == null
                        ? null
                        : new RayTraceResult(looked.getLocation().toVector(), looked, BlockFace.UP);
            }
        };
        world.setName("lake");
        server.addWorld(world);
        player = server.addPlayer();
        player.teleport(new Location(world, 0.5, 71, 0.5));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** A pool of {@code size} x {@code size} water, 2 deep, centred on x 8. */
    private void pool(int size) {
        for (int x = 8 - size / 2; x <= 8 + size / 2; x++) {
            for (int z = -size / 2; z <= size / 2; z++) {
                world.loadChunk(x >> 4, z >> 4);
                world.getBlockAt(x, 70, z).setType(Material.WATER);
                world.getBlockAt(x, 69, z).setType(Material.WATER);
            }
        }
        looked = world.getBlockAt(8, 70, 0);
    }

    private Rune chum() {
        return plugin.context().get(RuneRegistry.class).find("chum").orElseThrow();
    }

    private void click(int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack rod = items.create(items.get("test_fishing_rod"), 1);
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context().get(ToolLoadout.class).install(rod, chum(), rank));
        player.getInventory().setItemInMainHand(rod);
        server.getPluginManager().callEvent(new RuneClickEvent(player, ClickType.RIGHT, rod));
    }

    private double cooldownLeft() {
        return plugin.context().get(CooldownService.class).remaining(player.getUniqueId(), "chum");
    }

    private boolean spotAtThePool() {
        return plugin.context().get(FishingSpots.class).at(new Location(world, 8.5, 70.9, 0.5)).isPresent();
    }

    @Test
    void isAnEpicFishingRodRuneWithAVeryLongCooldown() {
        Rune rune = chum();
        assertEquals(Rarity.EPIC, rune.rarity());
        assertEquals(Set.of(Fit.FISHING_ROD), rune.fits());
        assertEquals(Optional.of(FishingJobModule.FISHING), rune.job());
        assertEquals(4, rune.maxRank().getAsInt());
        int[] minutes = {10, 8, 6, 5};
        for (int rank = 1; rank <= 4; rank++) {
            assertEquals(minutes[rank - 1] * 60, rune.cooldownSeconds(rank));
            assertEquals(minutes[rank - 1], rune.descriptionValues(rank).get("minutes"));
        }
    }

    @Test
    void aValidPlaceGetsASpotAndStartsTheCooldown() {
        pool(3);
        click(1);
        assertTrue(spotAtThePool());
        assertEquals(600, cooldownLeft(), 1);
    }

    @Test
    void aSmallPuddleGivesAMessageAndNoCooldown() {
        pool(1);
        click(1);
        assertEquals(
                "rune.feedback.chum.too_small", ((TranslatableComponent) player.nextActionBar()).key());
        assertEquals(0, cooldownLeft());
    }

    @Test
    void lookingAtNothingGivesAMessageAndNoCooldown() {
        click(1);
        assertNotNull(player.nextActionBar());
        assertEquals(0, cooldownLeft());
    }

    @Test
    void rechargeNeverGoesUnderTheFloor() {
        Rune recharge = plugin.context().get(RuneRegistry.class).find("recharge").orElseThrow();
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context().get(PlayerLoadout.class).install(player.getUniqueId(), recharge, 3));
        pool(3);
        // Rank 4: 300 s, 24% less would be 228 s.
        click(4);
        assertEquals(240, cooldownLeft(), 1);
    }

    @Test
    void aRelogKeepsTheChumCooldownOnly() {
        CooldownService cooldowns = plugin.context().get(CooldownService.class);
        cooldowns.start(player, "other", 600);
        pool(3);
        click(1);
        player.disconnect();
        assertTrue(cooldownLeft() > 590);
        assertEquals(0, cooldowns.remaining(player.getUniqueId(), "other"));
    }
}
