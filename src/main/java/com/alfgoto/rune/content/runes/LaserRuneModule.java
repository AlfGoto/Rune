package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * The Laser Rune (docs/jobs/combat-archery.md, Q13 / Q14): Epic, bow-like, Max Rank 4. A right-click with the bow
 * fires a {@link LaserShot} instead of drawing it: no draw, then a cooldown of 1 s shortened by Attack Speed. Range by
 * Rank 15 / 30 / 60 / 200. The damage is a full-draw arrow's, with the damage % of the weapon. The beam is the Epic
 * colour (light purple). It is not an Active Rune: it replaces the plain right-click of the bow (an Active Rune fires
 * on sneak + right-click). Numbers: config {@code runes.laser}.
 */
@AutoService(RuneModule.class)
public final class LaserRuneModule implements RuneModule {

    static final String ID = "laser";
    private static final int MAX_RANK = 4;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ItemsModule.class,
                TriggersModule.class,
                ActiveEffectsModule.class,
                WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        Optional<?> rune = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.BOW_LIKE))
                .valueIsRank(MAX_RANK)
                .require("cooldown-seconds", "range-1", "range-2", "range-3", "range-4")
                .describe("range", rank -> range(config, rank))
                .describe("delay", rank -> config.runeNumber(ID, "cooldown-seconds").orElse(1))
                .register();
        if (rune.isPresent()) {
            ctx.listen(new Shooter(
                    ctx.get(ItemRegistry.class),
                    ctx.get(ActiveEffects.class),
                    ctx.get(CooldownService.class),
                    ctx.get(LaserShot.class),
                    config));
        }
    }

    static double range(RuneConfig config, int rank) {
        int clamped = Math.max(1, Math.min(MAX_RANK, rank));
        return config.runeNumber(ID, "range-" + clamped).orElse(0);
    }

    /** A right-click with a Rune bow or crossbow that has the Laser Rune fires the beam and cancels the draw. */
    private static final class Shooter implements Listener {

        private final ItemRegistry items;
        private final ActiveEffects effects;
        private final CooldownService cooldowns;
        private final LaserShot laser;
        private final RuneConfig config;

        Shooter(
                ItemRegistry items,
                ActiveEffects effects,
                CooldownService cooldowns,
                LaserShot laser,
                RuneConfig config) {
            this.items = items;
            this.effects = effects;
            this.cooldowns = cooldowns;
            this.laser = laser;
            this.config = config;
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onClick(PlayerInteractEvent event) {
            Action action = event.getAction();
            if (event.getHand() != EquipmentSlot.HAND
                    || (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK)) {
                return;
            }
            Player player = event.getPlayer();
            // Sneak + right-click is for Active Runes (Q6).
            if (player.isSneaking()) {
                return;
            }
            ItemStack weapon = player.getInventory().getItemInMainHand();
            Optional<ToolStats> stats = items.of(weapon).flatMap(items::toolStats);
            // A wand has its own laser: the Laser Rune does nothing on it (Q22).
            if (stats.isEmpty() || !stats.get().kind().isBowLike() || stats.get().kind() == ToolKind.WAND) {
                return;
            }
            double rank = Stacking.total(ID, effects.tool(player));
            if (rank <= 0) {
                return;
            }
            // No draw, no vanilla use (no bow drawn, no crossbow loaded).
            event.setUseItemInHand(Event.Result.DENY);
            if (action == Action.RIGHT_CLICK_BLOCK
                    && event.getClickedBlock() != null
                    && event.getClickedBlock().getType().isInteractable()) {
                return;
            }
            if (cooldowns.blocked(player, ID, weapon)) {
                return;
            }
            double speed = Stacking.total(AttackSpeed.EFFECT, effects.tool(player));
            cooldowns.start(
                    player,
                    ID,
                    LaserShot.cooldownSeconds(config.runeNumber(ID, "cooldown-seconds").orElse(1), speed));
            double damage = WeaponStats.of(stats.get(), effects.tool(player)).damage();
            double range = range(config, (int) rank);
            double step = config.runeNumber(ID, "multishot-spread-degrees").getAsDouble();
            // Laser + Multishot (Q13): one nearly parallel beam per extra projectile, the base beam in the middle.
            int extra = Multishot.extra(effects.tool(player));
            // With Homing, each beam bends to its own mob.
            List<LivingEntity> claimed = new ArrayList<>();
            laser.fire(player, ID, range, damage, 0, claimed);
            for (int i = 0; i < extra; i++) {
                laser.fire(player, ID, range, damage, Multishot.yawOffset(i, step), claimed);
            }
        }
    }
}
