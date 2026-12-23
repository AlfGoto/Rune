package com.alfgoto.rune.gameplay.playerrunes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** ProtectionListener: damage cut by cause, from armor Runes (D16). */
class ProtectionListenerTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout toolLoadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        toolLoadout = plugin.context().get(ToolLoadout.class);
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private double damageAfter(DamageCause cause) {
        EntityDamageEvent event = new EntityDamageEvent(player, cause, 10.0);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    /** A helmet carrying a test Rune with the Fire Protection effect (10% per Rank). */
    private ItemStack fireHelmet(int rank) {
        Effect<?> effect = Effect.named("fire_protection");
        Rune rune = runes.register(new Rune(
                new RuneItem("test_fire_helm_" + rank, Rarity.COMMON, Material.PAPER, "test_rune"),
                effect.with(10, 10),
                Set.of(Fit.HELMET)));
        ItemStack helmet = items.create(
                items.register(RuneItem.armor("pl_helmet_" + rank, Rarity.RARE, "test_rune", ArmorSpec.of(ArmorKind.HELMET))),
                1);
        assertEquals(Result.INSTALLED, toolLoadout.install(helmet, rune, rank));
        return helmet;
    }

    private static ItemStack withDamage(ItemStack stack, boolean broken) {
        Damageable meta = (Damageable) stack.getItemMeta();
        meta.setDamage(broken ? meta.getMaxDamage() : 0);
        stack.setItemMeta(meta);
        return stack;
    }

    @Test
    void percentForAddsTheProtectionsOfTheCauseAndClamps() {
        List<Stacking.Source> sources =
                List.of(new Stacking.Source("fire_protection", 30), new Stacking.Source("fire_protection", 70));
        assertEquals(Protections.MAX_PERCENT, ProtectionListener.percentFor(sources, DamageCause.FIRE));
        assertEquals(0, ProtectionListener.percentFor(sources, DamageCause.FALL));
        assertEquals(0, ProtectionListener.percentFor(List.of(), DamageCause.FIRE));
    }

    @Test
    void eachProtectionCutsItsOwnCausesOnly() {
        record Case(String effect, Set<DamageCause> causes) {}
        List<Case> cases = List.of(
                new Case(
                        PlayerRuneIds.FIRE_PROTECTION,
                        Set.of(DamageCause.FIRE, DamageCause.FIRE_TICK, DamageCause.LAVA, DamageCause.HOT_FLOOR)),
                new Case(
                        PlayerRuneIds.BLAST_PROTECTION,
                        Set.of(DamageCause.BLOCK_EXPLOSION, DamageCause.ENTITY_EXPLOSION)),
                new Case(PlayerRuneIds.PROJECTILE_PROTECTION, Set.of(DamageCause.PROJECTILE)),
                new Case(PlayerRuneIds.FEATHER_FALLING, Set.of(DamageCause.FALL)));
        for (Case c : cases) {
            List<Stacking.Source> sources = List.of(new Stacking.Source(c.effect(), 25));
            for (Case other : cases) {
                for (DamageCause cause : other.causes()) {
                    assertEquals(
                            other == c ? 25 : 0,
                            ProtectionListener.percentFor(sources, cause),
                            c.effect() + " vs " + cause);
                }
            }
            assertEquals(0, ProtectionListener.percentFor(sources, DamageCause.CONTACT));
        }
    }

    /** A piece of the given kind carrying the real Rune at the Rank. */
    private ItemStack piece(ArmorKind kind, String runeId, int rank) {
        ItemStack stack = items.create(
                items.register(RuneItem.armor(
                        "pl_" + kind.name().toLowerCase() + "_" + runeId + "_" + rank,
                        Rarity.LEGENDARY,
                        "test_rune",
                        ArmorSpec.of(kind))),
                1);
        assertEquals(Result.INSTALLED, toolLoadout.install(stack, runes.get(runeId), rank));
        return stack;
    }

    @Test
    void blastProjectileAndFeatherFallingArmorRunesCutDamage() {
        player.getInventory().setChestplate(piece(ArmorKind.CHESTPLATE, "blast_protection", 3)); // 30%
        assertEquals(7.0, damageAfter(DamageCause.ENTITY_EXPLOSION), 1e-9);
        assertEquals(7.0, damageAfter(DamageCause.BLOCK_EXPLOSION), 1e-9);
        assertEquals(10.0, damageAfter(DamageCause.PROJECTILE), 1e-9);
        player.getInventory().setLeggings(piece(ArmorKind.LEGGINGS, "projectile_protection", 3));
        assertEquals(7.0, damageAfter(DamageCause.PROJECTILE), 1e-9);
        assertEquals(10.0, damageAfter(DamageCause.FALL), 1e-9);
        player.getInventory().setBoots(piece(ArmorKind.BOOTS, "feather_falling", 5));
        assertEquals(6.0, damageAfter(DamageCause.FALL), 1e-9);
    }

    @Test
    void clampIsPerDamageTypeAndNeverImmune() {
        List<Stacking.Source> sources = List.of(
                new Stacking.Source("fire_protection", 60),
                new Stacking.Source("fire_protection", 60),
                new Stacking.Source("blast_protection", 50));
        assertEquals(Protections.MAX_PERCENT, ProtectionListener.percentFor(sources, DamageCause.LAVA));
        assertEquals(50, ProtectionListener.percentFor(sources, DamageCause.ENTITY_EXPLOSION));
        assertEquals(0, ProtectionListener.percentFor(sources, DamageCause.PROJECTILE));
        // exactly at the cap stays at the cap
        assertEquals(
                Protections.MAX_PERCENT,
                ProtectionListener.percentFor(
                        List.of(new Stacking.Source("feather_falling", Protections.MAX_PERCENT)), DamageCause.FALL));
    }

    @Test
    void protectionCutsEveryDamageTypeButNotTheVoid() {
        List<Stacking.Source> sources = List.of(new Stacking.Source(PlayerRuneIds.PROTECTION, 12));
        for (DamageCause cause : List.of(
                DamageCause.FALL,
                DamageCause.FIRE,
                DamageCause.CONTACT,
                DamageCause.ENTITY_ATTACK,
                DamageCause.PROJECTILE,
                DamageCause.ENTITY_EXPLOSION,
                DamageCause.MAGIC,
                DamageCause.DROWNING)) {
            assertEquals(12, ProtectionListener.percentFor(sources, cause), cause.name());
        }
        for (DamageCause cause : List.of(DamageCause.VOID, DamageCause.KILL, DamageCause.STARVATION)) {
            assertEquals(0, ProtectionListener.percentFor(sources, cause), cause.name());
        }
    }

    @Test
    void protectionAddsToTheTypedOnesThenClamps() {
        List<Stacking.Source> sources = List.of(
                new Stacking.Source(PlayerRuneIds.PROTECTION, 20),
                new Stacking.Source(PlayerRuneIds.FIRE_PROTECTION, 30));
        assertEquals(50, ProtectionListener.percentFor(sources, DamageCause.LAVA));
        assertEquals(20, ProtectionListener.percentFor(sources, DamageCause.FALL));
        List<Stacking.Source> many = List.of(
                new Stacking.Source(PlayerRuneIds.PROTECTION, 50),
                new Stacking.Source(PlayerRuneIds.FIRE_PROTECTION, 40),
                new Stacking.Source(PlayerRuneIds.FIRE_PROTECTION, 40));
        assertEquals(Protections.MAX_PERCENT, ProtectionListener.percentFor(many, DamageCause.FIRE));
        assertEquals(50, ProtectionListener.percentFor(many, DamageCause.CONTACT));
    }

    @Test
    void protectionRuneFitsEveryPieceAndCutsAllDamage() {
        for (Fit fit : List.of(Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS)) {
            assertTrue(runes.get(PlayerRuneIds.PROTECTION).fits().contains(fit), fit.name());
        }
        player.getInventory().setChestplate(piece(ArmorKind.CHESTPLATE, PlayerRuneIds.PROTECTION, 3)); // 15%
        assertEquals(8.5, damageAfter(DamageCause.FALL), 1e-9);
        assertEquals(8.5, damageAfter(DamageCause.ENTITY_ATTACK), 1e-9);
        assertEquals(8.5, damageAfter(DamageCause.FIRE), 1e-9);
        player.getInventory().setHelmet(piece(ArmorKind.HELMET, "fire_protection", 3)); // +30% fire
        assertEquals(5.5, damageAfter(DamageCause.FIRE), 1e-9);
        assertEquals(8.5, damageAfter(DamageCause.FALL), 1e-9);
    }

    @Test
    void noRuneMeansNoReduction() {
        assertEquals(10.0, damageAfter(DamageCause.FIRE), 1e-9);
    }

    @Test
    void aProtectionRuneCutsOnlyItsCauses() {
        player.getInventory().setHelmet(piece(ArmorKind.HELMET, "fire_protection", 3)); // 30%
        assertEquals(7.0, damageAfter(DamageCause.FIRE), 1e-9);
        assertEquals(10.0, damageAfter(DamageCause.FALL), 1e-9);
    }

    @Test
    void aRuneOnArmorCutsDamageToo() {
        player.getInventory().setHelmet(fireHelmet(3)); // 30%
        assertEquals(7.0, damageAfter(DamageCause.FIRE), 1e-9);
    }

    @Test
    void piecesStackThenClamp() {
        player.getInventory().setHelmet(fireHelmet(5)); // 50%
        player.getInventory().setChestplate(piece(ArmorKind.CHESTPLATE, "fire_protection", 3)); // +30%
        player.getInventory().setLeggings(piece(ArmorKind.LEGGINGS, "fire_protection", 3)); // +30%: 110% in all
        assertEquals(10 * (1 - Protections.MAX_PERCENT / 100.0), damageAfter(DamageCause.FIRE), 1e-9);
    }

    @Test
    void brokenArmorGivesNoProtectionUntilRepaired() {
        ItemStack helmet = fireHelmet(3);
        player.getInventory().setHelmet(helmet);
        assertEquals(7.0, damageAfter(DamageCause.FIRE), 1e-9);

        player.getInventory().setHelmet(withDamage(helmet, true));
        assertEquals(10.0, damageAfter(DamageCause.FIRE), 1e-9);

        player.getInventory().setHelmet(withDamage(helmet, false));
        assertEquals(7.0, damageAfter(DamageCause.FIRE), 1e-9);
    }
}
