package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** One total for a weapon ({@link WeaponStats}), written on the item ({@link WeaponAttributes}) and never counted twice. */
class WeaponStatsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private ActiveEffects effects;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(ActiveEffects.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack weapon(String id) {
        return items.create(items.get(id), 1);
    }

    private void install(ItemStack weapon, String rune, int rank) {
        var result = loadout.install(weapon, plugin.context().get(RuneRegistry.class).get(rune), rank);
        assertEquals(ToolLoadout.Result.INSTALLED, result);
    }

    private static AttributeModifier modifier(ItemStack stack, Attribute attribute) {
        return stack.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(entry -> entry.attribute() == attribute)
                .findFirst()
                .orElseThrow()
                .modifier();
    }

    /** What the vanilla tooltip shows: the player's base (1 damage, 4 attack speed) plus the item's modifier. */
    private static void assertShown(double damage, double attackSpeed, ItemStack stack) {
        assertEquals(damage, 1 + modifier(stack, Attribute.ATTACK_DAMAGE).getAmount(), 1e-9, "Attack Damage");
        assertEquals(attackSpeed, 4 + modifier(stack, Attribute.ATTACK_SPEED).getAmount(), 1e-9, "Attack Speed");
    }

    private Player holding(ItemStack weapon) {
        Player player = server.addPlayer();
        player.getInventory().setItemInMainHand(weapon);
        effects.refresh(player);
        return player;
    }

    @Test
    void damagePercentsMultiplyAndAttackSpeedPercentsAddUp() {
        var stats = WeaponStats.of(10, 2, List.of(
                new Stacking.Source(WeaponDamage.DAMAGE, 100),
                new Stacking.Source(WeaponDamage.DAMAGE, 50),
                new Stacking.Source(AttackSpeed.EFFECT, 15),
                new Stacking.Source(AttackSpeed.EFFECT, 10),
                new Stacking.Source(WeaponDamage.SMITE, 100)));
        assertEquals(30, stats.damage(), 1e-9);
        assertEquals(2.5, stats.attackSpeed(), 1e-9);
    }

    @Test
    void theItemShowsItsBaseStatsWithNoTrait() {
        assertShown(5, 1.6, weapon("test_sword"));
        assertShown(2.25, 3.2, weapon("test_dagger"));
    }

    @Test
    void theItemShowsItsTrait() {
        // Flint Sword: +10% damage.
        assertShown(5.5, 1.6, weapon("flint_sword"));
        // Bone Sword: only against undead, so not in the total.
        assertShown(5, 1.6, weapon("bone_sword"));
    }

    @Test
    void theItemFollowsItsRunes() {
        ItemStack sword = weapon("flint_sword");
        install(sword, "damage", 2);
        assertShown(5 * 1.1 * 1.4, 1.6, sword);

        ItemStack knife = weapon("flint_knife");
        install(knife, "attack_speed", 2);
        assertShown(2.25, 3.2 * 1.2, knife);
        loadout.uninstall(knife, 1);
        assertShown(2.25, 3.2, knife);
    }

    /** Every Rune Tool that hits, also the ones added later: no test to write per weapon. */
    @Test
    void everyMeleeToolShowsItsTotal() {
        for (RuneItem item : items.all()) {
            ToolStats base = items.toolStats(item).orElse(null);
            if (base == null || base.kind().isBowLike() || base.attackSpeed() <= 0) {
                continue;
            }
            ItemStack stack = items.create(item, 1);
            WeaponStats total = WeaponStats.of(base, loadout.sources(stack));
            assertShown(total.damage(), total.attackSpeed(), stack);
        }
    }

    @Test
    void theVanillaBaseIdsAreUsedSoTheTooltipShowsEveryLine() {
        // A diamond hoe has damage 1 and attack speed 4: both modifiers are 0. With the vanilla base ids
        // the tooltip still shows "1 Attack Damage" and "4 Attack Speed" (not an empty "When in Main Hand:").
        RuneItem hoe = items.register(
                RuneItem.tool("tmp_epic_hoe", Rarity.EPIC, ToolKind.HOE, "test_rune", ToolSpec.DEFAULT));
        ItemStack stack = items.create(hoe, 1);
        assertShown(1, 4, stack);
        assertEquals(NamespacedKey.minecraft("base_attack_damage"), modifier(stack, Attribute.ATTACK_DAMAGE).getKey());
        assertEquals(NamespacedKey.minecraft("base_attack_speed"), modifier(stack, Attribute.ATTACK_SPEED).getKey());
    }

    @Test
    void aHitDoesNotCountTheDamagePercentTwice() {
        Player player = holding(weapon("flint_sword"));
        // The game already gives 5.5 (the item's attribute). The Trait must not multiply it again.
        assertEquals(5.5, hitZombie(player, 5.5), 1e-9);
    }

    @Test
    void aHitStillGetsTheBonusAgainstItsMobType() {
        Player player = holding(weapon("bone_sword"));
        assertEquals(6, hitZombie(player, 5), 1e-9);
    }

    private double hitZombie(Player player, double damage) {
        LivingEntity zombie =
                (LivingEntity) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        var event = new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, damage);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    @Test
    void nothingIsAddedOnThePlayerForAMeleeWeapon() {
        ItemStack knife = weapon("flint_knife");
        install(knife, "attack_speed", 2);
        Player player = holding(knife);
        plugin.context().get(AttackSpeed.class).tick(player, effects);
        // A Rune modifier on the player would come on top of the item's: the bonus would count twice.
        assertTrue(player.getAttribute(Attribute.ATTACK_SPEED).getModifiers().stream()
                .noneMatch(modifier -> !modifier.getKey().getNamespace().equals(NamespacedKey.MINECRAFT)));
    }
}
