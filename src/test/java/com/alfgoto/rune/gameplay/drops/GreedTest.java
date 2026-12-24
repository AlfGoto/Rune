package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.greed.GreedRules;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.List;
import java.util.Random;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Greed: drops by Rank on natural blocks, mob loot and catches; never on placed blocks; wear after Unbreaking. */
class GreedTest extends DropTestBase {

    private BlockDropItemEvent mine(Block block, ItemStack... stacks) {
        triggers.onBlockBreak(breakEvent(block));
        BlockDropItemEvent event = drops(block, stacks);
        plugin.context().get(DropPipeline.class).onDrops(event);
        return event;
    }

    @Test
    void rulesGiveX2X3X4AndWearX5X10X15() {
        GreedRules rules = new GreedRules(2, 1, 5, 5, 1);
        assertEquals(List.of(1, 2, 3, 4), List.of(0, 1, 2, 3).stream().map(rules::dropFactor).toList());
        assertEquals(List.of(1, 5, 10, 15), List.of(0, 1, 2, 3).stream().map(rules::wearFactor).toList());
        assertEquals(List.of(0, 1, 2, 3), List.of(0, 1, 2, 3).stream().map(rules::extraCatches).toList());
    }

    @Test
    void aNaturalBlockDropsMoreByRank() {
        hold(ToolKind.PICKAXE, GreedRules.ID, 1);
        assertEquals(List.of("RAW_IRON x4"), result(mine(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 2))));
        hold(ToolKind.PICKAXE, GreedRules.ID, 3);
        assertEquals(List.of("RAW_IRON x8"), result(mine(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 2))));
    }

    @Test
    void aPlacedBlockNeverMultiplies() {
        hold(ToolKind.PICKAXE, GreedRules.ID, 3);
        Block ore = block(Material.IRON_ORE);
        tag(ore, BlockTag.PLACED);
        assertEquals(List.of("RAW_IRON x2"), result(mine(ore, new ItemStack(Material.RAW_IRON, 2))));
    }

    @Test
    void aRuneItemIsNeverMultiplied() {
        hold(ToolKind.PICKAXE, GreedRules.ID, 3);
        ItemStack gear = items.create(items.get("kingsblade"), 1);
        assertEquals(1, mine(block(Material.STONE), gear).getItems().get(0).getItemStack().getAmount());
    }

    @Test
    void withoutGreedNothingChanges() {
        hold(ToolKind.PICKAXE);
        assertEquals(List.of("RAW_IRON x2"), result(mine(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 2))));
    }

    @Test
    void mobLootIsMultipliedByTheWeaponsRank() {
        hold(ToolKind.SWORD, GreedRules.ID, 2);
        Zombie mob = (Zombie) world.spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        var source = org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.PLAYER_ATTACK)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        mob.setLastDamageCause(new org.bukkit.event.entity.EntityDamageByEntityEvent(
                player,
                mob,
                org.bukkit.event.entity.EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                source,
                5.0));
        mob.setKiller(player);
        List<ItemStack> loot = new java.util.ArrayList<>(List.of(new ItemStack(Material.ROTTEN_FLESH, 2)));
        server.getPluginManager().callEvent(new EntityDeathEvent(mob, source, loot));
        assertEquals(6, loot.get(0).getAmount());
    }

    @Test
    void aMobKilledWithoutGreedKeepsItsLoot() {
        hold(ToolKind.SWORD);
        Zombie mob = (Zombie) world.spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        var source = org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.PLAYER_ATTACK).build();
        mob.setKiller(player);
        List<ItemStack> loot = new java.util.ArrayList<>(List.of(new ItemStack(Material.ROTTEN_FLESH, 2)));
        server.getPluginManager().callEvent(new EntityDeathEvent(mob, source, loot));
        assertEquals(2, loot.get(0).getAmount());
    }

    @Test
    void aPlayersDeathDropsAreNeverMultiplied() {
        hold(ToolKind.SWORD, GreedRules.ID, 3);
        var victim = server.addPlayer();
        var source = org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.PLAYER_ATTACK).build();
        List<ItemStack> loot = new java.util.ArrayList<>(List.of(new ItemStack(Material.DIAMOND, 2)));
        server.getPluginManager().callEvent(new EntityDeathEvent(victim, source, loot));
        assertEquals(2, loot.get(0).getAmount());
    }

    @Test
    void aRodBringsOneExtraCatchPerRank() {
        FishingLoot loot = plugin.context().get(FishingLoot.class);
        hold(ToolKind.FISHING_ROD, GreedRules.ID, 3);
        assertEquals(3, loot.extraCatches(player, new Random(1)));
        hold(ToolKind.FISHING_ROD, GreedRules.ID, 1);
        assertEquals(1, loot.extraCatches(player, new Random(1)));
        hold(ToolKind.FISHING_ROD);
        assertEquals(0, loot.extraCatches(player, new Random(1)));
    }

    @Test
    void wearIsMultipliedByRank() {
        ItemStack tool = hold(ToolKind.PICKAXE, GreedRules.ID, 2);
        PlayerItemDamageEvent event = new PlayerItemDamageEvent(player, tool, 1, 1);
        server.getPluginManager().callEvent(event);
        assertEquals(10, event.getDamage());
    }

    @Test
    void wearComesAfterUnbreaking() {
        // Unbreaking 100% spares every point: nothing is left for Greed to multiply.
        ItemStack tool = hold(ToolKind.PICKAXE, GreedRules.ID, 3, "unbreaking", 100);
        PlayerItemDamageEvent event = new PlayerItemDamageEvent(player, tool, 3, 3);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled() || event.getDamage() == 0);
    }

    @Test
    void wearOfRankThreeIsFifteenTimesWithoutUnbreaking() {
        ItemStack tool = hold(ToolKind.PICKAXE, GreedRules.ID, 3);
        PlayerItemDamageEvent event = new PlayerItemDamageEvent(player, tool, 3, 3);
        server.getPluginManager().callEvent(event);
        assertEquals(45, event.getDamage());
    }
}
