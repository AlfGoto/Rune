package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.foundations.input.DoubleTapEvent;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.playerrunes.DashRune;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.gameplay.structureloot.StructureLoot;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Icarus (docs/jobs/agility.md), with the shipped numbers. */
class IcarusTest {

    private static final String END_CITY = "minecraft:chests/end_city_treasure";

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private ActiveEffects effects;
    private ToolLoadout toolLoadout;
    private RuneRegistry runes;
    private final List<EffectUsedEvent> used = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
        items = plugin.context().get(ItemRegistry.class);
        effects = plugin.context().get(ActiveEffects.class);
        toolLoadout = plugin.context().get(ToolLoadout.class);
        runes = plugin.context().get(RuneRegistry.class);
        // A high Account Level so Capacity does not get in the way.
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onUsed(EffectUsedEvent event) {
                used.add(event);
            }
        }, plugin);
        player.setOnGround(true);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack gear(String id) {
        return items.create(items.get(id), 1);
    }

    private void wear(String id) {
        player.getInventory().setChestplate(gear(id));
        effects.refresh(player);
    }

    private void doubleTap() {
        server.getPluginManager().callEvent(new DoubleTapEvent(player, Direction.FORWARD, false));
    }

    private double cooldown() {
        return plugin.context().get(CooldownService.class).remaining(player.getUniqueId(), "dash");
    }

    private boolean fallIsCancelled() {
        EntityDamageEvent event = new EntityDamageEvent(
                player, EntityDamageEvent.DamageCause.FALL, DamageSource.builder(DamageType.FALL).build(), 8);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    @Test
    void isALegendaryChestplateThatGlides() {
        assertEquals(Rarity.LEGENDARY, items.get("icarus").rarity());
        assertTrue(gear("icarus").hasData(DataComponentTypes.GLIDER));
        wear("icarus");
        assertTrue(effects.total(player, "elytra") > 0);
    }

    @Test
    void takesNoFallDamage() {
        assertFalse(fallIsCancelled());
        wear("icarus");
        assertTrue(fallIsCancelled());
    }

    @Test
    void dashesAsARankFiveDash() {
        wear("icarus");
        doubleTap();
        assertEquals(1, used.size());
        assertEquals(10, used.get(0).radius(), 1e-9);
        assertEquals(4, cooldown(), 0.1);
        // The gliding boost of Rank 5: +80%.
        DashRune.Settings settings = DashRune.Settings.from(plugin.context().config());
        assertEquals(1.8, settings.boost(effects.sources(player)), 1e-9);
    }

    @Test
    void aDashRuneAddsItsBlocksToTheSameDash() {
        assertEquals(
                Result.INSTALLED,
                plugin.context().get(PlayerLoadout.class).install(player.getUniqueId(), runes.get("dash"), 3));
        wear("icarus");
        doubleTap();
        doubleTap();
        assertEquals(1, used.size(), "one dash only");
        assertEquals(16, used.get(0).radius(), 1e-9);
        assertEquals(4, cooldown(), 0.1);
    }

    @Test
    void theBlueprintOnlyComesAtAgilityTwentyFive() {
        StructureLoot loot = plugin.context().get(StructureLoot.class);
        Blueprints blueprints = plugin.context().get(Blueprints.class);
        JobProgress progress = plugin.context().get(JobProgress.class);
        Job agility = plugin.context().get(JobRegistry.class).registry().get("agility");
        // Every chance succeeds.
        RandomGenerator lucky = () -> 0L;
        progress.setJobLevel(player.getUniqueId(), agility, 24);
        assertTrue(loot.roll(player.getUniqueId(), END_CITY, lucky).isEmpty());
        progress.setJobLevel(player.getUniqueId(), agility, 25);
        var results = loot.roll(player.getUniqueId(), END_CITY, lucky);
        assertEquals(1, results.size());
        assertEquals("icarus", blueprints.idOf(results.get(0).stack()).orElseThrow());
        var entry = plugin.context().config().structureLoot().entries().stream()
                .filter(e -> e.id().equals("icarus"))
                .toList();
        assertEquals(1, entry.size());
        assertEquals(0.01, entry.get(0).chance(), 1e-9);
    }

    @Test
    void isABlueprintUpgradeOfTheLegendaryGaleTunic() {
        CraftingRecipe recipe = plugin.context().get(RecipeBook.class).find("icarus").orElseThrow();
        assertTrue(recipe.blueprint());
        assertEquals("gale_legendary_chestplate", recipe.ingredients().get('T').itemId());
        assertEquals("legendary_core", recipe.ingredients().get('C').itemId());
        assertEquals(List.of(" E ", "NTN", " C "), recipe.shape());
    }

    @Test
    void theUpgradeKeepsTheRunes() {
        ItemStack tunic = gear("gale_legendary_chestplate");
        assertEquals(Result.INSTALLED, toolLoadout.install(tunic, runes.get("elytra"), 1));
        assertEquals(Result.INSTALLED, toolLoadout.install(tunic, runes.get("take_off"), 1));
        ItemStack icarus = gear("icarus");
        assertTrue(toolLoadout.inherit(icarus, List.of(tunic)).isEmpty());
        assertEquals(toolLoadout.installed(tunic), toolLoadout.installed(icarus));
        // The Elytra Rune does nothing more: it can be taken out, and Icarus still glides.
        toolLoadout.uninstall(icarus, 1);
        assertTrue(icarus.hasData(DataComponentTypes.GLIDER));
    }

    @Test
    void leavesFeathersOnlyWhileGliding() {
        wear("icarus");
        server.getScheduler().performTicks(IcarusModule.LOOK_PERIOD_TICKS * 2L);
        assertTrue(used.isEmpty());
        player.setGliding(true);
        server.getScheduler().performTicks(IcarusModule.LOOK_PERIOD_TICKS);
        assertEquals(IcarusModule.FLIGHT_LOOK, used.get(0).effectId());
        used.clear();
        wear("gale_legendary_chestplate");
        server.getScheduler().performTicks(IcarusModule.LOOK_PERIOD_TICKS * 2L);
        assertTrue(used.isEmpty());
    }
}
