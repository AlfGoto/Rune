package com.alfgoto.rune;

import com.alfgoto.rune.command.DebugCommand;
import com.alfgoto.rune.command.RuneCommand;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.ModuleLoader;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.storage.PlayerStorage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Plugin entry point. Do not add features here: write a {@link RuneModule} instead (ADR 0004).
 * This class only sets up the shared Foundations and enables every module.
 */
public class RunePlugin extends JavaPlugin {

    private RuneContext context;
    private List<RuneModule> modules = List.of();

    public RuneContext context() {
        return context;
    }

    public RuneConfig runeConfig() {
        return context.config();
    }

    /** Enabled modules, in enable order. */
    public List<RuneModule> modules() {
        return modules;
    }

    @Override
    public void onEnable() {
        if (true) throw new IllegalStateException("via-start proof: Rune must fail to start");
        saveDefaultConfig();
        addMissingConfigKeys();
        RuneConfig config = RuneConfig.load(getConfig(), getLogger());
        RuneCommand command = new RuneCommand(List.of());
        DebugCommand debug = new DebugCommand();
        command.register(debug);
        context = new RuneContext(this, config, command, debug);
        context.provide(PlayerStorage.class, new PdcPlayerStorage(this));

        modules = ModuleLoader.load(getClassLoader());
        for (RuneModule module : modules) {
            module.enable(context);
        }

        var rune = Objects.requireNonNull(getCommand("rune"), "rune command missing from plugin.yml");
        rune.setExecutor(command);
        rune.setTabCompleter(command);
        getLogger().info("Rune enabled (" + modules.size() + " modules)");
    }

    /**
     * An older config.yml does not have the sections added since. Copy the missing keys from the jar's config.yml
     * (existing values are never changed) and save, so new Runes still register on existing servers.
     */
    private void addMissingConfigKeys() {
        try (var stream = getResource("config.yml")) {
            if (stream == null) {
                return;
            }
            var defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
            var config = getConfig();
            boolean missing = defaults.getKeys(true).stream().anyMatch(key -> !config.contains(key, true));
            if (missing) {
                config.setDefaults(defaults);
                config.options().copyDefaults(true);
                saveConfig();
            }
        } catch (IOException e) {
            getLogger().log(Level.WARNING, "Could not add missing config keys", e);
        }
    }

    @Override
    public void onDisable() {
        for (RuneModule module : modules.reversed()) {
            try {
                module.disable();
            } catch (RuntimeException e) {
                getLogger().log(Level.SEVERE, "Could not disable " + module.getClass().getSimpleName(), e);
            }
        }
    }
}
