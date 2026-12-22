package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.playerrunes.AegisRune;
import com.alfgoto.rune.gameplay.playerrunes.AttributeRunes;
import com.alfgoto.rune.gameplay.playerrunes.DoubleJump;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The one-copy-per-Loadout rule and the general Player Runes (docs/player-runes.md). */
class PlayerRunesTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private RuneRegistry runes;
    private PlayerLoadout playerLoadout;
    private ToolLoadout toolLoadout;
    private ActiveEffects effects;
    private AttributeRunes attributes;
    private int pieces;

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

            // Not in MockBukkit: full blocks only (Double Jump looks under the feet).
            @Override
            public boolean hasCollisionsIn(BoundingBox box) {
                for (int x = floor(box.getMinX()); x <= floor(box.getMaxX()); x++) {
                    for (int y = floor(box.getMinY()); y <= floor(box.getMaxY() - 1e-7); y++) {
                        for (int z = floor(box.getMinZ()); z <= floor(box.getMaxZ()); z++) {
                            if (getBlockAt(x, y, z).getType().isSolid()) {
                                return true;
                            }
                        }
                    }
                }
                return false;
            }

            private int floor(double value) {
                return (int) Math.floor(value);
            }
        });
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        playerLoadout = plugin.context().get(PlayerLoadout.class);
        toolLoadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(ActiveEffects.class);
        attributes = new AttributeRunes(plugin, plugin.context().get(ActiveEffects.class));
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
        installOk("vitality", 1);
        installOk("aegis", 1);
    }

    @Test
    void theToolLoadoutRefusesASecondCopyButTakesVariants() {
        ItemStack chestplate = armor(ArmorKind.CHESTPLATE);
        assertEquals(Result.INSTALLED, toolLoadout.install(chestplate, rune("fire_protection"), 1));
        assertEquals(Result.ALREADY_INSTALLED, toolLoadout.install(chestplate, rune("fire_protection"), 2));
        assertEquals(Result.INSTALLED, toolLoadout.install(chestplate, rune("blast_protection"), 1));
        assertEquals(2, toolLoadout.installed(chestplate).size());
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
        toolLoadout.install(a, rune("efficiency"), 1);
        toolLoadout.install(b, rune("efficiency"), 2);
        var overflow = toolLoadout.inherit(result, List.of(a, b));
        assertEquals(1, toolLoadout.installed(result).size());
        assertEquals(1, overflow.size());
        assertEquals(2, overflow.get(0).rank());
    }

    @Test
    void thePlayerRunesNeverGoInArmor() {
        for (String id : List.of(
                "vitality",
                "aegis",
                "swiftness",
                "growth",
                "shrink",
                "double_jump")) {
            for (ArmorKind kind : ArmorKind.values()) {
                ItemStack piece = armor(kind);
                assertEquals(Result.DOES_NOT_FIT, toolLoadout.install(piece, rune(id), 1), id);
                assertFalse(toolLoadout.fits(piece, rune(id)), id);
                assertEquals(0, toolLoadout.installed(piece).size());
            }
            installOk(id, 1); // the player still takes them
            playerLoadout.uninstall(player.getUniqueId(), 1);
        }
    }

    // --- registration ---

    @Test
    void theRunesAreRegisteredWithTheIssueValues() {
        assertEquals(Rarity.RARE, rune("vitality").rarity());
        assertEquals(10, rune("vitality").effect().valueAt(5));
        assertEquals(5, rune("vitality").maxRank().getAsInt());
        for (String id : new String[] {"fire_protection", "blast_protection", "projectile_protection"}) {
            assertEquals(Rarity.UNCOMMON, rune(id).rarity());
            assertEquals(40, rune(id).effect().valueAt(5));
        }
        assertEquals(Rarity.RARE, rune("feather_falling").rarity());
        assertEquals(40, rune("feather_falling").effect().valueAt(5));
        assertEquals(25, rune("swiftness").effect().valueAt(5));
        assertEquals(Rarity.EPIC, rune("double_jump").rarity());
        assertEquals(1, rune("double_jump").effect().valueAt(1));
        assertEquals(3, rune("double_jump").effect().valueAt(3));
        assertTrue(rune("double_jump").maxRank().isEmpty());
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

    // --- Growth and Shrink ---

    /** The size as a scale (1 = normal). MockBukkit has no SCALE attribute (a real server does): the modifier is checked. */
    private double scale() {
        return 1 + attributes.scaleModifier(player);
    }

    @Test
    void growthAloneMakesThePlayerBigger() {
        assertEquals(Rarity.COMMON, rune("growth").rarity());
        installOk("growth", 3); // +30%
        attributes.apply(player);
        assertEquals(1.3, scale(), 1e-9);
    }

    @Test
    void shrinkAloneMakesThePlayerSmaller() {
        assertEquals(Rarity.COMMON, rune("shrink").rarity());
        installOk("shrink", 5); // -50%
        attributes.apply(player);
        assertEquals(0.5, scale(), 1e-9);
    }

    @Test
    void growthAndShrinkTogetherAddUp() {
        installOk("growth", 3); // +30%
        installOk("shrink", 5); // -50%, so -20% in all
        attributes.apply(player);
        assertEquals(0.8, scale(), 1e-9);
    }

    @Test
    void theScaleStaysBetweenTenPercentAndSixteen() {
        // Growth 150 (+1500%) costs 150 Capacity and a player has 40 at most, so the clamp is tested on its own.
        assertEquals(-0.9, AttributeRunes.clampScale(-2), 1e-9);
        assertEquals(-0.9, AttributeRunes.clampScale(-0.9), 1e-9);
        assertEquals(0.3, AttributeRunes.clampScale(0.3), 1e-9);
        assertEquals(15, AttributeRunes.clampScale(15), 1e-9); // scale 16
        assertEquals(15, AttributeRunes.clampScale(40), 1e-9);
        assertEquals(15, rune("growth").effect().valueAt(150) / 100, 1e-9);
    }

    @Test
    void shrinkAtItsMaxRankGivesTenPercentSize() {
        installOk("shrink", 9); // -90%
        installOk("growth", 1); // +10%: -80%
        attributes.apply(player);
        assertEquals(0.2, scale(), 1e-9);
        playerLoadout.uninstall(player.getUniqueId(), 2); // Growth out
        attributes.apply(player);
        assertEquals(0.1, scale(), 1e-9);
    }

    @Test
    void removingTheRuneRemovesTheScaleModifier() {
        installOk("growth", 4); // +40%
        attributes.apply(player);
        assertEquals(1.4, scale(), 1e-9);
        playerLoadout.uninstall(player.getUniqueId(), 1);
        attributes.apply(player);
        assertEquals(1, scale(), 1e-9);
    }

    // --- Aegis ---

    private AegisRune aegis() {
        // MockBukkit has no MAX_ABSORPTION attribute (a real server has it, base 0): the modifier is checked in game.
        return new AegisRune(plugin, effects, new AegisRune.Settings(2, 2, 10, -1, 4));
    }

    @Test
    void aegisIsRegisteredWithTheIssueValues() {
        assertEquals(Rarity.RARE, rune("aegis").rarity());
        assertEquals(7, rune("aegis").maxRank().getAsInt());
        assertEquals(14, rune("aegis").effect().valueAt(7)); // 7 hearts
        assertTrue(rune("aegis").job().isEmpty()); // general: in the Rune Cache pool
        AegisRune.Settings settings = new AegisRune.Settings(2, 2, 10, -1, 4);
        assertEquals(10, settings.delaySeconds(1));
        assertEquals(4, settings.delaySeconds(7));
        assertEquals(4, settings.delaySeconds(12)); // never below the minimum
        assertEquals(7, settings.rankOf(14));
    }

    @Test
    void aegisRankOneGivesOneHeartAfterTenSecondsAndNeverASecond() {
        installOk("aegis", 1);
        AegisRune aegis = aegis();
        aegis.tick(player, 0);
        assertEquals(0, player.getAbsorptionAmount());

        aegis.tick(player, 199);
        assertEquals(0, player.getAbsorptionAmount());
        aegis.tick(player, 1); // 10 s
        assertEquals(2, player.getAbsorptionAmount());
        aegis.tick(player, 20 * 60); // a minute later: still the max
        assertEquals(2, player.getAbsorptionAmount());
    }

    @Test
    void aegisRankSevenRefillsOneHeartEveryFourSecondsUpToSeven() {
        installOk("aegis", 7);
        AegisRune aegis = aegis();
        aegis.tick(player, 0);
        for (int heart = 1; heart <= 7; heart++) {
            aegis.tick(player, 79);
            assertEquals((heart - 1) * 2, player.getAbsorptionAmount(), "before heart " + heart);
            aegis.tick(player, 1); // 4 s
            assertEquals(heart * 2, player.getAbsorptionAmount(), "heart " + heart);
        }
        aegis.tick(player, 400);
        assertEquals(14, player.getAbsorptionAmount());
    }

    @Test
    void aegisTimerKeepsRunningWhenTheHeartsAreTaken() {
        installOk("aegis", 7);
        AegisRune aegis = aegis();
        aegis.tick(player, 0);
        aegis.tick(player, 160);
        assertEquals(4, player.getAbsorptionAmount());
        player.setAbsorptionAmount(0); // hit
        aegis.tick(player, 80);
        assertEquals(2, player.getAbsorptionAmount());
    }

    @Test
    void aegisLeavesAbsorptionAboveItsMaxAlone() {
        installOk("aegis", 1); // max 1 heart
        AegisRune aegis = aegis();
        aegis.tick(player, 0);
        player.setAbsorptionAmount(4); // golden apple
        aegis.tick(player, 200);
        assertEquals(4, player.getAbsorptionAmount());
    }

    @Test
    void uninstallingAegisRemovesTheModifierAndItsAbsorption() {
        installOk("aegis", 3);
        AegisRune aegis = aegis();
        aegis.tick(player, 0);
        aegis.tick(player, 160);
        assertEquals(2, player.getAbsorptionAmount());

        playerLoadout.uninstall(player.getUniqueId(), 1);
        aegis.tick(player, 20);
        assertEquals(0, player.getAbsorptionAmount());
    }

    // --- Protections ---

    @Test
    void theProtectionsFitArmorNotThePlayer() {
        for (String id : List.of("fire_protection", "blast_protection", "projectile_protection", "feather_falling")) {
            assertEquals(Result.DOES_NOT_FIT, playerLoadout.install(player.getUniqueId(), rune(id), 1), id);
            for (ArmorKind kind : ArmorKind.values()) {
                boolean fits = !id.equals("feather_falling") || kind == ArmorKind.BOOTS;
                assertEquals(fits, toolLoadout.fits(armor(kind), rune(id)), id + " " + kind);
            }
        }
    }

    // --- Double Jump ---

    private DoubleJump doubleJump() {
        return new DoubleJump(effects, 0.5, 0.15);
    }

    private record Keys(boolean isJump) implements Input {
        @Override
        public boolean isForward() {
            return false;
        }

        @Override
        public boolean isBackward() {
            return false;
        }

        @Override
        public boolean isLeft() {
            return false;
        }

        @Override
        public boolean isRight() {
            return false;
        }

        @Override
        public boolean isSneak() {
            return false;
        }

        @Override
        public boolean isSprint() {
            return false;
        }
    }

    /** Presses then releases jump in the air; true if the player was pushed up. */
    private boolean press(DoubleJump jump) {
        player.setVelocity(new Vector(0, -0.5, 0));
        jump.onInput(new PlayerInputEvent(player, new Keys(true)));
        jump.onInput(new PlayerInputEvent(player, new Keys(false)));
        return player.getVelocity().getY() == 0.5;
    }

    @Test
    void rankNGivesNJumpsAndLandingResetsThem() {
        player.setGameMode(GameMode.SURVIVAL);
        player.getLocation().getBlock().getRelative(0, -1, 0).setType(Material.STONE);
        for (int rank = 1; rank <= 3; rank++) {
            installOk("double_jump", rank);
            DoubleJump jump = doubleJump();
            player.setFallDistance(5);
            for (int i = 0; i < rank; i++) {
                assertTrue(press(jump), "Rank " + rank + ", jump " + (i + 1));
            }
            assertEquals(0, player.getFallDistance());
            assertFalse(press(jump), "Rank " + rank + " has no jump left");
            assertFalse(player.getAllowFlight());

            // Landing (after the short delay) gives the jumps back.
            player.setTicksLived(player.getTicksLived() + 20);
            jump.tick(player, true);
            assertTrue(press(jump));
            playerLoadout.uninstall(player.getUniqueId(), 1);
        }
    }

    @Test
    void sayingOnGroundInTheAirGivesNoJumpBack() {
        player.setGameMode(GameMode.SURVIVAL);
        installOk("double_jump", 1);
        DoubleJump jump = doubleJump();
        Location ground = player.getLocation().toBlockLocation().add(0.5, 0, 0.5);
        ground.getBlock().getRelative(0, -1, 0).setType(Material.STONE);
        assertTrue(press(jump));

        // A hacked client: "on ground" high in the air.
        player.teleport(ground.clone().add(0, 30, 0));
        player.setTicksLived(player.getTicksLived() + 20);
        jump.tick(player, true);
        assertFalse(press(jump));

        player.teleport(ground);
        jump.tick(player, true);
        assertTrue(press(jump));
    }

    @Test
    void aPressThatStartsOnTheGroundMustBeReleasedBeforeAnAirJump() {
        player.setGameMode(GameMode.SURVIVAL);
        installOk("double_jump", 1);
        DoubleJump jump = doubleJump();
        player.setOnGround(true);
        jump.onInput(new PlayerInputEvent(player, new Keys(true))); // the normal jump
        player.setOnGround(false);
        player.setVelocity(new Vector(0, -0.5, 0));
        jump.onInput(new PlayerInputEvent(player, new Keys(true))); // still held, now in the air
        assertEquals(-0.5, player.getVelocity().getY(), 1e-9);

        jump.onInput(new PlayerInputEvent(player, new Keys(false)));
        assertTrue(press(jump));
    }

    @Test
    void aHeldJumpKeyIsOneJump() {
        player.setGameMode(GameMode.SURVIVAL);
        installOk("double_jump", 2);
        DoubleJump jump = doubleJump();
        jump.onInput(new PlayerInputEvent(player, new Keys(true)));
        player.setVelocity(new Vector(0, -0.5, 0));
        jump.onInput(new PlayerInputEvent(player, new Keys(true))); // another key changes, jump still held
        assertEquals(-0.5, player.getVelocity().getY(), 1e-9);
    }

    @Test
    void theWingsOpenOnlyWhenNoJumpIsLeft() {
        player.setGameMode(GameMode.SURVIVAL);
        installOk("double_jump", 1);
        DoubleJump jump = doubleJump();

        EntityToggleGlideEvent early = new EntityToggleGlideEvent(player, true);
        jump.onGlide(early);
        assertTrue(early.isCancelled());

        assertTrue(press(jump));
        player.setTicksLived(player.getTicksLived() + 5);
        EntityToggleGlideEvent late = new EntityToggleGlideEvent(player, true);
        jump.onGlide(late);
        assertFalse(late.isCancelled());
    }

    @Test
    void theFlyingKickIsCancelledOnlyRightAfterAJump() {
        player.setGameMode(GameMode.SURVIVAL);
        installOk("double_jump", 1);
        DoubleJump jump = doubleJump();
        assertFalse(flyingKickCancelled(jump), "no jump used");

        assertTrue(press(jump));
        player.setTicksLived(player.getTicksLived() + 20);
        assertTrue(flyingKickCancelled(jump));
        player.setTicksLived(player.getTicksLived() + 1);
        assertFalse(flyingKickCancelled(jump), "floating long after the jump");
    }

    private boolean flyingKickCancelled(DoubleJump jump) {
        PlayerKickEvent event = new PlayerKickEvent(player, net.kyori.adventure.text.Component.empty(),
                net.kyori.adventure.text.Component.empty(), PlayerKickEvent.Cause.FLYING_PLAYER);
        jump.onKick(event);
        return event.isCancelled();
    }

    @Test
    void doubleJumpIsRefusedByBootsForNow() {
        assertEquals(Result.DOES_NOT_FIT, toolLoadout.install(armor(ArmorKind.BOOTS), rune("double_jump"), 1));
    }

    @Test
    void doubleJumpNeverTouchesCreativeOrOtherFlight() {
        installOk("double_jump", 1);
        DoubleJump jump = doubleJump();

        player.setGameMode(GameMode.CREATIVE);
        assertFalse(press(jump));

        // A Survival player who can already fly for another reason is left alone.
        player.setGameMode(GameMode.SURVIVAL);
        player.setAllowFlight(true);
        assertFalse(press(jump));
        assertTrue(player.getAllowFlight());
    }

    @Test
    void withoutTheRuneThereIsNoJump() {
        player.setGameMode(GameMode.SURVIVAL);
        assertFalse(press(doubleJump()));
    }
}
