package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.drops.DropPipeline.Stage;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** The stages of the {@link DropPipeline}: the order comes from the stage, not from when a module registers. */
class DropPipelineTest extends DropTestBase {

    private static int count(Inventory inventory, Material material) {
        int total = 0;
        for (ItemStack stack : inventory.getStorageContents()) {
            if (stack != null && stack.getType() == material) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    @Test
    void stagesRunInOrderWhateverTheRegistrationOrder() {
        DropPipeline pipeline = new DropPipeline(triggers);
        List<String> ran = new ArrayList<>();
        pipeline.register(Stage.ROUTE, context -> ran.add("route"));
        pipeline.register(Stage.MULTIPLY, context -> ran.add("multiply"));
        pipeline.register(Stage.REPLACE, context -> ran.add("replace"));
        pipeline.onDrops(drops(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 1)));
        assertEquals(List.of("replace", "multiply", "route"), ran);
    }

    @Test
    void stepsOfOneStageRunInRegistrationOrder() {
        DropPipeline pipeline = new DropPipeline(triggers);
        List<String> ran = new ArrayList<>();
        pipeline.register(Stage.MULTIPLY, context -> ran.add("first"));
        pipeline.register(Stage.MULTIPLY, context -> ran.add("second"));
        pipeline.onDrops(drops(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 1)));
        assertEquals(List.of("first", "second"), ran);
    }

    @Test
    void theInventoryRouteTakesWhatTheEarlierStagesLeft() {
        DropPipeline pipeline = new DropPipeline(triggers);
        pipeline.register(Stage.MULTIPLY, context -> context.event().getItems().forEach(item -> {
            ItemStack doubled = item.getItemStack().clone();
            doubled.setAmount(doubled.getAmount() * 2);
            item.setItemStack(doubled);
        }));
        BlockDropItemEvent event = drops(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 3));
        pipeline.withInventoryRoute(player, () -> pipeline.onDrops(event));
        assertEquals(List.of(), result(event));
        assertEquals(6, count(player.getInventory(), Material.RAW_IRON));
    }

    @Test
    void magnetAsksForOneSweepPerAreaUseNotOnePerBlock() {
        hold(com.alfgoto.rune.gameplay.items.ToolKind.PICKAXE, MagnetListener.ID, 8);
        List<Runnable> sweeps = new ArrayList<>();
        DropPipeline pipeline = new DropPipeline(triggers);
        pipeline.register(Stage.ROUTE, new MagnetListener(items, active, sweeps::add));
        for (int x = 0; x < 5; x++) {
            pipeline.onDrops(drops(block(x, Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 1)));
        }
        assertEquals(1, sweeps.size());
        sweeps.get(0).run(); // the sweep is done: the next area use may ask again
        pipeline.onDrops(drops(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 1)));
        assertEquals(2, sweeps.size());
    }

    @Test
    void anAllayBreakGivesTheDropsToTheInventory() {
        DropPipeline pipeline = new DropPipeline(triggers);
        BlockDropItemEvent event = drops(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 3));
        triggers.as(com.alfgoto.rune.foundations.triggers.BreakCause.ALLAY, () -> pipeline.onDrops(event));
        assertEquals(List.of(), result(event));
        assertEquals(3, count(player.getInventory(), Material.RAW_IRON));
    }

    @Test
    void anAllayBreakWithAFullInventoryDropsTheRestAtThePlayersFeet() {
        DropPipeline pipeline = new DropPipeline(triggers);
        for (int i = 0; i < player.getInventory().getStorageContents().length; i++) {
            player.getInventory().setItem(i, new ItemStack(Material.DIRT, 64));
        }
        BlockDropItemEvent event = drops(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 3));
        triggers.as(com.alfgoto.rune.foundations.triggers.BreakCause.ALLAY, () -> pipeline.onDrops(event));
        assertEquals(List.of(), result(event));
        int onGround = world.getEntitiesByClass(org.bukkit.entity.Item.class).stream()
                .filter(i -> i.getItemStack().getType() == Material.RAW_IRON)
                .mapToInt(i -> i.getItemStack().getAmount())
                .sum();
        assertEquals(3, onGround);
    }

    @Test
    void outsideTheInventoryRouteTheDropsStayInTheEvent() {
        DropPipeline pipeline = new DropPipeline(triggers);
        BlockDropItemEvent event = drops(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 3));
        pipeline.onDrops(event);
        assertEquals(List.of("RAW_IRON x3"), result(event));
    }
}
