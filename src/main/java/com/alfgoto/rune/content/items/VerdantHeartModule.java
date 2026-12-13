package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.runes.BloomModule;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

/**
 * The Verdant Heart (docs/jobs/farming.md): a Farming Relic. While it is in the main hand, every
 * {@code interval_seconds} all crops within the radius grow one stage, tagged like bone meal (x0.25 XP). The Trait
 * value is the radius, so the Fused Relic Eden can reuse {@link #EFFECT_ID} with its own radius. Found in jungle
 * temple chests (config {@code structure-loot}). Numbers: config {@code traits.verdant_heart}.
 */
@AutoService(RuneModule.class)
public final class VerdantHeartModule implements RuneModule {

    public static final String EFFECT_ID = "verdant_aura";

    private BukkitTask task;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class, BlockTrackingModule.class, CustomBlocksModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double radius = config.traitNumber("verdant_heart", "radius");
        int interval = (int) Math.max(1, config.traitNumber("verdant_heart", "interval_seconds"));
        int height = (int) config.traitNumber("verdant_heart", "height");
        int maxBlocks = (int) config.traitNumber("verdant_heart", "max_blocks");
        int maxStack = (int) config.traitNumber("verdant_heart", "max_height");
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool("verdant_heart", Rarity.LEGENDARY, ToolKind.HOE, "verdant_heart",
                ToolSpec.DEFAULT.withTrait("verdant_heart", 0, TraitBinding.always(EFFECT_ID, radius))
                        .described("radius", radius)
                        .described("seconds", interval)
                        .withParticles(RelicLooks.VERDANT_HEART)));
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        CustomBlocks custom = ctx.get(CustomBlocks.class);
        BrokenToolListener broken = ctx.get(BrokenToolListener.class);
        int ticks = interval * 20;
        task = ctx.plugin()
                .getServer()
                .getScheduler()
                .runTaskTimer(
                        ctx.plugin(),
                        () -> ctx.plugin().getServer().getOnlinePlayers().forEach(player ->
                                pulse(player, items, effects, broken, tracker, custom, height, maxBlocks, maxStack)),
                        ticks,
                        ticks);
    }

    @Override
    public void disable() {
        if (task != null) {
            task.cancel();
        }
    }

    /** Grows every crop around {@code player} one stage if the item in the main hand has the aura. */
    static void pulse(
            Player player,
            ItemRegistry items,
            ActiveEffects effects,
            BrokenToolListener broken,
            BlockTracker tracker,
            CustomBlocks custom,
            int height,
            int maxBlocks,
            int maxStack) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (items.of(tool).isEmpty() || broken.isBroken(tool)) {
            return;
        }
        int radius = (int) Math.floor(Stacking.total(EFFECT_ID, effects.tool(player)));
        if (radius < 1) {
            return;
        }
        List<Block> crops =
                BloomModule.scan(player.getLocation().getBlock(), radius, height, maxBlocks, maxStack, custom);
        if (crops.isEmpty()) {
            return;
        }
        for (Block crop : crops) {
            BloomModule.grow(tracker, crop);
        }
        var at = player.getLocation();
        player.getWorld().playSound(at, Sound.ITEM_BONE_MEAL_USE, 1f, 1f);
        player.getWorld()
                .spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 1, 0), 20, radius / 2.0, 0.5, radius / 2.0, 0);
    }
}
