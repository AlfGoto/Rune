package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The wings of a Rune chestplate (docs/jobs/agility.md): only while gliding, over the chestplate's own look. */
class GlidingWingsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private Rune elytra;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        elytra = plugin.context().get(RuneRegistry.class).get("elytra");
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack gear(String id) {
        return items.create(items.get(id), 1);
    }

    private ItemStack withWings(String id) {
        ItemStack chestplate = gear(id);
        assertEquals(Result.INSTALLED, loadout.install(chestplate, elytra, 1));
        return chestplate;
    }

    private void wear(ItemStack chestplate) {
        put(38, chestplate);
    }

    /** The mock server copies a stack without its data components: they are written again on the slot. */
    private void put(int slot, ItemStack stack) {
        Equippable equippable = stack.getData(DataComponentTypes.EQUIPPABLE);
        boolean glider = stack.hasData(DataComponentTypes.GLIDER);
        player.getInventory().setItem(slot, stack);
        ItemStack stored = player.getInventory().getItem(slot);
        if (equippable != null) {
            stored.setData(DataComponentTypes.EQUIPPABLE, equippable);
        }
        if (glider) {
            stored.setData(DataComponentTypes.GLIDER);
        }
    }

    private ItemStack worn() {
        return player.getInventory().getChestplate();
    }

    private static String look(ItemStack stack) {
        Equippable equippable = stack.getData(DataComponentTypes.EQUIPPABLE);
        return equippable == null ? null : equippable.assetId().asString();
    }

    /** What the server does: the event, then the flag. */
    private EntityToggleGlideEvent glide(boolean gliding) {
        EntityToggleGlideEvent event = new EntityToggleGlideEvent(player, gliding);
        server.getPluginManager().callEvent(event);
        if (!event.isCancelled()) {
            player.setGliding(gliding);
        }
        return event;
    }

    @Test
    void wingsAppearWhenTheGlideStartsAndGoAwayWhenItEnds() {
        wear(withWings("gale_rare_chestplate"));
        assertEquals("rune:gale_rare", look(worn()));

        glide(true);
        assertEquals("rune:gale_rare_gliding", look(worn()));
        assertTrue(worn().hasData(DataComponentTypes.GLIDER));
        // The next beat changes nothing.
        server.getScheduler().performTicks(GlidingWings.PERIOD_TICKS * 2L);
        assertEquals("rune:gale_rare_gliding", look(worn()));

        glide(false);
        assertEquals("rune:gale_rare", look(worn()));
    }

    /** Landing puts the vanilla look back with {@code resetData}, which the mock server does not have. */
    @Test
    void aChestplateWithTheVanillaLookGetsTheLeatherOne() {
        wear(withWings("test_rare_chestplate"));
        glide(true);
        assertEquals("rune:leather_gliding", look(worn()));
    }

    @Test
    void noWingsWithoutTheRune() {
        wear(gear("gale_rare_chestplate"));
        glide(true);
        assertEquals("rune:gale_rare", look(worn()));
        glide(false);

        wear(new ItemStack(Material.ELYTRA));
        glide(true);
        assertFalse(look(worn()) != null && look(worn()).endsWith(GlidingWings.SUFFIX));
    }

    /** A glide that another listener cancels shows nothing. */
    @Test
    void aRefusedGlideShowsNothing() {
        wear(withWings("gale_rare_chestplate"));
        EntityToggleGlideEvent event = new EntityToggleGlideEvent(player, true);
        event.setCancelled(true);
        server.getPluginManager().callEvent(event);
        assertEquals("rune:gale_rare", look(worn()));
    }

    @Test
    void aChestplateTakenOffInTheAirLosesItsWings() {
        wear(withWings("gale_rare_chestplate"));
        glide(true);
        ItemStack taken = worn();
        player.getInventory().setChestplate(null);
        put(3, taken);

        glide(false);
        assertEquals("rune:gale_rare", look(player.getInventory().getItem(3)));
    }

    @Test
    void theHeartbeatCatchesAGlideThatChangedWithNoEvent() {
        wear(withWings("gale_rare_chestplate"));
        player.setGliding(true);
        server.getScheduler().performTicks(GlidingWings.PERIOD_TICKS);
        assertEquals("rune:gale_rare_gliding", look(worn()));

        player.setGliding(false);
        server.getScheduler().performTicks(GlidingWings.PERIOD_TICKS);
        assertEquals("rune:gale_rare", look(worn()));
    }

    @Test
    void nothingIsSavedWithWings() {
        wear(withWings("gale_rare_chestplate"));
        glide(true);
        server.getPluginManager().callEvent(new PlayerQuitEvent(player, Component.empty(),
                PlayerQuitEvent.QuitReason.DISCONNECTED));
        assertEquals("rune:gale_rare", look(worn()));
    }

    /** Every Rune chestplate needs its {@code _gliding} file, or it would be invisible in the air. */
    @Test
    void everyRuneChestplateHasItsGlidingAssetInThePack() throws IOException {
        int chestplates = 0;
        for (RuneItem item : items.all()) {
            ArmorSpec spec = item.armorSpec().orElse(null);
            if (spec == null || spec.kind() != ArmorKind.CHESTPLATE) {
                continue;
            }
            chestplates++;
            String base = spec.equipmentId().orElse(GlidingWings.VANILLA_LOOK).substring("rune:".length());
            assertGliding(base, "rune:elytra_rune");
            if (spec.equipmentId().isPresent()) {
                assertEquals(
                        layers(base).get("humanoid"), layers(base + GlidingWings.SUFFIX).get("humanoid"), base);
            }
        }
        assertTrue(chestplates >= 20, "Only " + chestplates + " chestplates");
        // Icarus is not built yet, its files are ready.
        assertGliding("icarus", "rune:icarus");
    }

    private void assertGliding(String base, String wings) throws IOException {
        JsonObject layers = layers(base + GlidingWings.SUFFIX);
        assertTrue(layers.has("humanoid"), base);
        assertEquals(wings, layers.getAsJsonArray("wings").get(0).getAsJsonObject().get("texture").getAsString());
        String png = "/pack/assets/rune/textures/entity/equipment/wings/" + wings.substring("rune:".length()) + ".png";
        assertNotNull(getClass().getResource(png), png);
    }

    private JsonObject layers(String asset) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/pack/assets/rune/equipment/" + asset + ".json")) {
            assertNotNull(in, "Missing equipment file in the pack: " + asset);
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .getAsJsonObject("layers");
        }
    }
}
