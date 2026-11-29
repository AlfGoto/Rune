package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.playerrunes.AttributeRunes;
import com.alfgoto.rune.gameplay.playerrunes.DoubleJump;
import com.alfgoto.rune.gameplay.playerrunes.PlayerEffects;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.playerrunes.Resistances;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The one-copy-per-Loadout rule and the general Player Runes (docs/player-runes.md). */
class PlayerRunesTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private RuneRegistry runes;
    private PlayerLoadout playerLoadout;
    private ToolLoadout toolLoadout;
    private PlayerEffects effects;
    private AttributeRunes attributes;
    private int pieces;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // The player joins before the plugin loads: MockBukkit has no getVirtualHost for the pack join listener.
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        playerLoadout = plugin.context().get(PlayerLoadout.class);
        toolLoadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(PlayerEffects.class);
        attributes = new AttributeRunes(plugin, effects);
        // A high Account Level so Capacity does not get in the way.
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune(String id) {
        return runes.get(id);
    }

    private int install(String id, int rank) {
        return playerLoadout.install(player.getUniqueId(), rune(id), rank).ordinal();
    }

    private void installOk(String id, int rank) {
        assertEquals(Result.INSTALLED, playerLoadout.install(player.getUniqueId(), rune(id), rank));
    }

    private ItemStack armor(ArmorKind kind) {
        return items.create(
                items.register(RuneItem.armor("pr_armor_" + pieces++, Rarity.LEGENDARY, "test_rune", ArmorSpec.of(kind))),
                1);
    }

    // --- one copy per Loadout ---

    @Test
    void thePlayerLoadoutRefusesASecondCopyWhateverTheRank() {
        installOk("swiftness", 1);
        assertEquals(Result.ALREADY_INSTALLED, playerLoadout.install(player.getUniqueId(), rune("swiftness"), 1));
        assertEquals(Result.ALREADY_INSTALLED, playerLoadout.install(player.getUniqueId(), rune("swiftness"), 3));
        assertEquals(1, playerLoadout.installed(player.getUniqueId()).size());
        // Another Rune (a variant has its own id) is fine.
        installOk("resistance_fire", 1);
        installOk("resistance_blast", 1);
    }

    @Test
    void theToolLoadoutRefusesASecondCopyButTakesVariants() {
        ItemStack pick = items.create(
                items.register(RuneItem.tool("pr_pick", Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        assertEquals(Result.INSTALLED, toolLoadout.install(pick, rune("specialist_iron"), 1));
        assertEquals(Result.ALREADY_INSTALLED, toolLoadout.install(pick, rune("specialist_iron"), 2));
        assertEquals(Result.INSTALLED, toolLoadout.install(pick, rune("specialist_coal"), 1));
        assertEquals(2, toolLoadout.installed(pick).size());
    }

    @Test
    void aSecondCopyDuringAnUpgradeGoesBackToTheOverflow() {
        ItemStack a = items.create(
                items.register(RuneItem.tool("pr_a", Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        ItemStack b = items.create(
                items.register(RuneItem.tool("pr_b", Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        ItemStack result = items.create(
                items.register(RuneItem.tool("pr_c", Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        toolLoadout.install(a, rune("haste"), 1);
        toolLoadout.install(b, rune("haste"), 2);
        var overflow = toolLoadout.inherit(result, java.util.List.of(a, b));
        assertEquals(1, toolLoadout.installed(result).size());
        assertEquals(1, overflow.size());
        assertEquals(2, overflow.get(0).rank());
    }

    @Test
    void theSevenRunesArePlayerOnlyAndRuneArmorRefusesThem() {
        for (String id : java.util.List.of(
                "vitality",
                "resistance_fire",
                "resistance_blast",
                "resistance_projectile",
                "resistance_fall",
                "swiftness",
                "double_jump")) {
            assertTrue(rune(id).isPlayerOnly(), id);
            for (ArmorKind kind : ArmorKind.values()) {
                ItemStack piece = armor(kind);
                assertEquals(Result.PLAYER_ONLY, toolLoadout.install(piece, rune(id), 1), id);
                assertFalse(toolLoadout.fits(piece, rune(id)), id);
                assertEquals(0, toolLoadout.installed(piece).size());
            }
            installOk(id, 1); // the player still takes them
            playerLoadout.uninstall(player.getUniqueId(), 1);
        }
    }

    @Test
    void otherPlayerRunesStillGoInArmor() {
        // test_rune fits the player (like the Sanctuary Runes) and is not player-only.
        assertFalse(rune("test_rune").isPlayerOnly());
        assertEquals(Result.INSTALLED, toolLoadout.install(armor(ArmorKind.HELMET), rune("test_rune"), 1));
    }

    @Test
    void theLangFilesTranslateThePlayerOnlyMessages() throws Exception {
        for (String lang : new String[] {"en_us", "fr_fr"}) {
            for (String file : new String[] {"loadout.json", "menu.json"}) {
                try (var in = getClass().getResourceAsStream("/lang/" + lang + "/" + file)) {
                    String text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    assertTrue(
                            text.contains(file.equals("menu.json") ? "rune.menu.player_only" : "rune.command.install.player_only"),
                            lang + "/" + file);
                }
            }
        }
    }

    // --- registration ---

    @Test
    void theRunesAreRegisteredWithTheIssueValues() {
        assertEquals(Rarity.RARE, rune("vitality").rarity());
        assertEquals(10, rune("vitality").effect().valueAt(5));
        assertEquals(5, rune("vitality").maxRank().getAsInt());
        for (String id : new String[] {"resistance_fire", "resistance_blast", "resistance_projectile", "resistance_fall"}) {
            assertEquals(Rarity.UNCOMMON, rune(id).rarity());
            assertEquals(40, rune(id).effect().valueAt(5));
        }
        assertEquals(25, rune("swiftness").effect().valueAt(5));
        assertEquals(Rarity.EPIC, rune("double_jump").rarity());
        assertEquals(1, rune("double_jump").effect().valueAt(1));
        assertEquals(1, rune("double_jump").maxRank().getAsInt());
        assertTrue(rune("double_jump").job().isEmpty()); // general: in the Rune Cache pool
        assertFalse(rune("vitality").isTest());
    }

    // --- Vitality and Swiftness ---

    @Test
    void vitalityRaisesMaxHealthAndRemovingItClampsHealth() {
        assertEquals(20, player.getAttribute(Attribute.MAX_HEALTH).getValue());
        installOk("vitality", 2); // +4 HP
        attributes.apply(player);
        assertEquals(24, player.getAttribute(Attribute.MAX_HEALTH).getValue());
        player.setHealth(24);

        playerLoadout.uninstall(player.getUniqueId(), 1);
        attributes.apply(player);
        assertEquals(20, player.getAttribute(Attribute.MAX_HEALTH).getValue());
        assertEquals(20, player.getHealth());
    }

    @Test
    void swiftnessAddsAMovementModifierWithItsOwnKeyAndRemovesIt() {
        double base = player.getAttribute(Attribute.MOVEMENT_SPEED).getValue();
        installOk("swiftness", 2); // +10%
        attributes.apply(player);
        assertEquals(base * 1.10, player.getAttribute(Attribute.MOVEMENT_SPEED).getValue(), 1e-9);

        playerLoadout.uninstall(player.getUniqueId(), 1);
        attributes.apply(player);
        assertEquals(base, player.getAttribute(Attribute.MOVEMENT_SPEED).getValue(), 1e-9);
    }

    // --- Resistances ---

    private double damageAfter(DamageCause cause) {
        EntityDamageEvent event = new EntityDamageEvent(player, cause, 10.0);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    @Test
    void eachResistanceReducesOnlyItsCauses() {
        installOk("resistance_fire", 5); // 40%
        assertEquals(6.0, damageAfter(DamageCause.FIRE), 1e-9);
        assertEquals(6.0, damageAfter(DamageCause.FIRE_TICK), 1e-9);
        assertEquals(6.0, damageAfter(DamageCause.LAVA), 1e-9);
        assertEquals(6.0, damageAfter(DamageCause.HOT_FLOOR), 1e-9);
        assertEquals(10.0, damageAfter(DamageCause.FALL), 1e-9);
        assertEquals(10.0, damageAfter(DamageCause.PROJECTILE), 1e-9);
        assertEquals(10.0, damageAfter(DamageCause.ENTITY_EXPLOSION), 1e-9);

        installOk("resistance_blast", 1); // 8%
        installOk("resistance_projectile", 2); // 16%
        installOk("resistance_fall", 3); // 24%
        assertEquals(9.2, damageAfter(DamageCause.BLOCK_EXPLOSION), 1e-9);
        assertEquals(9.2, damageAfter(DamageCause.ENTITY_EXPLOSION), 1e-9);
        assertEquals(8.4, damageAfter(DamageCause.PROJECTILE), 1e-9);
        assertEquals(7.6, damageAfter(DamageCause.FALL), 1e-9);
        assertEquals(10.0, damageAfter(DamageCause.DROWNING), 1e-9);
    }

    @Test
    void theTotalReductionOfATypeIsClampedTo80Percent() {
        assertEquals(80, Resistances.MAX_PERCENT);
        assertEquals(80, Resistances.clamp(120));
        assertEquals(0, Resistances.clamp(-5));

        // The Runes are player-only, so one copy gives 40% at most today; the clamp guards future sources.
        installOk("resistance_fall", 5); // 40%
        assertEquals(40, effects.total(player, PlayerRuneIds.RESISTANCE_FALL));
        assertEquals(6.0, damageAfter(DamageCause.FALL), 1e-9);
    }

    // --- Double Jump ---

    private DoubleJump doubleJump() {
        return new DoubleJump(plugin, effects, 0.5, 0.15);
    }

    @Test
    void doubleJumpGivesOneJumpInTheAirAndLandingResetsIt() {
        installOk("double_jump", 1);
        player.setGameMode(GameMode.SURVIVAL);
        DoubleJump jump = doubleJump();

        jump.tick(player, true);
        assertTrue(player.getAllowFlight()); // a jump is left

        player.setFallDistance(5);
        PlayerToggleFlightEvent first = new PlayerToggleFlightEvent(player, true);
        jump.onToggleFlight(first);
        assertTrue(first.isCancelled());
        assertEquals(0.5, player.getVelocity().getY(), 1e-9);
        assertEquals(0, player.getFallDistance());
        assertFalse(player.getAllowFlight()); // no jump left

        // In the air: no second jump.
        jump.tick(player, false);
        assertFalse(player.getAllowFlight());

        // Landing (after the short delay) gives the jump back.
        player.setTicksLived(player.getTicksLived() + 20);
        jump.tick(player, true);
        assertTrue(player.getAllowFlight());
    }

    @Test
    void doubleJumpIsRefusedByBootsForNow() {
        assertEquals(Result.PLAYER_ONLY, toolLoadout.install(armor(ArmorKind.BOOTS), rune("double_jump"), 1));
    }

    @Test
    void doubleJumpNeverTouchesCreativeOrOtherFlight() {
        installOk("double_jump", 1);
        DoubleJump jump = doubleJump();

        player.setGameMode(GameMode.CREATIVE);
        player.setAllowFlight(true);
        jump.tick(player, true);
        PlayerToggleFlightEvent event = new PlayerToggleFlightEvent(player, true);
        jump.onToggleFlight(event);
        assertFalse(event.isCancelled());
        assertTrue(player.getAllowFlight());

        // A Survival player who can already fly for another reason is left alone.
        player.setGameMode(GameMode.SURVIVAL);
        player.setAllowFlight(true);
        jump.tick(player, true);
        PlayerToggleFlightEvent other = new PlayerToggleFlightEvent(player, true);
        jump.onToggleFlight(other);
        assertFalse(other.isCancelled());
        assertTrue(player.getAllowFlight());
        assertNotNull(player.getVelocity());
    }

    @Test
    void withoutTheRuneThereIsNoFlight() {
        player.setGameMode(GameMode.SURVIVAL);
        DoubleJump jump = doubleJump();
        jump.tick(player, true);
        assertFalse(player.getAllowFlight());
        assertNull(null);
    }
}
