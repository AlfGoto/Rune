package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.detection.OreRevealEvent;
import com.alfgoto.rune.gameplay.detection.SonarPing;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.structureloot.StructureLoot;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.TunnelScan;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Mining Relics: Warden Pickaxe (sonar), Starbreaker (5x5) and where they are found. */
class MiningRelicsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private final List<Block> broken = new ArrayList<>();
    private final List<OreRevealEvent> reveals = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("relics");
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        server.getScheduler().performOneTick();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onReveal(OreRevealEvent event) {
                reveals.add(event);
            }
        }, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack tool(String id) {
        return items.create(items.get(id), 1);
    }

    private void mineStone(String toolId, BreakCause cause) {
        ItemStack tool = tool(toolId);
        player.getInventory().setItemInMainHand(tool);
        for (int x = -3; x <= 3; x++) {
            for (int y = 7; y <= 13; y++) {
                for (int z = -3; z <= 3; z++) {
                    world.getBlockAt(x, y, z).setType(Material.STONE);
                }
            }
        }
        BlockBreaker multi = new BlockBreaker(plugin.context().get(Triggers.class), (p, block) -> {
            broken.add(block);
            block.setType(Material.AIR);
            return true;
        });
        new TunnelerListener(items, plugin.context().get(ActiveEffects.class), multi, stack -> false)
                .onBlockBreak(new RuneBlockBreakEvent(player, world.getBlockAt(0, 10, 0), cause, tool));
    }

    @Test
    void bothAreLegendaryAndNotCraftable() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        for (String id : List.of("warden_pickaxe", "starbreaker")) {
            assertEquals(Rarity.LEGENDARY, items.get(id).rarity());
            assertEquals(18, loadout.capacity(tool(id)));
            assertTrue(book.find(id).isEmpty());
        }
    }

    @Test
    void starbreakerMinesFiveByFiveWithNoSpeedLoss() {
        assertEquals(0, Stacking.total("efficiency", loadout.sources(tool("starbreaker"))));
        mineStone("starbreaker", BreakCause.TOOL);
        assertEquals(24, broken.size());
        assertFalse(broken.contains(world.getBlockAt(0, 10, 0)));
    }

    @Test
    void starbreakerEffectBreaksStartNothing() {
        mineStone("starbreaker", BreakCause.EFFECT);
        assertEquals(0, broken.size());
    }

    @Test
    void tunnelerStaysThreeByThree() {
        mineStone("tunneler", BreakCause.TOOL);
        assertEquals(8, broken.size());
    }

    @Test
    void bigSquareHas24Blocks() {
        assertEquals(24, TunnelScan.square(world.getBlockAt(0, 10, 0), BlockFace.NORTH, 2, b -> true).size());
        assertTrue(TunnelScan.square(world.getBlockAt(0, 10, 0), BlockFace.NORTH, 0, b -> true).isEmpty());
    }

    private SonarPing sonar() {
        return new SonarPing(items, plugin.context().get(ActiveEffects.class), stack -> false, 8);
    }

    @Test
    void starbreakerMiningForwardIsCenteredOnTheBlockAbove() {
        mineStone("starbreaker", BreakCause.TOOL);
        assertEquals(24, broken.size());
        assertTrue(broken.contains(world.getBlockAt(0, 11, 0)));
        assertTrue(broken.contains(world.getBlockAt(2, 13, 0)));
        assertFalse(broken.contains(world.getBlockAt(0, 10, 0)));
        assertFalse(broken.contains(world.getBlockAt(0, 8, 0)));
    }

    @Test
    void starbreakerMiningDownStaysCentered() {
        Location look = player.getLocation();
        look.setPitch(90);
        player.teleport(look);
        mineStone("starbreaker", BreakCause.TOOL);
        assertEquals(24, broken.size());
        assertTrue(broken.contains(world.getBlockAt(2, 10, 2)));
        assertTrue(broken.contains(world.getBlockAt(-2, 10, -2)));
    }

    @Test
    void wardenSonarPingsByItselfWithin16BlocksOfThePlayer() {
        ItemStack warden = tool("warden_pickaxe");
        assertEquals(16, Stacking.total(SonarPing.EFFECT_ID, loadout.sources(warden)));
        player.getInventory().setItemInMainHand(warden);
        // High enough that the 16-block cube stays inside the test world.
        player.teleport(new Location(world, 0.5, 60, 0.5));
        world.getBlockAt(0, 60, 16).setType(Material.IRON_ORE);
        world.getBlockAt(0, 60, 17).setType(Material.GOLD_ORE); // out of range
        world.getBlockAt(-16, 60, 0).setType(Material.DEEPSLATE_COAL_ORE);
        sonar().ping(player);
        assertEquals(1, reveals.size());
        List<Block> ores = reveals.get(0).ores();
        assertEquals(2, ores.size());
        assertFalse(ores.contains(world.getBlockAt(0, 60, 17)));
    }

    @Test
    void worldheartIsAFusedRelicWithThe5x5TheOrePingAndThePull() {
        ItemStack heart = tool("worldheart");
        assertEquals(Rarity.LEGENDARY, items.get("worldheart").rarity());
        assertEquals(18, loadout.capacity(heart));
        var sources = loadout.sources(heart);
        assertEquals(1, Stacking.total(TunnelerListener.WIDE_EFFECT_ID, sources));
        assertEquals(24, Stacking.total(com.alfgoto.rune.gameplay.detection.OrePing.EFFECT_ID, sources));
        assertEquals(16, Stacking.total(com.alfgoto.rune.gameplay.detection.OrePull.EFFECT_ID, sources));
        assertEquals(0, Stacking.total("efficiency", sources));
        var recipe = plugin.context().get(RecipeBook.class).find("worldheart").orElseThrow();
        assertEquals("worldheart", recipe.result());
    }

    @Test
    void revealedOresAreRememberedUntilTheOutlineEnds() {
        var revealed = new com.alfgoto.rune.gameplay.detection.RevealedOres(() -> 100L);
        player.teleport(new Location(world, 0.5, 60, 0.5));
        Block near = world.getBlockAt(0, 60, 10);
        Block far = world.getBlockAt(0, 60, 20);
        near.setType(Material.IRON_ORE);
        far.setType(Material.IRON_ORE);
        revealed.onReveal(new OreRevealEvent(player, List.of(near, far), 50));
        assertEquals(List.of(near), revealed.within(player, 16));
        assertEquals(2, revealed.within(player, 24).size());
    }

    @Test
    void wardenSonarNeedsTheRelicInHand() {
        player.teleport(new Location(world, 0.5, 60, 0.5));
        world.getBlockAt(3, 60, 0).setType(Material.IRON_ORE);
        player.getInventory().setItemInMainHand(tool("bone_pickaxe"));
        sonar().ping(player);
        player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_PICKAXE));
        sonar().ping(player);
        assertTrue(reveals.isEmpty());
    }

    @Test
    void lootIsGatedByMiningLevel25() {
        StructureLoot loot = plugin.context().get(StructureLoot.class);
        for (String table : List.of(
                "minecraft:chests/trial_chambers/reward_ominous", "rune:quests/mining",
                "minecraft:chests/ancient_city")) {
            assertTrue(loot.tables().contains(table), table);
            // A new player is under the Level 25 gate: nothing, whatever the dice say.
            assertTrue(loot.roll(player.getUniqueId(), table, new Random(1)).isEmpty());
        }
    }
}
