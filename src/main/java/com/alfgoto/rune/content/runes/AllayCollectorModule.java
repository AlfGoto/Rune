package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.drops.DropContext;
import com.alfgoto.rune.gameplay.drops.DropPipeline;
import com.alfgoto.rune.gameplay.drops.DropsModule;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Allay Collector (docs/allay.md, D35), Epic, Player or armor. Every <b>block drop</b> and <b>mob drop</b> within X
 * blocks of the Allay goes to your inventory; X = the Rank value. Never items a player threw: block drops come from
 * {@link DropPipeline} (Route stage) and mob drops from the death event, so a thrown item is never seen. Inventory
 * full: the rest stays on the ground. Numbers: config {@code runes.allay_collector}.
 */
@AutoService(RuneModule.class)
public final class AllayCollectorModule implements RuneModule {

    static final String ID = "allay_collector";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, AllayModule.class, DropsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model: the Allay Rune look is a design ticket (docs/allay.md).
                .model("ore_sense")
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.PLAYER, Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS))
                .look(RuneLook.ALLAY)
                .register();
        if (registered.isEmpty()) {
            return;
        }
        Collector collector = new Collector(ctx.get(ActiveEffects.class), ctx.get(AllayService.class));
        ctx.get(DropPipeline.class).register(DropPipeline.Stage.ROUTE, collector::blockDrops);
        ctx.listen(collector);
    }

    /** Finds the collecting Allays and pulls the drops near them. */
    static final class Collector implements Listener {

        private final ActiveEffects effects;
        private final AllayService allay;

        Collector(ActiveEffects effects, AllayService allay) {
            this.effects = effects;
            this.allay = allay;
        }

        /** The player whose Allay is within range of {@code at} ({@code first} is tried first), or null. */
        private Player owner(Location at, Player first) {
            if (first != null && collects(first, at)) {
                return first;
            }
            for (Player player : at.getWorld().getPlayers()) {
                if (player != first && collects(player, at)) {
                    return player;
                }
            }
            return null;
        }

        private boolean collects(Player player, Location at) {
            // Copies share one Allay, so the reach is the largest copy, not the sum.
            double radius = effects.sources(player).stream()
                    .filter(source -> source.effectId().equals(ID))
                    .mapToDouble(Stacking.Source::value)
                    .max()
                    .orElse(0);
            if (radius <= 0) {
                return false;
            }
            Allay pet = allay.allayOf(player).orElse(null);
            if (pet == null || pet.getWorld() != at.getWorld()) {
                return false;
            }
            Location home = pet.getLocation();
            return AllayCollectorRange.within(
                    at.getX() - home.getX(), at.getY() - home.getY(), at.getZ() - home.getZ(), radius);
        }

        /** Route step: the block's drops go to the owner of a close Allay (Allay breaks are already routed). */
        void blockDrops(DropContext context) {
            if (context.event().getItems().isEmpty()) {
                return;
            }
            Location at = context.event().getBlock().getLocation().add(0.5, 0.5, 0.5);
            Player owner = owner(at, context.player());
            if (owner != null) {
                MagnetListener.pull(owner.getInventory(), context.event().getItems().iterator(), true);
            }
        }

        /** Mob drops: what fits leaves the drop list; what does not fit stays on the ground. */
        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onMobDeath(EntityDeathEvent event) {
            if (event.getEntity() instanceof Player || event.getDrops().isEmpty()) {
                return;
            }
            Location at = event.getEntity().getLocation();
            Player owner = owner(at, event.getEntity().getKiller());
            if (owner == null) {
                return;
            }
            for (Iterator<ItemStack> it = event.getDrops().iterator(); it.hasNext(); ) {
                Map<Integer, ItemStack> left = owner.getInventory().addItem(it.next());
                if (left.isEmpty()) {
                    it.remove();
                } else {
                    ItemStack rest = left.values().iterator().next();
                    it.remove();
                    at.getWorld().dropItemNaturally(at, rest);
                }
            }
        }
    }
}
