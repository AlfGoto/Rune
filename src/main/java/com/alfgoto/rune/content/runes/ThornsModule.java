package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.HiddenEnchantments;
import com.alfgoto.rune.gameplay.runes.HiddenEnchantmentsModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.enchantments.Enchantment;

/**
 * The Thorns armor Rune (D18): Rare, any armor piece. Its Rank is the level of a hidden vanilla Thorns enchantment
 * (D46, {@link HiddenEnchantments}). Numbers: config.yml, "runes.thorns".
 */
@AutoService(RuneModule.class)
public final class ThornsModule implements RuneModule {

    public static final String ID = "thorns";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, HiddenEnchantmentsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS))
                .register();
        ctx.get(HiddenEnchantments.class).bind(ID, Enchantment.THORNS);
    }
}
