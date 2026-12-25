package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.gameplay.crafting.CraftingListener;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * The curse locks (docs/cursed-runes/lock.md). A bare plugin, so the only lock listening is the test's own, with
 * clocks the test moves.
 */
class CurseLockTest {

    private static final long LOCK = 36_000;

    private ServerMock server;
    private Plugin plugin;
    private PlayerStorage storage;
    private ItemRegistry items;
    private RuneRegistry runes;
    private JobProgress progress;
    private LoadoutGuards guards;
    private ToolLoadout tools;
    private PlayerLoadout playerLoadout;
    private CurseLock lock;
    private PlayerMock player;
    private Rune cursed;
    private Rune normal;

    private long fullTime = 100_000;
    private long gameTime = 500_000;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        storage = new PdcPlayerStorage(plugin);
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        progress = new JobProgress(storage, new LevelCurve(50, 1.3), new LevelCurve(200, 1.3));
        guards = new LoadoutGuards();
        tools = new ToolLoadout(plugin, items, runes, null, guards);
        playerLoadout = new PlayerLoadout(
                storage, runes, new PlayerCapacity(RuneConfig.defaults()), progress, guards);
        lock = newLock();
        guards.register(lock);
        server.getPluginManager().registerEvents(lock, plugin);

        cursed = rune("real_cursed", Rarity.CURSED);
        normal = rune("plain", Rarity.COMMON);
        items.register(RuneItem.tool("rare_pick", Rarity.RARE, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT));
        items.register(RuneItem.tool("common_pick", Rarity.COMMON, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT));
        items.register(RuneItem.tool("rare_shovel", Rarity.RARE, ToolKind.SHOVEL, "test_rune", ToolSpec.DEFAULT));
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private CurseLock newLock() {
        return new CurseLock(plugin, storage, () -> new CurseLock.Time(fullTime, gameTime), LOCK);
    }

    private Rune rune(String id, Rarity rarity) {
        return runes.register(new Rune(
                new RuneItem(id, rarity, Material.PAPER, "test_rune"),
                Effect.named(id).with(1, 1, 2),
                Set.of(Fit.PLAYER, Fit.PICKAXE)));
    }

    private ItemStack pick(String id) {
        return items.create(items.get(id), 1);
    }

    /** Both clocks run, as when the server plays. */
    private void play(long ticks) {
        fullTime += ticks;
        gameTime += ticks;
    }

    private ItemStack lockedPick() {
        ItemStack pick = pick("rare_pick");
        assertEquals(ToolLoadout.Result.INSTALLED, tools.install(pick, cursed, 1));
        return pick;
    }

    @Test
    void removingIsRefusedBeforeTheEndAndAllowedAfter() {
        ItemStack pick = lockedPick();

        play(LOCK - 1);
        LoadoutRemoval refused = tools.tryUninstall(pick, 1);
        assertEquals(CurseLock.message(1), refused.refusal().orElseThrow());
        assertEquals(1, tools.installed(pick).size());

        play(1);
        assertTrue(tools.tryUninstall(pick, 1).removed().isPresent());
        assertTrue(tools.installed(pick).isEmpty());
    }

    @Test
    void aPlayerRuneIsLockedToo() {
        UUID id = player.getUniqueId();
        // Room for a Cursed Rune (Capacity Cost 2)
        progress.setJobLevel(id, Job.builder("mining").build(), 50);
        assertEquals(ToolLoadout.Result.INSTALLED, playerLoadout.install(id, cursed, 1));

        assertTrue(playerLoadout.tryUninstall(id, 1).refusal().isPresent());
        assertTrue(playerLoadout.refusal(id, 1).isPresent());

        play(LOCK);
        assertTrue(playerLoadout.tryUninstall(id, 1).removed().isPresent());
    }

    @Test
    void aNormalRuneIsNeverLocked() {
        ItemStack pick = pick("rare_pick");
        tools.install(pick, normal, 1);

        assertTrue(tools.refusal(pick, 1).isEmpty());
        assertTrue(tools.uninstall(pick, 1).isPresent());
    }

    @Test
    void sleepingShortensTheLock() {
        ItemStack pick = lockedPick();

        fullTime += 12_000; // the night is skipped: only the full time jumps
        assertEquals(LOCK - 12_000, lock.ticksLeft(pick, cursed));
    }

    @Test
    void aStoppedClockNeverLocksForLonger() {
        ItemStack pick = lockedPick();

        gameTime += LOCK;
        assertEquals(0, lock.ticksLeft(pick, cursed));
    }

    @Test
    void aTurnedBackClockNeverLocksForLonger() {
        ItemStack pick = lockedPick();

        fullTime = 0;
        assertEquals(LOCK, lock.ticksLeft(pick, cursed));
        gameTime += LOCK;
        assertEquals(0, lock.ticksLeft(pick, cursed));
    }

    @Test
    void theLockSurvivesARestart() {
        ItemStack pick = lockedPick();
        UUID id = player.getUniqueId();
        progress.setJobLevel(id, Job.builder("mining").build(), 50);
        playerLoadout.install(id, cursed, 1);
        play(1_000);

        CurseLock restarted = newLock(); // nothing in memory: only what was saved
        assertEquals(LOCK - 1_000, restarted.ticksLeft(pick.clone(), cursed));
        assertEquals(LOCK - 1_000, restarted.ticksLeft(id, cursed));
    }

    @Test
    void anUpgradeKeepsTheRuneAndItsLock() {
        ItemStack old = lockedPick();
        play(1_000);
        ItemStack result = pick("common_pick");

        ToolLoadout.Upgrade upgrade = tools.upgrade(result, List.of(old));

        assertTrue(upgrade.refusal().isEmpty());
        assertTrue(upgrade.overflow().isEmpty());
        assertEquals(LOCK - 1_000, lock.ticksLeft(result, cursed));
    }

    @Test
    void anUpgradeGivesBackTheFreeRuneBeforeTheLockedOne() {
        ItemStack old = pick("rare_pick");
        tools.install(old, normal, 1);
        tools.install(old, cursed, 1);
        ItemStack result = pick("common_pick"); // 1 slot

        ToolLoadout.Upgrade upgrade = tools.upgrade(result, List.of(old));

        assertTrue(upgrade.refusal().isEmpty());
        assertEquals(List.of(new ToolLoadout.Installed(normal, 1)), upgrade.overflow());
        assertEquals(List.of(new ToolLoadout.Installed(cursed, 1)), tools.installed(result));
    }

    @Test
    void anUpgradeThatCannotHoldALockedRuneIsRefused() {
        ItemStack old = lockedPick();
        ItemStack shovel = pick("rare_shovel");

        assertTrue(tools.upgrade(shovel, List.of(old)).refusal().isPresent());

        play(LOCK); // free again: it goes back to the inventory like any Rune
        ToolLoadout.Upgrade upgrade = tools.upgrade(shovel, List.of(old));
        assertTrue(upgrade.refusal().isEmpty());
        assertEquals(1, upgrade.overflow().size());
    }

    @Test
    void theRefusedCraftIsCancelledAndGivesNoRune() {
        Job mining = Job.builder("mining").build();
        RecipeBook book = new RecipeBook(plugin, items, progress);
        book.register(new CraftingRecipe(
                "to_shovel", mining, 1, "rare_shovel", 1, List.of("P"), Map.of('P', Ingredient.rune("rare_pick"))));
        server.getPluginManager().registerEvents(new CraftingListener(book, items, tools, runes), plugin);

        ItemStack old = lockedPick();
        CraftItemEvent event = new CraftItemEvent(
                new ShapelessRecipe(book.key("to_shovel"), pick("rare_shovel")),
                workbench(new ItemStack[] {old, null, null, null, null, null, null, null, null}),
                InventoryType.SlotType.RESULT,
                0,
                ClickType.LEFT,
                InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);

        assertTrue(event.isCancelled());
        assertFalse(player.getInventory().contains(Material.PAPER));
        assertEquals(1, tools.installed(old).size());
    }

    /** A crafting table holding {@code matrix}: MockBukkit has no {@code openWorkbench}, so the test would skip. */
    private InventoryView workbench(ItemStack[] matrix) {
        CraftingInventory inventory = stub(CraftingInventory.class, Map.of("getMatrix", matrix));
        return stub(InventoryView.class, Map.of(
                "getTopInventory", inventory, "getInventory", inventory, "getPlayer", player, "convertSlot", 0));
    }

    /** A {@code type} that only answers the methods named in {@code answers}. */
    private static <T> T stub(Class<T> type, Map<String, Object> answers) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> {
                    Object answer = answers.get(method.getName());
                    if (answer == null) {
                        throw new AssertionError("not stubbed: " + method.getName());
                    }
                    return answer;
                }));
    }

    @Test
    void theTimeLeftIsShownInMinutesThenSeconds() {
        assertEquals("rune.curse_lock.minutes", key(LOCK));
        assertEquals("rune.curse_lock.minutes", key(1_200));
        assertEquals("rune.curse_lock.seconds", key(1_199));
    }

    private static String key(long ticks) {
        return ((net.kyori.adventure.text.TranslatableComponent) CurseLock.message(ticks)).key();
    }
}
