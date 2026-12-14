package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.storage.PlayerStorage;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Runes framework: an empty RuneRegistry and {@code /rune give rune}. Content modules fill the registry. */
@AutoService(RuneModule.class)
public final class RunesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, JobsModule.class, TriggersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneRegistry registry = ctx.provide(
                RuneRegistry.class,
                new RuneRegistry(ctx.plugin(), ctx.get(ItemRegistry.class), new CapacityCost(ctx.config())));
        LoadoutGuards guards = ctx.provide(LoadoutGuards.class, new LoadoutGuards());
        PlayerCapacity playerCapacity = ctx.provide(PlayerCapacity.class, new PlayerCapacity(ctx.config()));
        PlayerLoadout playerLoadout = ctx.provide(
                PlayerLoadout.class,
                new PlayerLoadout(ctx.get(PlayerStorage.class), registry, playerCapacity, ctx.get(JobProgress.class), guards));
        ctx.get(GiveSubcommand.class).addVariant(new GiveRuneVariant(registry));
        ctx.listen(ctx.provide(
                IndestructibleItems.class, new IndestructibleItems(ctx.get(ItemRegistry.class), registry)));
        ToolLoadout loadout =
                ctx.provide(ToolLoadout.class, new ToolLoadout(
                        ctx.plugin(),
                        ctx.get(ItemRegistry.class),
                        registry,
                        ctx.get(com.alfgoto.rune.gameplay.items.ToolMastery.class),
                        guards));
        // Recharge is still read from the held tool, through ActiveEffects (D5 moves it to the player: change here).
        // The lookup is lazy on purpose: ActiveEffectsModule depends on RunesModule, so listing it in dependsOn()
        // here would be a cycle. ctx.get(ActiveEffects.class) runs on each click, after both modules are enabled.
        CooldownService cooldowns = ctx.provide(
                CooldownService.class,
                new CooldownService(player ->
                        Stacking.total(Cooldowns.EFFECT_ID, ctx.get(ActiveEffects.class).tool(player))));
        ctx.listen(cooldowns);
        // The "ready again" cue: end finished cooldowns 4 times a second (CooldownReadyEvent).
        org.bukkit.Bukkit.getScheduler().runTaskTimer(ctx.plugin(), cooldowns::sweep, 5L, 5L);
        ActiveRunes activeRunes = ctx.provide(
                ActiveRunes.class,
                new ActiveRunes(loadout, ctx.get(BrokenToolListener.class)::isBroken, cooldowns));
        ctx.listen(activeRunes);
        // A right-click on a block with an Active Rune must not also strip a log.
        ctx.get(Triggers.class).addClickUse((player, tool) -> activeRunes.hasActiveRune(tool));
        ctx.debug(LoadoutSubcommands.install(loadout, registry));
        ctx.debug(LoadoutSubcommands.uninstall(loadout));
        ctx.debug(LoadoutSubcommands.installPlayer(playerLoadout, registry));
        ctx.subcommand(LoadoutSubcommands.showPlayer(playerLoadout));
    }
}
