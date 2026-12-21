package com.alfgoto.rune.gameplay.quests;

import com.alfgoto.rune.text.Rarity;
import java.util.List;
import net.kyori.adventure.text.Component;

/** An active Quest: a Quest Type drawn at a Quest Tier, with its objective size (base size × Tier multiplier). */
public record Quest(QuestType type, Rarity tier, int target) {

    /** The objective name shown to the player, with its value for this Tier (see {@link QuestType#namedWith}). */
    public Component name() {
        return Component.translatable(
                type.translationKey(),
                type.fallbackName(),
                nameArgs().stream().map(Component::text).toList());
    }

    /** What fills the {@code %s} of the name (empty for most Quest Types). */
    public List<String> nameArgs() {
        String value = type.nameValue(tier);
        return value == null ? List.of() : List.of(value);
    }
}
