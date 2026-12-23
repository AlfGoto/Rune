package com.alfgoto.rune.gameplay.quests;

import com.alfgoto.rune.foundations.registry.Identified;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.text.Text;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The kind of objective a Quest asks for, owned by one Job: an id and a base size.
 * The Quest Tier multiplies the base size. Jobs only declare these; Tiers and drawing are shared.
 */
public final class QuestType implements Identified {

    private final String id;
    private final Job job;
    private final int baseSize;
    private final QuestObjective objective;
    private final QuestAction action;
    private final Function<JobActionEvent, String> distinct;
    private final IntSupplier maxSize;
    private final QuestIcon icon;
    private final Function<Rarity, String> nameValue;
    private final ToIntFunction<JobActionEvent> amount;
    private final Predicate<Player> drawnFor;
    private final Variants variants;

    /** The values one Quest of a Type can ask for, and which of them a player can be given. */
    private record Variants(List<String> ids, BiPredicate<Player, String> offered) {
        static final Variants NONE = new Variants(List.of(), (player, id) -> true);
    }

    /** A Quest Type where every Job Action of the Job counts. */
    public QuestType(String id, Job job, int baseSize) {
        this(id, job, baseSize, QuestObjective.ANY);
    }

    /** A Quest Type where only the Job Actions accepted by {@code objective} count. */
    public QuestType(String id, Job job, int baseSize, QuestObjective objective) {
        this(id, job, baseSize, objective, QuestAction.BLOCK, null, () -> Integer.MAX_VALUE, null, null,
                event -> 1, null, Variants.NONE);
    }

    private QuestType(
            String id,
            Job job,
            int baseSize,
            QuestObjective objective,
            QuestAction action,
            Function<JobActionEvent, String> distinct,
            IntSupplier maxSize,
            QuestIcon icon,
            Function<Rarity, String> nameValue,
            ToIntFunction<JobActionEvent> amount,
            Predicate<Player> drawnFor,
            Variants variants) {
        this.action = Objects.requireNonNull(action, "action");
        this.distinct = distinct;
        this.maxSize = maxSize;
        this.icon = icon;
        this.nameValue = nameValue;
        this.amount = Objects.requireNonNull(amount, "amount");
        this.drawnFor = drawnFor;
        this.variants = variants;
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Quest Type id must not be blank");
        }
        if (baseSize < 1) {
            throw new IllegalArgumentException("Base size must be 1 or more, got " + baseSize);
        }
        this.id = id;
        this.job = Objects.requireNonNull(job, "job");
        this.baseSize = baseSize;
        this.objective = Objects.requireNonNull(objective, "objective");
    }

    /** The same Quest Type, counting {@code action} instead of block breaks (felled or grown trees). */
    public QuestType counting(QuestAction action) {
        return new QuestType(
                id, job, baseSize, objective, action, distinct, maxSize, icon, nameValue, amount, drawnFor, variants);
    }

    /** The same Quest Type, shown in the Quests menu as a vanilla item. Every Quest Type should declare an icon. */
    public QuestType shownAs(Material material) {
        return new QuestType(id, job, baseSize, objective, action, distinct, maxSize, QuestIcon.of(material),
                nameValue, amount, drawnFor, variants);
    }

    /** The same Quest Type, shown in the Quests menu as the Rune item {@code itemId} (e.g. a Rune Tool). */
    public QuestType shownAsRuneItem(String itemId) {
        return new QuestType(id, job, baseSize, objective, action, distinct, maxSize, QuestIcon.ofRuneItem(itemId),
                nameValue, amount, drawnFor, variants);
    }

    /** The icon of this Quest Type in the Quests menu, or null (the menu then shows the Tier dye). */
    public QuestIcon icon() {
        return icon;
    }

    /**
     * The same Quest Type, where an action only counts the first time its {@code key} is seen in this Quest
     * (a null key never counts). Used by Variety: "5 different wood types".
     */
    public QuestType distinctBy(Function<JobActionEvent, String> key) {
        return new QuestType(id, job, baseSize, objective, action, Objects.requireNonNull(key, "key"), maxSize, icon,
                nameValue, amount, drawnFor, variants);
    }

    /** The same Quest Type, with a target never above {@code maxSize} (e.g. only 12 wood types exist). */
    public QuestType cappedAt(int maxSize) {
        if (maxSize < 1) {
            throw new IllegalArgumentException("Max size must be 1 or more, got " + maxSize);
        }
        return cappedAt(() -> maxSize);
    }

    /**
     * Same, with a cap read each time it is needed, for a number other modules fill after this Quest Type is
     * registered (the kinds of fish).
     */
    public QuestType cappedAt(IntSupplier maxSize) {
        return new QuestType(id, job, baseSize, objective, action, distinct,
                Objects.requireNonNull(maxSize, "maxSize"), icon, nameValue, amount, drawnFor, variants);
    }

    /**
     * The same Quest Type, whose translated name has one {@code %s}, filled with {@code value} of the Quest Tier
     * (Distance: "Kill from 15+ blocks"). Show the name with {@link Quest#name()}.
     */
    public QuestType namedWith(Function<Rarity, String> value) {
        return new QuestType(id, job, baseSize, objective, action, distinct, maxSize, icon,
                Objects.requireNonNull(value, "value"), amount, drawnFor, variants);
    }

    /**
     * The same Quest Type, where one action adds {@code amount} to the progress instead of 1 (e.g. the blocks of
     * a movement). An amount under 1 counts nothing.
     */
    public QuestType measuredBy(ToIntFunction<JobActionEvent> amount) {
        return new QuestType(id, job, baseSize, objective, action, distinct, maxSize, icon, nameValue,
                Objects.requireNonNull(amount, "amount"), drawnFor, variants);
    }

    /** How much one accepted action adds to the progress. */
    public int amount(JobActionEvent event) {
        return amount.applyAsInt(event);
    }

    /**
     * The same Quest Type, only drawn for an online player who passes {@code test} at the draw (Glide: wears
     * wings). A Quest already drawn stays, and the debug command ignores it.
     */
    public QuestType onlyDrawnFor(Predicate<Player> test) {
        return new QuestType(id, job, baseSize, objective, action, distinct, maxSize, icon, nameValue, amount,
                Objects.requireNonNull(test, "test"), variants);
    }

    /**
     * The same Quest Type, where each Quest asks for one of {@code ids}, picked at the draw among those
     * {@code offered} to the player (null when offline) and kept with the Quest. The objective reads it with
     * {@link QuestObjective#byVariant}. The name of a Quest is the key {@code translationKey() + "." + id}.
     */
    public QuestType withVariants(List<String> ids, BiPredicate<Player, String> offered) {
        return new QuestType(id, job, baseSize, objective, action, distinct, maxSize, icon, nameValue, amount,
                drawnFor, new Variants(List.copyOf(ids), Objects.requireNonNull(offered, "offered")));
    }

    /** Every variant a Quest of this Type can ask for. Empty when the Type has none. */
    public List<String> variants() {
        return variants.ids();
    }

    /** The variants that can be drawn now for {@code player} (null when offline). */
    public List<String> variantsFor(Player player) {
        return variants.ids().stream().filter(v -> variants.offered().test(player, v)).toList();
    }

    /** Whether this Quest Type can be drawn now for {@code player} (null when offline). */
    public boolean canBeDrawnFor(Player player) {
        if (!variants.ids().isEmpty() && variantsFor(player).isEmpty()) {
            return false;
        }
        return drawnFor == null || (player != null && drawnFor.test(player));
    }

    /** The value in the name at this Tier, or null when the name is the same at every Tier. */
    public String nameValue(Rarity tier) {
        return nameValue == null ? null : nameValue.apply(tier);
    }

    /** Which kind of action this Quest Type counts. */
    public QuestAction action() {
        return action;
    }

    /** The key that must be new for an action to count, or null when every matching action counts. */
    public Function<JobActionEvent, String> distinct() {
        return distinct;
    }

    /** The largest target this Quest Type can have, whatever the Tier. */
    public int maxSize() {
        return Math.max(1, maxSize.getAsInt());
    }

    /** Tells which Job Actions of this Quest's Job count as progress. */
    public QuestObjective objective() {
        return objective;
    }

    @Override
    public String id() {
        return id;
    }

    public Job job() {
        return job;
    }

    public int baseSize() {
        return baseSize;
    }

    /** Translation key of the objective name, e.g. {@code rune.quest.test}. */
    public String translationKey() {
        return Text.key("quest", id);
    }

    /** English name when no language file has the key: the id with a capital. */
    public String fallbackName() {
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }
}
