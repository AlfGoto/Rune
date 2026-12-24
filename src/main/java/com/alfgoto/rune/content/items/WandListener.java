package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.durability.Unbreaking;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

/**
 * A plain right-click with a wand fires its {@link LaserShot}: the wand's damage (with the damage % of its Runes),
 * its Trait range, in the colour of its Rarity. The wait between shots is 1 / its Attack Speed, shortened by the
 * Attack Speed Rune. Sneak + right-click stays for Active Runes. The Laser Rune does nothing on a wand (Q22).
 * Multishot adds beams ({@link WandBeams}): still one shot, so one cooldown and one durability.
 */
final class WandListener implements Listener {

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final CooldownService cooldowns;
    private final LaserShot laser;
    private final RuneConfig config;

    WandListener(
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
        if (player.isSneaking()) {
            return;
        }
        ItemStack weapon = player.getInventory().getItemInMainHand();
        Optional<RuneItem> item = items.of(weapon);
        Optional<ToolStats> stats = item.flatMap(items::toolStats);
        if (stats.isEmpty() || stats.get().kind() != ToolKind.WAND) {
            return;
        }
        event.setUseItemInHand(Event.Result.DENY);
        if (action == Action.RIGHT_CLICK_BLOCK
                && event.getClickedBlock() != null
                && event.getClickedBlock().getType().isInteractable()) {
            return;
        }
        if (BrokenToolListener.isBroken(weapon.getItemMeta(), item.get())) {
            return;
        }
        var sources = effects.tool(player);
        WandBeams shot = WandBeams.of(config, sources);
        String key = WandsModule.RANGE_EFFECT;
        if (shot.range() <= 0 || cooldowns.blocked(player, key, weapon)) {
            return;
        }
        WeaponStats total = WeaponStats.of(stats.get(), sources);
        cooldowns.start(player, key, 1 / Math.max(0.01, total.attackSpeed()));
        List<LaserShot.Beam> beams =
                shot.fire(laser, player, WandsModule.lookId(item.get().rarity()), total.damage());
        Bukkit.getPluginManager().callEvent(new WandShotEvent(player, beams));
        useDurability(weapon, Stacking.total(Unbreaking.ID, sources));
    }

    /** Each shot costs 1 durability, less with Unbreaking. The last shot leaves the wand Broken (0 durability), it never disappears. */
    private void useDurability(ItemStack weapon, double unbreakingPercent) {
        int wear = Unbreaking.damage(1, unbreakingPercent, ThreadLocalRandom.current()::nextDouble);
        if (wear <= 0 || !(weapon.getItemMeta() instanceof Damageable meta) || !meta.hasMaxDamage()) {
            return;
        }
        meta.setDamage(Math.min(meta.getMaxDamage(), meta.getDamage() + wear));
        weapon.setItemMeta(meta);
        if (meta.getDamage() >= meta.getMaxDamage()) {
            items.redraw(weapon);
        }
    }
}
