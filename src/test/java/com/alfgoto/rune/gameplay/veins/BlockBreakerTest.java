package com.alfgoto.rune.gameplay.veins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The BlockBreaker service: harvest check, causes, no durability. */
class BlockBreakerTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private BlockBreaker breaker;
    private final List<Block> broken = new ArrayList<>();
    private final List<BreakCause> causes = new ArrayList<>();

    /** Reads the cause of every Rune break event. */
    public final class CauseSpy implements Listener {
        @EventHandler
        public void onBreak(RuneBlockBreakEvent event) {
            causes.add(event.cause());
        }
    }

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("breaker");
        server.getPluginManager().registerEvents(new CauseSpy(), plugin);
        // A break fires the normal events like Player#breakBlock does: break event, then tool wear.
        breaker = new BlockBreaker(
                plugin.context().get(Triggers.class),
                (p, block) -> {
                    server.getPluginManager().callEvent(new BlockBreakEvent(block, p));
                    ItemStack tool = p.getInventory().getItemInMainHand();
                    var wear = new PlayerItemDamageEvent(p, tool, 1);
                    server.getPluginManager().callEvent(wear);
                    if (!wear.isCancelled() && tool.getItemMeta() instanceof Damageable meta) {
                        meta.setDamage(meta.getDamage() + wear.getDamage());
                        tool.setItemMeta(meta);
                    }
                    broken.add(block);
                    block.setType(Material.AIR);
                    return true;
                },
                stack -> stack.getType() != Material.STICK,
                (block, tool) -> block.getType() != Material.OBSIDIAN);
        server.getPluginManager().registerEvents(breaker, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Block block(int x, Material type) {
        Block block = world.getBlockAt(x, 10, 0);
        block.setType(type);
        return block;
    }

    private int damageOf(ItemStack tool) {
        return ((Damageable) tool.getItemMeta()).getDamage();
    }

    @Test
    void aBlockTheToolCannotHarvestIsNotBroken() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        Block stone = block(0, Material.STONE);
        Block obsidian = block(1, Material.OBSIDIAN);
        breaker.breakAll(player, List.of(stone, obsidian), BlockBreaker.Options.TOOL);
        assertEquals(List.of(stone), broken);
        assertEquals(Material.OBSIDIAN, obsidian.getType());
    }

    @Test
    void anEffectBreakWithoutTheHarvestCheckBreaksEverything() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        Block obsidian = block(1, Material.OBSIDIAN);
        breaker.breakAll(player, List.of(obsidian), BlockBreaker.Options.EFFECT);
        assertEquals(List.of(obsidian), broken);
        assertEquals(List.of(BreakCause.EFFECT), causes);
    }

    @Test
    void anAllayBreakCostsNoDurabilityAndIsTaggedAllay() {
        ItemStack pickaxe = new ItemStack(Material.IRON_PICKAXE);
        player.getInventory().setItemInMainHand(pickaxe);
        Block stone = block(0, Material.STONE);
        breaker.breakAll(player, List.of(stone), BlockBreaker.Options.ALLAY);
        assertEquals(List.of(stone), broken);
        assertEquals(List.of(BreakCause.ALLAY), causes);
        assertEquals(0, damageOf(player.getInventory().getItemInMainHand()));
    }

    @Test
    void aNormalEffectBreakStillWearsTheTool() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        breaker.breakAll(player, List.of(block(0, Material.STONE)), BlockBreaker.Options.EFFECT);
        assertEquals(1, damageOf(player.getInventory().getItemInMainHand()));
    }

    @Test
    void noDurabilityEndsWithTheBreak() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        breaker.breakAll(player, List.of(block(0, Material.STONE)), BlockBreaker.Options.ALLAY);
        breaker.breakAll(player, List.of(block(1, Material.STONE)), BlockBreaker.Options.EFFECT);
        assertEquals(1, damageOf(player.getInventory().getItemInMainHand()));
    }

    @Test
    void anAreaStartsOnlyFromAToolBreakWithoutSneaking() {
        Block stone = block(0, Material.STONE);
        ItemStack tool = new ItemStack(Material.IRON_PICKAXE);
        assertTrue(BlockBreaker.startsArea(new RuneBlockBreakEvent(player, stone, BreakCause.TOOL, tool)));
        assertFalse(BlockBreaker.startsArea(new RuneBlockBreakEvent(player, stone, BreakCause.EFFECT, tool)));
        assertFalse(BlockBreaker.startsArea(new RuneBlockBreakEvent(player, stone, BreakCause.ALLAY_EFFECT, tool)));
        // The Allay's own break applies the tool's effects (D37), unless the player sneaks.
        assertTrue(BlockBreaker.startsArea(new RuneBlockBreakEvent(player, stone, BreakCause.ALLAY, tool)));
        player.setSneaking(true);
        assertFalse(BlockBreaker.startsArea(new RuneBlockBreakEvent(player, stone, BreakCause.TOOL, tool)));
        assertFalse(BlockBreaker.startsArea(new RuneBlockBreakEvent(player, stone, BreakCause.ALLAY, tool)));
    }

    /** Like Veinminer: from a break that may start an area, breaks the next block as an effect. */
    public final class VeinSpy implements Listener {
        private final Block next;

        VeinSpy(Block next) {
            this.next = next;
        }

        @EventHandler
        public void onBreak(RuneBlockBreakEvent event) {
            if (BlockBreaker.startsArea(event)) {
                breaker.breakAll(player, List.of(next));
            }
        }
    }

    @Test
    void anAreaEffectStartedByTheAllayStaysTheAllaysAndStartsNothingMore() {
        ItemStack pickaxe = new ItemStack(Material.IRON_PICKAXE);
        player.getInventory().setItemInMainHand(pickaxe);
        Block first = block(0, Material.STONE);
        Block second = block(1, Material.STONE);
        server.getPluginManager().registerEvents(new VeinSpy(second), plugin);
        breaker.breakAll(player, List.of(first), BlockBreaker.Options.ALLAY);
        assertEquals(List.of(first, second), broken);
        assertEquals(List.of(BreakCause.ALLAY, BreakCause.ALLAY_EFFECT), causes);
        assertEquals(0, damageOf(player.getInventory().getItemInMainHand()));
    }

    @Test
    void anAreaEffectStartedByAToolBreakIsStillAPlainEffect() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        Block first = block(0, Material.STONE);
        Block second = block(1, Material.STONE);
        server.getPluginManager().registerEvents(new VeinSpy(second), plugin);
        breaker.breakAll(player, List.of(first), BlockBreaker.Options.TOOL);
        assertEquals(List.of(BreakCause.TOOL, BreakCause.EFFECT), causes);
        assertEquals(2, damageOf(player.getInventory().getItemInMainHand()));
    }

    private List<Block> row(int z, int count) {
        List<Block> blocks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Block block = world.getBlockAt(i, 20, z);
            block.setType(Material.STONE);
            blocks.add(block);
        }
        return blocks;
    }

    @Test
    void aBigBreakIsSpreadOverTicksAndEveryBlockIsBrokenOnce() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        breaker.setBlocksPerTick(256);
        List<Block> blocks = row(0, 1500);
        breaker.breakAll(player, blocks, BlockBreaker.Options.EFFECT);
        assertEquals(256, broken.size());
        assertEquals(1244, breaker.pending());
        int ticks = 1;
        while (breaker.pending() > 0) {
            breaker.tick();
            ticks++;
            assertTrue(broken.size() <= 256 * ticks);
        }
        assertEquals(6, ticks);
        assertEquals(1500, broken.size());
        assertEquals(1500, new java.util.HashSet<>(broken).size());
    }

    private long brokenInRow(int z) {
        return broken.stream().filter(b -> b.getZ() == z).count();
    }

    @Test
    void twoPlayersShareTheBudget() {
        PlayerMock other = server.addPlayer();
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        other.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        breaker.setBlocksPerTick(100);
        breaker.breakAll(player, row(0, 300), BlockBreaker.Options.EFFECT);
        breaker.breakAll(other, row(2, 300), BlockBreaker.Options.EFFECT);
        // The first player spent this tick's budget before the second break existed.
        assertEquals(100, broken.size());
        breaker.tick();
        // The next tick's budget is shared: 50 blocks each.
        assertEquals(150, brokenInRow(0));
        assertEquals(50, brokenInRow(2));
        while (breaker.pending() > 0) {
            breaker.tick();
        }
        assertEquals(600, broken.size());
    }

    @Test
    void theRestStopsWhenTheToolIsSwapped() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        breaker.setBlocksPerTick(10);
        breaker.breakAll(player, row(0, 50), BlockBreaker.Options.EFFECT);
        player.getInventory().setItemInMainHand(new ItemStack(Material.STICK));
        breaker.tick();
        breaker.tick();
        assertEquals(10, broken.size());
    }

    @Test
    void aHotbarBreakKeepsADropThatMergedIntoTheHeldStack() {
        // The break adds a coal to the player, like the Route stage does while the tool is swapped in.
        BlockBreaker merging = new BlockBreaker(
                plugin.context().get(Triggers.class),
                (p, block) -> {
                    p.getInventory().addItem(new ItemStack(Material.COAL, 1));
                    block.setType(Material.AIR);
                    return true;
                },
                stack -> true,
                (block, tool) -> true);
        player.getInventory().setHeldItemSlot(4);
        player.getInventory().setItemInMainHand(new ItemStack(Material.COAL, 10));
        player.getInventory().setItem(0, new ItemStack(Material.IRON_PICKAXE));
        merging.breakAll(player, List.of(block(0, Material.COAL_ORE)), BlockBreaker.Options.ALLAY, 0);
        assertEquals(Material.IRON_PICKAXE, player.getInventory().getItem(0).getType());
        int coal = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && stack.getType() == Material.COAL) {
                coal += stack.getAmount();
            }
        }
        assertEquals(11, coal);
    }

    @Test
    void aHotbarBreakMutesActiveEffectsOnlyAroundTheSwap() {
        List<String> calls = new ArrayList<>();
        breaker.onSwap((p, on) -> calls.add(on + ":" + p.getInventory().getItemInMainHand().getType()));
        player.getInventory().setHeldItemSlot(4);
        player.getInventory().setItemInMainHand(new ItemStack(Material.DIRT));
        player.getInventory().setItem(0, new ItemStack(Material.IRON_PICKAXE));
        breaker.breakAll(player, List.of(block(0, Material.STONE)), BlockBreaker.Options.ALLAY, 0);
        // Muted before the swap (dirt in hand), unmuted after the swap is put back (dirt again).
        assertEquals(List.of("true:DIRT", "false:DIRT"), calls);
    }

    @Test
    void anAllayBreakStopsWhenTheHotbarSlotHoldsAnotherItem() {
        player.getInventory().setHeldItemSlot(4);
        player.getInventory().setItem(0, new ItemStack(Material.IRON_PICKAXE));
        breaker.setBlocksPerTick(10);
        breaker.breakAll(player, row(0, 50), BlockBreaker.Options.ALLAY, 0);
        player.getInventory().setItem(0, new ItemStack(Material.IRON_SHOVEL));
        breaker.tick();
        assertEquals(10, broken.size());
    }

    @Test
    void theRestStopsWhenThePlayerChangesWorld() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        breaker.setBlocksPerTick(10);
        breaker.breakAll(player, row(0, 50), BlockBreaker.Options.EFFECT);
        player.teleport(server.addSimpleWorld("other").getSpawnLocation());
        breaker.tick();
        assertEquals(10, broken.size());
    }
}
