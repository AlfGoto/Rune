package com.alfgoto.rune.gameplay.altar;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.combat.RewardlessMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Every Cursed Altar, at most one per world (docs/cursed-runes/cursed-altar.md): when one appears, what paying costs,
 * the waves, the reward and the end. Driven by {@link #tick} once a second.
 */
final class CursedAltars {

    /** First tick of night and of the morning in a Minecraft day. */
    private static final long NIGHT_START = 13000;

    private static final long NIGHT_END = 23000;
    private static final int SPOT_TRIES = 10;
    /** A spot this far above or below the player is not "near" them (they are in a cave under it). */
    private static final int MAX_HEIGHT_GAP = 12;

    private static final String LAYER = "cursed_altar";

    private final AltarSettings settings;
    private final ToDoubleFunction<Location> dangerAt;
    private final AltarSpots spots;
    private final AttributeLayers layers;
    private final Consumer<Player> reward;
    /** Stops a wave mob despawning far from players. Passed in: MockBukkit lacks the call. */
    private final Consumer<Mob> neverDespawn;

    private final RandomGenerator random;

    private final Map<UUID, CursedAltar> altars = new HashMap<>();
    /** The last night each world rolled for an altar. */
    private final Map<UUID, Long> rolledNight = new HashMap<>();
    /** Worlds whose night has an altar that did not appear yet. */
    private final Map<UUID, Boolean> pending = new HashMap<>();

    CursedAltars(
            AltarSettings settings,
            ToDoubleFunction<Location> dangerAt,
            AltarSpots spots,
            AttributeLayers layers,
            Consumer<Player> reward,
            Consumer<Mob> neverDespawn,
            RandomGenerator random) {
        this.settings = settings;
        this.dangerAt = dangerAt;
        this.spots = spots;
        this.layers = layers;
        this.reward = reward;
        this.neverDespawn = neverDespawn;
        this.random = random;
    }

    static boolean isNight(World world) {
        long time = world.getTime();
        return time >= NIGHT_START && time < NIGHT_END;
    }

    Optional<CursedAltar> in(World world) {
        return Optional.ofNullable(altars.get(world.getUID()));
    }

    /** Puts the night's altar near {@code player}, when this night has one and the place is right. */
    void tryAppear(Player player) {
        World world = player.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL || !isNight(world) || player.isDead()) {
            return;
        }
        UUID id = world.getUID();
        long night = world.getFullTime() / 24000;
        Long rolled = rolledNight.put(id, night);
        if (rolled == null || rolled != night) {
            pending.put(id, random.nextDouble() < settings.nightChance());
        }
        if (!pending.getOrDefault(id, false) || altars.containsKey(id)) {
            return;
        }
        Location from = player.getLocation();
        for (int i = 0; i < SPOT_TRIES; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = settings.spawnMin() + random.nextDouble() * (settings.spawnMax() - settings.spawnMin());
            Location spot = spots.surface(
                            world,
                            (int) Math.floor(from.getX() + Math.cos(angle) * distance),
                            (int) Math.floor(from.getZ() + Math.sin(angle) * distance))
                    .orElse(null);
            if (spot == null
                    || Math.abs(spot.getY() - from.getY()) > MAX_HEIGHT_GAP
                    || dangerAt.applyAsDouble(spot) < settings.minDanger()) {
                continue;
            }
            appear(spot);
            pending.put(id, false);
            tell(player, "rune.altar.appear", "A Cursed Altar rises nearby.");
            EffectUsedEvent.fire(player, "cursed_altar_appear", spot, List.of(), 0);
            return;
        }
    }

    /** Puts an altar at {@code spot}, in place of the one of that world. No night or Danger Level check. */
    CursedAltar appear(Location spot) {
        in(spot.getWorld()).ifPresent(this::remove);
        CursedAltar altar = new CursedAltar(spot.clone());
        altar.seenNight = isNight(spot.getWorld());
        altar.model.addAll(AltarModel.show(altar.spot));
        altars.put(spot.getWorld().getUID(), altar);
        return altar;
    }

    /** The altar this entity is part of. */
    Optional<CursedAltar> of(Entity entity) {
        return altars.values().stream().filter(a -> a.model.contains(entity)).findFirst();
    }

    /** A right-click on the altar: pays with blood and joins the fight. */
    void pay(CursedAltar altar, Player player) {
        if (player.isDead()
                || player.getGameMode() == GameMode.SPECTATOR
                || altars.get(altar.spot.getWorld().getUID()) != altar) {
            return;
        }
        if (altar.payers.contains(player.getUniqueId())) {
            tell(player, "rune.altar.already_paid", "You already paid this altar.");
            return;
        }
        if (altar.wave >= settings.waves().size()) {
            tell(player, "rune.altar.too_late", "Too late: the last wave is on.");
            return;
        }
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        double cost = (max == null ? 20 : max.getValue()) * settings.healthCost();
        if (player.getHealth() <= cost) {
            tell(player, "rune.altar.too_weak", "You are too weak to pay: you need more than half your health.");
            return;
        }
        player.setHealth(player.getHealth() - cost);
        altar.payers.add(player.getUniqueId());
        tell(player, "rune.altar.paid", "The altar takes your blood.");
        EffectUsedEvent.fire(player, "cursed_altar_pay", player.getLocation(), List.of(), 0);
        if (!altar.fighting()) {
            nextWave(altar);
        }
    }

    /** Once a second: dawn, players gone, mobs lost, next wave, reward. */
    void tick() {
        for (CursedAltar altar : List.copyOf(altars.values())) {
            World world = altar.spot.getWorld();
            altar.seenNight |= isNight(world);
            if (!altar.fighting()) {
                if (altar.seenNight && !isNight(world)) {
                    remove(altar);
                } else {
                    redraw(altar);
                }
                continue;
            }
            List<Player> present = present(altar);
            if (present.isEmpty()) {
                breakDown(altar);
                continue;
            }
            redraw(altar);
            EffectUsedEvent.fire(present.get(0), "cursed_altar_glow", altar.spot, List.of(), 0);
            if (keepMobs(altar, present) && altar.mobs.isEmpty()) {
                if (altar.wave < settings.waves().size()) {
                    nextWave(altar);
                } else {
                    win(altar, present);
                }
            }
        }
    }

    /** The payers who are alive and close enough. */
    private List<Player> present(CursedAltar altar) {
        List<Player> present = new ArrayList<>();
        for (UUID id : altar.payers) {
            Player player = Bukkit.getPlayer(id);
            if (player != null
                    && player.isOnline()
                    && !player.isDead()
                    && player.getGameMode() != GameMode.SPECTATOR
                    && isClose(player, altar)) {
                present.add(player);
            }
        }
        return present;
    }

    private boolean isClose(Player player, CursedAltar altar) {
        return player.getWorld().equals(altar.spot.getWorld())
                && player.getLocation().distance(altar.spot) <= settings.leaveDistance();
    }

    /** A payer died, quit or left the world. Nobody left = the altar breaks. */
    void leave(Player player) {
        for (CursedAltar altar : List.copyOf(altars.values())) {
            if (altar.payers.remove(player.getUniqueId()) && altar.payers.isEmpty()) {
                breakDown(altar);
            }
        }
    }

    /** A mob of a wave died. */
    void died(UUID mob) {
        altars.values().forEach(altar -> altar.mobs.remove(mob));
    }

    /** A chunk unloads: a fight breaks; a waiting altar is hidden until its chunk is back. */
    void unload(Chunk chunk) {
        for (CursedAltar altar : List.copyOf(altars.values())) {
            if (!altar.spot.getWorld().equals(chunk.getWorld())
                    || altar.spot.getBlockX() >> 4 != chunk.getX()
                    || altar.spot.getBlockZ() >> 4 != chunk.getZ()) {
                continue;
            }
            if (altar.fighting()) {
                breakDown(altar);
            } else {
                hide(altar);
            }
        }
    }

    /** Removes every altar and mob (plugin stop). */
    void removeAll() {
        List.copyOf(altars.values()).forEach(this::remove);
    }

    private void redraw(CursedAltar altar) {
        if (!altar.model.isEmpty() && altar.model.stream().allMatch(Entity::isValid)) {
            return;
        }
        if (altar.spot.getWorld().isChunkLoaded(altar.spot.getBlockX() >> 4, altar.spot.getBlockZ() >> 4)) {
            hide(altar);
            altar.model.addAll(AltarModel.show(altar.spot));
        }
    }

    private void hide(CursedAltar altar) {
        altar.model.forEach(Entity::remove);
        altar.model.clear();
    }

    private void remove(CursedAltar altar) {
        altars.remove(altar.spot.getWorld().getUID(), altar);
        hide(altar);
        altar.mobs.values().forEach(wave -> wave.mob().remove());
        altar.mobs.clear();
        altar.payers.clear();
    }

    private void breakDown(CursedAltar altar) {
        // Those near it, and the payers who walked away.
        @Nullable Player witness = null;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isClose(player, altar) || altar.payers.contains(player.getUniqueId())) {
                tell(player, "rune.altar.broke", "The Cursed Altar breaks. No reward.");
                witness = player;
            }
        }
        remove(altar);
        if (witness != null) {
            EffectUsedEvent.fire(witness, "cursed_altar_break", altar.spot, List.of(), 0);
        }
    }

    private void win(CursedAltar altar, List<Player> winners) {
        remove(altar);
        for (Player player : winners) {
            reward.accept(player);
            tell(player, "rune.altar.won", "The altar gives you a Cursed Cache.");
        }
        EffectUsedEvent.fire(winners.get(0), "cursed_altar_won", altar.spot, List.of(), 0);
    }

    private void nextWave(CursedAltar altar) {
        altar.wave++;
        List<Player> present = present(altar);
        for (Player player : present) {
            player.sendMessage(Component.translatable(
                            "rune.altar.wave",
                            "Cursed Altar: wave %s of %s",
                            Component.text(altar.wave),
                            Component.text(settings.waves().size()))
                    .color(NamedTextColor.DARK_RED));
        }
        if (!present.isEmpty()) {
            EffectUsedEvent.fire(present.get(0), "cursed_altar_wave", altar.spot, List.of(), 0);
        }
        for (EntityType type : settings.waves().get(altar.wave - 1)) {
            if (!spawn(altar, type)) {
                breakDown(altar); // Peaceful, or another plugin refuses the mob: never a free reward.
                return;
            }
        }
    }

    /**
     * Brings back a mob that vanished without dying or strayed, and points the idle ones at a payer. False when the
     * altar had to break.
     */
    private boolean keepMobs(CursedAltar altar, List<Player> present) {
        for (CursedAltar.WaveMob wave : List.copyOf(altar.mobs.values())) {
            Mob mob = wave.mob();
            if (!mob.isValid()) {
                altar.mobs.remove(mob.getUniqueId());
                mob.remove();
                if (!spawn(altar, wave.type())) {
                    breakDown(altar);
                    return false;
                }
                continue;
            }
            if (mob.getLocation().distance(altar.spot) > settings.leaveDistance() / 2) {
                mob.teleport(around(altar));
            }
            if (mob.getTarget() == null) {
                mob.setTarget(present.get(random.nextInt(present.size())));
            }
        }
        return true;
    }

    /** A free spot 4 to 8 blocks around the altar; just above it when there is none. */
    private Location around(CursedAltar altar) {
        for (int i = 0; i < SPOT_TRIES; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 4 + random.nextDouble() * 4;
            Optional<Location> spot =
                    spots.near(altar.spot.clone().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
            if (spot.isPresent()) {
                return spot.get();
            }
        }
        return altar.spot.clone().add(0, 2, 0);
    }

    private boolean spawn(CursedAltar altar, EntityType type) {
        Location at = around(altar);
        if (at.getWorld().getDifficulty() == Difficulty.PEACEFUL) {
            return false; // The server removes hostile mobs: they would come back forever.
        }
        // randomizeData false: no jockey or chicken mount, which would be left behind.
        Entity spawned = at.getWorld().spawn(at, type.getEntityClass(), false, this::prepare);
        if (!(spawned instanceof Mob mob) || !mob.isValid()) {
            spawned.remove();
            return false;
        }
        neverDespawn.accept(mob); // A despawned one would come back at full health.
        equip(mob, type);
        boost(mob, Attribute.MAX_HEALTH, settings.healthBonus());
        boost(mob, Attribute.ATTACK_DAMAGE, settings.damageBonus());
        AttributeInstance health = mob.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) {
            mob.setHealth(health.getValue());
        }
        altar.mobs.put(mob.getUniqueId(), new CursedAltar.WaveMob(mob, type));
        return true;
    }

    private void prepare(Entity entity) {
        entity.setPersistent(false);
        RewardlessMobs.mark(entity);
        if (entity instanceof Zombie zombie) {
            zombie.setAdult();
            AttributeInstance reinforcements = zombie.getAttribute(Attribute.SPAWN_REINFORCEMENTS);
            if (reinforcements != null) {
                reinforcements.setBaseValue(0); // A called mob would pay rewards.
            }
        }
    }

    private void boost(Mob mob, Attribute attribute, double amount) {
        if (mob.getAttribute(attribute) != null) {
            layers.set(mob, attribute, LAYER, amount, Operation.MULTIPLY_SCALAR_1);
        }
    }

    private static void equip(Mob mob, EntityType type) {
        Material weapon =
                switch (type) {
                    case SKELETON, STRAY -> Material.BOW;
                    case VINDICATOR -> Material.IRON_AXE;
                    case WITHER_SKELETON -> Material.STONE_SWORD;
                    default -> null;
                };
        EntityEquipment equipment = mob.getEquipment();
        if (weapon != null && equipment != null) {
            equipment.setItemInMainHand(new ItemStack(weapon));
        }
    }

    private static void tell(Player player, String key, String fallback) {
        player.sendMessage(Component.translatable(key, fallback).color(NamedTextColor.DARK_RED));
    }
}
