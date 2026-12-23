package com.alfgoto.rune.gameplay.quests;

import com.alfgoto.rune.text.Rarity;
import java.util.List;
import net.kyori.adventure.text.Component;

/**
 * An active Quest: a Quest Type drawn at a Quest Tier, with its objective size (base size × Tier multiplier) and the
 * variant picked at the draw (null for most Types, see {@link QuestType#withVariants}).
 */
public record Quest(QuestType type, Rarity tier, int target, String variant) {

    /** A Quest of a Type with no variants. */
    public Quest(QuestType type, Rarity tier, int target) {
        this(type, tier, target, null);
    }

    /** Translation key of the name: the one of the Type, then the variant if the Quest has one. */
    public String translationKey() {
        return variant == null ? type.translationKey() : type.translationKey() + "." + variant;
    }

    /** The objective name shown to the player, with its value for this Tier (see {@link QuestType#namedWith}). */
    public Component name() {
        return Component.translatable(
                translationKey(),
                type.fallbackName(),
                nameArgs().stream().map(Component::text).toList());
    }

    /** What fills the {@code %s} of the name (empty for most Quest Types). */
    public List<String> nameArgs() {
        String value = type.nameValue(tier);
        return value == null ? List.of() : List.of(value);
    }
}
