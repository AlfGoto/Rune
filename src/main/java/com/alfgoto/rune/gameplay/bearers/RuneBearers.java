package com.alfgoto.rune.gameplay.bearers;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.danger.DangerLevel;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Text;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Rune Bearers (docs/rune-bearers.md): rare hostile mobs that carry a Rune. Other modules add what a Rune does with
 * {@link #add}. The Rune id and Rank are saved on the mob; the floating Rune is never saved and is removed as soon as
 * the mob is gone.
 */
public final class RuneBearers {

    static final String EFFECT_ID = "rune_bearer";
    private static final int SPIN_TICKS = 10;

    private static final NamespacedKey RUNE = new NamespacedKey(Text.NAMESPACE, "bearer_rune");
    private static final NamespacedKey RANK = new NamespacedKey(Text.NAMESPACE, "bearer_rank");
    private static final NamespacedKey HEALTH = new NamespacedKey(Text.NAMESPACE, "bearer_health");
    private static final NamespacedKey WARNED = new NamespacedKey(Text.NAMESPACE, "bearer_warned");

    /** A loaded Bearer. */
    private static final class Tracked {
        final Mob mob;
        @Nullable ItemDisplay display;
        int wait;
        int age;

        Tracked(Mob mob) {
            this.mob = mob;
        }
    }

    private final BearerSettings settings;
    private final DangerLevel danger;
    private final RuneRegistry runes;
    private final AttributeLayers layers;
    private final Random random;
    private final Map<String, BearerAbility> abilities = new LinkedHashMap<>();
    private final Map<UUID, Tracked> tracked = new HashMap<>();
    private long lastBeat = -1;

    public RuneBearers(
            BearerSettings settings,
            DangerLevel danger,
            RuneRegistry runes,
            AttributeLayers layers,
            Random random) {
        this.settings = settings;
        this.danger = danger;
        this.runes = runes;
        this.layers = layers;
        this.random = random;
    }

    /** Adds what a Rune does on a Bearer. One ability per Rune. */
    public void add(BearerAbility ability) {
        if (abilities.putIfAbsent(ability.runeId(), ability) != null) {
            throw new IllegalStateException("Two Bearer abilities for " + ability.runeId());
        }
    }

    public Optional<BearerAbility> ability(String runeId) {
        return Optional.ofNullable(abilities.get(runeId));
    }

    /** The Rune ids that have an ability. */
    public List<String> runeIds() {
        return List.copyOf(abilities.keySet());
    }

    public static boolean isBearer(Entity entity) {
        return entity.getPersistentDataContainer().has(RUNE, PersistentDataType.STRING);
    }

    /** The Rune id of a Bearer, or empty. */
    public static Optional<String> runeOf(Entity entity) {
        return Optional.ofNullable(entity.getPersistentDataContainer().get(RUNE, PersistentDataType.STRING));
    }

    /** The Rank of a Bearer, 0 for any other entity. */
    public static int rankOf(Entity entity) {
        return entity.getPersistentDataContainer().getOrDefault(RANK, PersistentDataType.INTEGER, 0);
    }

    /** Rolls a natural hostile spawn: it may become a Bearer. Never ask for a spawner, egg or command mob. */
    public boolean roll(Mob mob) {
        if (!(mob instanceof Enemy)
                || mob instanceof Boss
                || IgnoredMobs.isIgnored(mob)
                || isBearer(mob)
                || settings.never().contains(mob.getType().name().toLowerCase(Locale.ROOT))) {
            return false;
        }
        DangerLevel.Breakdown spot = danger.at(mob.getLocation());
        double chance = settings.chance(spot.dimension(), spot.total());
        if (chance <= 0 || random.nextDouble() >= chance || bearerNear(mob)) {
            return false;
        }
        List<BearerAbility> pool = new ArrayList<>();
        for (BearerAbility ability : abilities.values()) {
            if (ability.canCarry(mob) && runes.find(ability.runeId()).isPresent()) {
                pool.add(ability);
            }
        }
        if (pool.isEmpty()) {
            return false;
        }
        make(mob, pool.get(random.nextInt(pool.size())), settings.rank(spot.dimension(), spot.total()));
        return true;
    }

    private boolean bearerNear(Mob mob) {
        double limit = settings.spacing() * settings.spacing();
        return tracked.values().stream()
                .anyMatch(other -> !other.mob.isDead()
                        && other.mob.getWorld().equals(mob.getWorld())
                        && other.mob.getLocation().distanceSquared(mob.getLocation()) <= limit);
    }

    /** Makes {@code mob} a Bearer, without any chance or distance rule. The Rank is capped to the Rune's Max Rank. */
    public void make(Mob mob, BearerAbility ability, int rank) {
        Rune rune = runes.get(ability.runeId());
        int capped = Math.max(1, Math.min(rank, rune.maxRank().orElse(rank)));
        var data = mob.getPersistentDataContainer();
        data.set(RUNE, PersistentDataType.STRING, ability.runeId());
        data.set(RANK, PersistentDataType.INTEGER, capped);
        mob.setGlowing(true);
        mob.customName(Text.translatable(
                "rune.bearer.name",
                "%s · %s %s",
                Component.translatable(mob.getType().translationKey()),
                Text.translatable(rune.item().translationKey(), rune.item().fallbackName()),
                Component.translatable("enchantment.level." + capped)));
        mob.setCustomNameVisible(true);
        boost(mob);
        AttributeInstance health = mob.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) {
            mob.setHealth(health.getValue());
        }
        // The floating Rune comes with the next beat: the mob is not in the world yet during its spawn event.
        tracked.put(mob.getUniqueId(), new Tracked(mob));
    }

    private void boost(Mob mob) {
        layers.set(mob, Attribute.MAX_HEALTH, EFFECT_ID, settings.health() - 1, Operation.MULTIPLY_SCALAR_1);
        if (!isBaby(mob)) {
            layers.set(mob, Attribute.SCALE, EFFECT_ID, settings.scale() - 1, Operation.MULTIPLY_SCALAR_1);
        }
    }

    private static boolean isBaby(Mob mob) {
        return mob instanceof Ageable ageable && !ageable.isAdult()
                || mob instanceof Zombie zombie && !zombie.isAdult();
    }

    /** A saved mob is loaded again: if it is a Bearer, it gets its health back and is tracked. */
    public void load(Entity entity) {
        if (!(entity instanceof Mob mob) || !isBearer(mob) || tracked.containsKey(mob.getUniqueId())) {
            return;
        }
        // Attribute layers are not saved: set them again, then give back the health the low maximum cut.
        boost(mob);
        Double saved = mob.getPersistentDataContainer().get(HEALTH, PersistentDataType.DOUBLE);
        AttributeInstance max = mob.getAttribute(Attribute.MAX_HEALTH);
        if (saved != null && max != null && saved > 0) {
            mob.setHealth(Math.min(saved, max.getValue()));
        }
        tracked.put(mob.getUniqueId(), new Tracked(mob));
    }

    /** The mob is about to be saved: remember its health and remove everything that is not saved with it. */
    public void unload(Entity entity) {
        Tracked bearer = tracked.remove(entity.getUniqueId());
        if (bearer != null) {
            bearer.mob.getPersistentDataContainer().set(HEALTH, PersistentDataType.DOUBLE, bearer.mob.getHealth());
            strip(bearer);
        }
    }

    /** The mob is gone for good (death): removes its floating Rune. */
    public void forget(Entity entity) {
        Tracked bearer = tracked.remove(entity.getUniqueId());
        if (bearer != null) {
            strip(bearer);
        }
    }

    /** A Bearer turns into another mob (zombie to drowned): the new one stays a Bearer if it can. */
    public void transform(Entity from, Entity to) {
        String runeId = runeOf(from).orElse(null);
        if (runeId == null) {
            return;
        }
        int rank = rankOf(from);
        forget(from);
        BearerAbility ability = abilities.get(runeId);
        if (ability != null && to instanceof Mob mob && ability.canCarry(mob)) {
            make(mob, ability, rank);
        }
    }

    /** Server stop. */
    public void unloadAll() {
        List.copyOf(tracked.values()).forEach(bearer -> unload(bearer.mob));
    }

    /** The first time a Bearer targets a player: one low warning sound. */
    public void targeted(Entity mob, Player player) {
        if (isBearer(mob) && !mob.getPersistentDataContainer().has(WARNED, PersistentDataType.BYTE)) {
            mob.getPersistentDataContainer().set(WARNED, PersistentDataType.BYTE, (byte) 1);
            EffectUsedEvent.fire(player, "rune_bearer_warn", mob.getLocation(), List.of(), 0);
        }
    }

    /** One tick for every loaded Bearer. The Heartbeat calls it once per player: only the first call counts. */
    public void beat(long tick) {
        if (tick == lastBeat) {
            return;
        }
        lastBeat = tick;
        for (Tracked bearer : List.copyOf(tracked.values())) {
            Mob mob = bearer.mob;
            // Despawned or removed by anything: its floating Rune goes too.
            if (!mob.isValid() || mob.isDead()) {
                tracked.remove(mob.getUniqueId());
                strip(bearer);
                continue;
            }
            String runeId = runeOf(mob).orElse("");
            Rune rune = runes.find(runeId).orElse(null);
            if (rune == null) {
                continue;
            }
            show(bearer, rune);
            BearerAbility ability = abilities.get(runeId);
            if (ability != null && --bearer.wait <= 0) {
                bearer.wait = ability.periodTicks();
                ability.act(mob, rankOf(mob));
            }
        }
    }

    /** Keeps the floating Rune above the head, turning, and the glow in the Rarity colour. */
    private void show(Tracked bearer, Rune rune) {
        Mob mob = bearer.mob;
        ItemDisplay display = bearer.display;
        if (display == null || !display.isValid()) {
            display = mob.getWorld().spawn(mob.getLocation(), ItemDisplay.class, shown -> {
                shown.setPersistent(false);
                shown.setItemStack(runes.create(rune, rankOf(mob)));
                shown.setTransformation(spin(0));
                shown.setInterpolationDuration(SPIN_TICKS);
            });
            bearer.display = display;
            bearer.age = 0;
            team(rune).addEntry(mob.getUniqueId().toString());
        }
        if (display.getVehicle() == null) {
            mob.addPassenger(display);
        }
        if (++bearer.age % SPIN_TICKS == 0) {
            display.setInterpolationDelay(0);
            display.setTransformation(spin(bearer.age / SPIN_TICKS));
        }
    }

    /** One eighth of a turn per step, above the name tag. */
    private static Transformation spin(int step) {
        return new Transformation(
                new Vector3f(0, 0.9f, 0),
                new AxisAngle4f((float) (step % 8 * Math.PI / 4), 0, 1, 0),
                new Vector3f(0.6f, 0.6f, 0.6f),
                new AxisAngle4f());
    }

    /** The team that gives the glow its colour: one per Rarity. */
    private static Team team(Rune rune) {
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        // Kept short: team names were once capped at 16 characters.
        String name = "rb_" + rune.rarity().id();
        Team team = board.getTeam(name);
        if (team == null) {
            team = board.registerNewTeam(name);
            team.color(NamedTextColor.nearestTo(rune.rarity().color()));
        }
        return team;
    }

    private void strip(Tracked bearer) {
        BearerAbility ability = runeOf(bearer.mob).map(abilities::get).orElse(null);
        if (ability != null) {
            ability.onRemoved(bearer.mob);
        }
        if (bearer.display == null) {
            return;
        }
        bearer.display.remove();
        bearer.display = null;
        runeOf(bearer.mob)
                .flatMap(runes::find)
                .ifPresent(rune -> team(rune).removeEntry(bearer.mob.getUniqueId().toString()));
    }

    /** The floating Rune of a loaded Bearer, or empty. */
    public Optional<ItemDisplay> displayOf(Entity mob) {
        return Optional.ofNullable(tracked.get(mob.getUniqueId())).map(bearer -> bearer.display);
    }
}
