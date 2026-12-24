package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Rooted, a Cursed Rune for weapons and tools (docs/cursed-runes.md): standing still, more Attack Speed (weapons) or
 * mining speed (tools); moving, a curse that takes a part of it. An axe is both.
 */
@AutoService(RuneModule.class)
public final class RootedModule implements RuneModule, Listener {

    static final String ID = "rooted";

    /** How often the position is read, and how often the roots are drawn (in ticks). */
    private static final int SAMPLE_TICKS = 2;

    private static final int LOOK_TICKS = 10;

    private Stillness stillness;

    private ItemRegistry items;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                SpeedModule.class,
                WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double base = config.runeNumber(ID, "base").orElseThrow();
        double perRank = config.runeNumber(ID, "per-rank").orElseThrow();
        double priceRatio = config.runeNumber(ID, "price-ratio").orElseThrow();
        stillness = new Stillness(Math.round(config.runeNumber(ID, "still-seconds").orElseThrow() * 20));
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE, Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE))
                .require("price-ratio", "still-seconds")
                .describe("price", rank -> priceRatio * (base + (rank - 1) * perRank))
                .register();

        items = ctx.get(ItemRegistry.class);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        active.addLive((player, item, installed) -> {
            double power = Stacking.total(ID, installed);
            if (power <= 0) {
                return List.of();
            }
            Optional<ToolKind> kind = kind(item);
            boolean hits = kind.filter(RootedModule::boostsAttacks).isPresent();
            if (stillness.isStill(player)) {
                return hits ? List.of(new Stacking.Source(AttackSpeed.EFFECT, power)) : List.of();
            }
            double price = power * priceRatio;
            List<Stacking.Source> curses = new ArrayList<>();
            if (hits) {
                curses.add(new Stacking.Source(AttackSpeed.CURSE, price));
            }
            if (kind.filter(RootedModule::boostsMining).isPresent()) {
                curses.add(new Stacking.Source(SpeedBonuses.CURSE, price));
            }
            return curses;
        });
        SpeedBonuses speed = ctx.get(SpeedBonuses.class);
        speed.registerByValue(ID, (player, block, value) -> stillness.isStill(player)
                        && kind(player.getInventory().getItemInMainHand())
                                .filter(RootedModule::boostsMining)
                                .isPresent()
                ? value
                : 0);

        Heartbeat heartbeat = ctx.get(Heartbeat.class);
        heartbeat.every(SAMPLE_TICKS, (player, effects) -> {
            if (stillness.sample(player, SAMPLE_TICKS)) {
                speed.refresh(player);
            }
        });
        heartbeat.every(LOOK_TICKS, (player, effects) -> {
            if (stillness.isStill(player) && Stacking.total(ID, effects.tool(player)) > 0) {
                EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
            }
        });
        ctx.listen(this);
    }

    private Optional<ToolKind> kind(ItemStack item) {
        return items.of(item).flatMap(items::toolStats).map(ToolStats::kind);
    }

    /** A weapon, or an axe: a shovel and a hoe hit too, but they are tools. */
    private static boolean boostsAttacks(ToolKind kind) {
        return kind.isWeapon() || kind == ToolKind.AXE;
    }

    private static boolean boostsMining(ToolKind kind) {
        return !kind.isWeapon();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stillness.forget(event.getPlayer());
    }
}
