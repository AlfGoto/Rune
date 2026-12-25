package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.text.Text;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Mobs raised by the Necromancer Rune (docs/cursed-runes/necromancer.md). An <b>ally</b> fights for a player: it is also
 * an {@link IgnoredMobs} mob, so <b>every picker that skips ignored mobs (Zap, Turret, Blade Orbit, Homing, Allay,
 * Veinstrike...) skips it by itself</b>. A <b>traitor</b> is a risen mob against its owner: a normal target. Both pay
 * nothing ({@link RewardlessMobs}). Tags are on the entity, so a restart can find and remove them.
 */
public final class RisenMobs {

    private static final NamespacedKey OWNER = new NamespacedKey(Text.NAMESPACE, "risen_owner");
    private static final NamespacedKey TRAITOR = new NamespacedKey(Text.NAMESPACE, "risen_traitor");

    private RisenMobs() {}

    /** Tags {@code mob} as a risen ally of {@code owner}. */
    public static void markAlly(Entity mob, UUID owner) {
        mob.getPersistentDataContainer().set(OWNER, PersistentDataType.STRING, owner.toString());
        IgnoredMobs.mark(mob);
        RewardlessMobs.mark(mob);
    }

    /** Tags {@code mob} as a traitor risen against {@code owner}. */
    public static void markTraitor(Entity mob, UUID owner) {
        PersistentDataContainer data = mob.getPersistentDataContainer();
        data.set(OWNER, PersistentDataType.STRING, owner.toString());
        data.set(TRAITOR, PersistentDataType.BYTE, (byte) 1);
        RewardlessMobs.mark(mob);
    }

    /** True for a risen mob on the side of the players (never a traitor). */
    public static boolean isAlly(Entity entity) {
        return isRisen(entity) && !isTraitor(entity);
    }

    public static boolean isTraitor(Entity entity) {
        return entity.getPersistentDataContainer().has(TRAITOR, PersistentDataType.BYTE);
    }

    /** True for any risen mob, ally or traitor. */
    public static boolean isRisen(Entity entity) {
        return entity.getPersistentDataContainer().has(OWNER, PersistentDataType.STRING);
    }

    /** The player a risen mob belongs to (or betrays). */
    public static Optional<UUID> ownerOf(Entity entity) {
        String raw = entity.getPersistentDataContainer().get(OWNER, PersistentDataType.STRING);
        try {
            return raw == null ? Optional.empty() : Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
