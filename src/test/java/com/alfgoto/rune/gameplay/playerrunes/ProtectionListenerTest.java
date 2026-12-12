package com.alfgoto.rune.gameplay.playerrunes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Set;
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

/** ProtectionListener: damage cut by cause, from the player Runes and from armor (D16 moves it there later). */
class ProtectionListenerTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout toolLoadout;
    private PlayerLoadout playerLoadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        toolLoadout = plugin.context().get(ToolLoadout.class);
        playerLoadout = plugin.context().get(PlayerLoadout.class);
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
        Effect<?> effect = Effect.builder("fire_protection", EffectTriggers.BLOCK_BREAK).does(context -> {});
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
    void noRuneMeansNoReduction() {
        assertEquals(10.0, damageAfter(DamageCause.FIRE), 1e-9);
    }

    @Test
    void aPlayerRuneCutsOnlyItsCauses() {
        assertEquals(
                Result.INSTALLED,
                playerLoadout.install(player.getUniqueId(), runes.get("fire_protection"), 5)); // 40%
        assertEquals(6.0, damageAfter(DamageCause.FIRE), 1e-9);
        assertEquals(10.0, damageAfter(DamageCause.FALL), 1e-9);
    }

    @Test
    void aRuneOnArmorCutsDamageToo() {
        player.getInventory().setHelmet(fireHelmet(3)); // 30%
        assertEquals(7.0, damageAfter(DamageCause.FIRE), 1e-9);
    }

    @Test
    void playerAndArmorStackThenClamp() {
        player.getInventory().setHelmet(fireHelmet(5)); // 50%
        assertEquals(
                Result.INSTALLED, playerLoadout.install(player.getUniqueId(), runes.get("fire_protection"), 5)); // +40%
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
