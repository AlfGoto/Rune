package com.alfgoto.rune.content.quests;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.MovementMode;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.quests.QuestsModule;
import com.google.auto.service.AutoService;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The five Agility Quest Types of {@code docs/jobs/agility.md}, "Quests": Run, Swim, Boat, Climb, Glide. Each one
 * counts the blocks of its own {@link MovementMode}, and only those that gave full Agility XP.
 */
@AutoService(RuneModule.class)
public final class AgilityQuestsModule implements RuneModule {

    @Override
    public void enable(RuneContext ctx) {
        QuestTypeRegistry types = ctx.get(QuestTypeRegistry.class);
        types.register(distance(ctx, "agility_run", MovementMode.WALK, Material.LEATHER_BOOTS));
        types.register(distance(ctx, "agility_swim", MovementMode.SWIM, Material.WATER_BUCKET));
        types.register(distance(ctx, "agility_boat", MovementMode.BOAT, Material.OAK_BOAT));
        types.register(distance(ctx, "agility_climb", MovementMode.CLIMB, Material.LADDER));
        types.register(distance(ctx, "agility_glide", MovementMode.GLIDE, Material.ELYTRA)
                .onlyDrawnFor(AgilityQuestsModule::wearsWings));
    }

    private static QuestType distance(RuneContext ctx, String id, MovementMode mode, Material icon) {
        return new QuestType(id, AgilityJobModule.AGILITY, size(ctx, id), event -> isFullMovement(event, mode))
                .measuredBy(event -> (int) Math.round(event.distance()))
                .shownAs(icon);
    }

    /** Movement in {@code mode} that gave full XP (not in a small area). */
    static boolean isFullMovement(JobActionEvent event, MovementMode mode) {
        return event.movementMode() == mode && event.fullXp();
    }

    /** An elytra, or a chestplate with the {@code glider} component (Elytra Rune). */
    static boolean wearsWings(Player player) {
        ItemStack chest = player.getInventory().getChestplate();
        return chest != null
                && !chest.isEmpty()
                && (chest.getType() == Material.ELYTRA || chest.hasData(DataComponentTypes.GLIDER));
    }

    /** Base size in blocks from {@code quests.agility-sizes.<id>} in config.yml. */
    private static int size(RuneContext ctx, String id) {
        String path = "quests.agility-sizes." + id;
        if (!ctx.plugin().getConfig().isInt(path)) {
            throw new IllegalStateException("Missing config.yml key: " + path);
        }
        return ctx.plugin().getConfig().getInt(path);
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(QuestsModule.class, AgilityJobModule.class);
    }
}
