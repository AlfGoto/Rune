package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Shared setup of the drop listener tests (1.1 Foundations: safety net before F2 / F3). The listeners are built by
 * hand with a fixed random and called with real Bukkit events, so a test never depends on luck. A chance that is a
 * multiple of 100 never rolls, so it is exact.
 */
abstract class DropTestBase {

    /** A random that always succeeds a roll (a roll succeeds when random * 100 is under the chance). */
    static final DoubleSupplier LUCKY = () -> 0.0;

    /** A random that fails every roll of a chance under 100. */
    static final DoubleSupplier UNLUCKY = () -> 0.999;

    ServerMock server;
    RunePlugin plugin;
    PlayerMock player;
    World world;
    ItemRegistry items;
    RuneRegistry runes;
    ToolLoadout loadout;
    ActiveEffects active;
    BlockTracker tracker;
    Triggers triggers;
    private int tools;

    @BeforeEach
    void setUpServer() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("drops");
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        active = plugin.context().get(ActiveEffects.class);
        tracker = plugin.context().get(BlockTracker.class);
        triggers = plugin.context().get(Triggers.class);
        player.teleport(world.getSpawnLocation()); // area breaks refuse blocks of another world
        // MockBukkit has no vanilla furnace recipes: the few Smelt needs.
        smeltRecipe("raw_iron", Material.RAW_IRON, Material.IRON_INGOT);
        smeltRecipe("cobblestone", Material.COBBLESTONE, Material.STONE);
        smeltRecipe("stone", Material.STONE, Material.SMOOTH_STONE);
    }

    private void smeltRecipe(String key, Material from, Material to) {
        Bukkit.addRecipe(new FurnaceRecipe(new NamespacedKey("rune_test", key), new ItemStack(to), from, 0f, 200));
    }

    @AfterEach
    void tearDownServer() {
        MockBukkit.unmock();
    }

    /** A Rune Tool of the kind with Traits given as (effect id, value) pairs, held in the main hand. */
    ItemStack hold(ToolKind kind, Object... traits) {
        TraitBinding[] bindings = new TraitBinding[traits.length / 2];
        for (int i = 0; i < bindings.length; i++) {
            bindings[i] = TraitBinding.always((String) traits[2 * i], ((Number) traits[2 * i + 1]).doubleValue());
        }
        ToolSpec spec = bindings.length == 0 ? ToolSpec.DEFAULT : ToolSpec.DEFAULT.withTrait("drop_test", 0, bindings);
        ItemStack tool = items.create(
                items.register(RuneItem.tool("drop_tool_" + tools++, Rarity.LEGENDARY, kind, "test_rune", spec)), 1);
        player.getInventory().setItemInMainHand(tool);
        return tool;
    }

    /** Installs a Rune on a tool, then holds it again. */
    void install(ItemStack tool, String runeId, int rank) {
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(tool, runes.get(runeId), rank));
        player.getInventory().setItemInMainHand(tool);
    }

    Block block(Material type) {
        return block(0, type);
    }

    Block block(int x, Material type) {
        Block block = world.getBlockAt(x, 10, 0);
        block.setType(type);
        return block;
    }

    /** A crop at the age (its maximum when the age is negative). */
    Block crop(Material type, int age) {
        Block block = block(type);
        Ageable data = (Ageable) block.getBlockData();
        data.setAge(age < 0 ? data.getMaximumAge() : age);
        block.setBlockData(data);
        return block;
    }

    void tag(Block block, BlockTag tag) {
        tracker.add(block, tag);
    }

    BlockBreakEvent breakEvent(Block block) {
        return new BlockBreakEvent(block, player);
    }

    /** The drop event of a block whose vanilla drops are the given stacks. */
    BlockDropItemEvent drops(Block block, ItemStack... stacks) {
        List<Item> dropped = new ArrayList<>();
        for (ItemStack stack : stacks) {
            dropped.add(world.dropItem(block.getLocation(), stack));
        }
        BlockState state = block.getState();
        state.setBlockData(block.getBlockData()); // MockBukkit's snapshot may lose the age of a crop
        return new BlockDropItemEvent(block, state, player, dropped);
    }

    /** What the drop event ends with, one entry per stack, like "RAW_IRON x2". */
    static List<String> result(BlockDropItemEvent event) {
        List<String> out = new ArrayList<>();
        for (Item item : event.getItems()) {
            out.add(item.getItemStack().getType() + " x" + item.getItemStack().getAmount());
        }
        return out;
    }
}
