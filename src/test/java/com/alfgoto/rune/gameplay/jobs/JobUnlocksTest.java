package com.alfgoto.rune.gameplay.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.config.BlueprintConfig;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import net.kyori.adventure.text.Component;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class JobUnlocksTest {

    private final Job mining = Job.builder("mining").build();
    private final Job woodcutting = Job.builder("woodcutting").build();

    private static RuneItem item(String id) {
        return new RuneItem(id, Rarity.COMMON, Material.PAPER, id);
    }

    private CraftingRecipe recipe(String id, Job job, int level) {
        return new CraftingRecipe(
                id, job, level, id, 1, List.of("S"), Map.of('S', Ingredient.vanilla(Material.STONE)));
    }

    private List<UnlockNode> build(Job job, List<CraftingRecipe> recipes, int maxLevel) {
        return JobUnlocks.build(
                job,
                recipes,
                List.of(
                        new BlueprintConfig.Milestone("mining", 22, "briseroc"),
                        new BlueprintConfig.Milestone("mining", 30, "not_registered"),
                        new BlueprintConfig.Milestone("woodcutting", 22, "elder_axe")),
                id -> Set.of("briseroc", "elder_axe").contains(id) ? Optional.of(new Blueprint(id)) : Optional.empty(),
                level -> switch (level) {
                    case 5 -> Optional.of(Rarity.COMMON);
                    case 10 -> Optional.of(Rarity.UNCOMMON);
                    case 25 -> Optional.of(Rarity.EPIC);
                    default -> Optional.empty();
                },
                JobUnlocksTest::item,
                maxLevel);
    }

    @Test
    void nodesAreSortedByLevelAndLevelsWithNoUnlockGetNoNode() {
        List<UnlockNode> nodes = build(mining, List.of(recipe("bone_pickaxe", mining, 7), recipe("flint", mining, 2)), 50);
        assertEquals(List.of(2, 5, 7, 10, 22, 25), nodes.stream().map(UnlockNode::level).toList());
    }

    @Test
    void oneNodeHoldsEverythingAtItsLevelAndTheStrongestKindGivesTheFrame() {
        List<UnlockNode> nodes = build(mining, List.of(recipe("a", mining, 5), recipe("b", mining, 22)), 50);
        UnlockNode five = nodes.stream().filter(n -> n.level() == 5).findFirst().orElseThrow();
        assertEquals(2, five.unlocks().size());
        assertEquals(Unlock.Kind.CACHE, five.main().kind());
        assertEquals("goal", five.main().kind().frame());
        UnlockNode tw = nodes.stream().filter(n -> n.level() == 22).findFirst().orElseThrow();
        assertEquals(Unlock.Kind.BLUEPRINT, tw.main().kind());
        assertEquals("challenge", tw.main().kind().frame());
    }

    @Test
    void aRecipeAloneIsATask() {
        UnlockNode node = build(mining, List.of(recipe("flint", mining, 2)), 1).get(0);
        assertEquals("task", node.main().kind().frame());
        assertEquals("flint", node.main().icon().id());
    }

    @Test
    void recipesAtLevelOneAreStarterRecipesNotUnlocks() {
        Job other = Job.builder("other").build();
        assertTrue(build(other, List.of(recipe("component", other, 1)), 1).isEmpty());
    }

    @Test
    void onlyThisJobsRecipesAndBlueprintsCount() {
        List<UnlockNode> nodes = build(woodcutting, List.of(recipe("flint", mining, 2)), 1);
        assertEquals(List.of(22), nodes.stream().map(UnlockNode::level).toList());
    }

    @Test
    void aBlueprintRecipeIsNotAnUnlockOfItsLevelAndAnUnregisteredBlueprintIsSkipped() {
        CraftingRecipe blueprintRecipe =
                CraftingRecipe.blueprint("briseroc", mining, "briseroc", 1, List.of("S"), Map.of('S', Ingredient.vanilla(Material.STONE)));
        List<UnlockNode> nodes = build(mining, List.of(blueprintRecipe), 1);
        assertEquals(List.of(22), nodes.stream().map(UnlockNode::level).toList());
        assertFalse(nodes.stream().anyMatch(n -> n.level() == 30));
    }

    @Test
    void milestoneCachesStopAtTheMaxLevel() {
        List<UnlockNode> nodes = build(mining, List.of(), 9);
        assertEquals(List.of(5, 22), nodes.stream().map(UnlockNode::level).toList());
    }

    private UnlockNode node(int level, Unlock.Kind kind, Rarity rarity) {
        RuneItem icon = new RuneItem("icon", rarity, Material.PAPER, "icon");
        return new UnlockNode(mining, level, List.of(new Unlock(kind, Component.text("x"), icon)));
    }

    @Test
    void theTreeFilterDropsEveryCacheOfAnyRarity() {
        List<UnlockNode> nodes = List.of(
                node(3, Unlock.Kind.CACHE, Rarity.COMMON),
                node(4, Unlock.Kind.CACHE, Rarity.UNCOMMON),
                node(5, Unlock.Kind.CACHE, Rarity.LEGENDARY),
                node(6, Unlock.Kind.RECIPE, Rarity.COMMON),
                node(7, Unlock.Kind.BLUEPRINT, Rarity.COMMON));
        assertEquals(List.of(6, 7), JobUnlocks.withoutCaches(nodes).stream().map(UnlockNode::level).toList());
    }

    @Test
    void aLevelWithACacheAndARecipeKeepsOnlyTheRecipe() {
        RuneItem icon = new RuneItem("icon", Rarity.EPIC, Material.PAPER, "icon");
        Unlock recipe = new Unlock(Unlock.Kind.RECIPE, Component.text("r"), icon);
        UnlockNode both = new UnlockNode(mining, 3, List.of(
                new Unlock(Unlock.Kind.CACHE, Component.text("c"), icon), recipe));
        List<UnlockNode> tree = JobUnlocks.withoutCaches(List.of(both));
        assertEquals(1, tree.size());
        assertEquals(List.of(recipe), tree.get(0).unlocks());
        assertEquals(3, tree.get(0).level());
    }

    @Test
    void aCacheAtEveryLevelLeavesTheTreeEmpty() {
        var drops = new com.alfgoto.rune.gameplay.caches.CacheDrops(
                com.alfgoto.rune.foundations.config.CacheConfig.defaults());
        List<UnlockNode> all = JobUnlocks.build(
                mining, List.of(), List.of(), id -> Optional.empty(), drops::milestone,
                id -> new RuneItem(id, Rarity.fromId(id.substring("rune_cache_".length())), Material.PAPER, id),
                30);
        assertEquals(29, all.size());
        assertTrue(JobUnlocks.withoutCaches(all).isEmpty());
        assertEquals(29, all.size(), "the wiki still gets every Cache node");
    }

    @Test
    void aRecipeUnlockCarriesItsRecipeAndABlueprintUnlockCarriesTheBlueprintRecipe() {
        CraftingRecipe plain = recipe("flint", mining, 2);
        CraftingRecipe legendary = CraftingRecipe.blueprint(
                "briseroc", mining, "briseroc", 1, List.of("X"), Map.of('X', Ingredient.vanilla(Material.DIAMOND)));
        List<UnlockNode> nodes = JobUnlocks.build(
                mining,
                List.of(plain, legendary),
                List.of(new BlueprintConfig.Milestone("mining", 10, "briseroc")),
                id -> Optional.of(new Blueprint(id)),
                level -> Optional.empty(),
                JobUnlocksTest::item,
                1);
        assertEquals(plain, nodes.get(0).unlocks().get(0).recipe());
        assertEquals(legendary, nodes.get(1).unlocks().get(0).recipe());
    }
}
