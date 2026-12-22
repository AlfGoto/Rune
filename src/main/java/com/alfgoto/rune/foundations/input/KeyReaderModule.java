package com.alfgoto.rune.foundations.input;

import com.alfgoto.rune.foundations.config.BundledConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;

/** Provides {@link KeyReader}. The double-tap window is config {@code input.double-tap-ms}. */
@AutoService(RuneModule.class)
public final class KeyReaderModule implements RuneModule {

    private static final String WINDOW = "input.double-tap-ms";

    @Override
    public void enable(RuneContext ctx) {
        long window = ctx.plugin().getConfig().getLong(WINDOW);
        if (window <= 0) {
            window = (long) BundledConfig.number(WINDOW);
            ctx.logger().severe("Config '" + WINDOW + "' must be a number above 0. Using " + window + ".");
        }
        ctx.listen(ctx.provide(KeyReader.class, new KeyReader(window)));
    }
}
