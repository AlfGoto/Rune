package com.alfgoto.rune.gameplay.runes;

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
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The ActiveEffects snapshot: per piece values, cache rebuilt, Broken armor gives nothing (D44). */
class ActiveEffectsTest {

    private static final String EFFECT = "ae_test";

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout toolLoadout;
    private ActiveEffects effects;
    private int changes;
    private int pieces;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        toolLoadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(ActiveEffects.class);
        plugin.getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            void on(ActiveEffectsChangedEvent event) {
                changes++;
            }
        }, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune(String id, Fit fit) {
        Effect<?> effect = Effect.builder(EFFECT, EffectTriggers.BLOCK_BREAK).does(context -> {});
        return runes.register(
                new Rune(new RuneItem(id, Rarity.COMMON, Material.PAPER, "test_rune"), effect.with(10, 10), Set.of(fit)));
    }

    private ItemStack armor(ArmorKind kind) {
        return items.create(
                items.register(RuneItem.armor("ae_armor_" + pieces++, Rarity.RARE, "test_rune", ArmorSpec.of(kind))), 1);
    }

    private ItemStack armorWithRune(ArmorKind kind, Rune rune, int rank) {
        ItemStack piece = armor(kind);
        assertEquals(Result.INSTALLED, toolLoadout.install(piece, rune, rank));
        return piece;
    }

    private static ItemStack withDamage(ItemStack stack, boolean broken) {
        Damageable meta = (Damageable) stack.getItemMeta();
        meta.setDamage(broken ? meta.getMaxDamage() : 0);
        stack.setItemMeta(meta);
        return stack;
    }

    @Test
    void perPieceGivesTheValueOfEachArmorSlot() {
        player.getInventory().setHelmet(armorWithRune(ArmorKind.HELMET, rune("ae_helm", Fit.HELMET), 2));
        player.getInventory().setBoots(armorWithRune(ArmorKind.BOOTS, rune("ae_boots", Fit.BOOTS), 3));

        var perPiece = effects.perPiece(player, EFFECT);
        assertEquals(20, perPiece.get(EquipmentSlot.HEAD));
        assertEquals(0, perPiece.get(EquipmentSlot.CHEST));
        assertEquals(0, perPiece.get(EquipmentSlot.LEGS));
        assertEquals(30, perPiece.get(EquipmentSlot.FEET));
        assertEquals(50, effects.total(player, EFFECT));
    }

    @Test
    void theCacheIsRebuiltAfterAnArmorChange() {
        Rune helm = rune("ae_helm", Fit.HELMET);
        player.getInventory().setHelmet(armorWithRune(ArmorKind.HELMET, helm, 1));
        assertEquals(10, effects.total(player, EFFECT));

        player.getInventory().setHelmet(armorWithRune(ArmorKind.HELMET, helm, 4));
        assertEquals(40, effects.total(player, EFFECT));

        player.getInventory().setHelmet(null);
        assertEquals(0, effects.total(player, EFFECT));
    }

    @Test
    void theCacheIsRebuiltAfterAnInstall() {
        Rune helm = rune("ae_helm", Fit.HELMET);
        ItemStack helmet = armor(ArmorKind.HELMET);
        player.getInventory().setHelmet(helmet);
        assertEquals(0, effects.total(player, EFFECT));
        int before = changes;

        ItemStack worn = player.getInventory().getHelmet();
        assertEquals(Result.INSTALLED, toolLoadout.install(worn, helm, 2));
        player.getInventory().setHelmet(worn);

        assertEquals(20, effects.total(player, EFFECT));
        assertTrue(changes > before, "ActiveEffectsChangedEvent fired");
    }

    @Test
    void theMainHandToolIsReadByTool() {
        Rune pick = rune("ae_pick", Fit.PICKAXE);
        ItemStack tool = items.create(
                items.register(RuneItem.tool("ae_pickaxe", Rarity.RARE, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        assertEquals(Result.INSTALLED, toolLoadout.install(tool, pick, 3));
        player.getInventory().setItemInMainHand(tool);

        assertEquals(List.of(new Stacking.Source(EFFECT, 30)), effects.tool(player));
        // The tool does not count in the player + armor total.
        assertEquals(0, effects.total(player, EFFECT));

        withDamage(tool, true);
        player.getInventory().setItemInMainHand(tool);
        assertEquals(List.of(), effects.tool(player));
    }

    @Test
    void brokenArmorGivesNoRuneAndNoTrait_D44() {
        Rune helm = rune("ae_helm", Fit.HELMET);
        items.register(RuneItem.armor(
                "ae_trait_boots",
                Rarity.RARE,
                "test_rune",
                ArmorSpec.of(ArmorKind.BOOTS).withTrait("heavy", 0, TraitBinding.always("ae_trait", 7))));
        ItemStack helmet = armorWithRune(ArmorKind.HELMET, helm, 2);
        ItemStack boots = items.create(items.get("ae_trait_boots"), 1);
        player.getInventory().setHelmet(helmet);
        player.getInventory().setBoots(boots);
        assertEquals(20, effects.total(player, EFFECT));
        assertEquals(7, effects.total(player, "ae_trait"));

        // Break both pieces: nothing is left.
        player.getInventory().setHelmet(withDamage(helmet, true));
        player.getInventory().setBoots(withDamage(boots, true));
        assertEquals(0, effects.total(player, EFFECT));
        assertEquals(0, effects.total(player, "ae_trait"));
        assertEquals(0, effects.perPiece(player, EFFECT).get(EquipmentSlot.HEAD));

        // Repaired: it all comes back, Runes kept.
        player.getInventory().setHelmet(withDamage(helmet, false));
        player.getInventory().setBoots(withDamage(boots, false));
        assertEquals(20, effects.total(player, EFFECT));
        assertEquals(7, effects.total(player, "ae_trait"));
    }
}
