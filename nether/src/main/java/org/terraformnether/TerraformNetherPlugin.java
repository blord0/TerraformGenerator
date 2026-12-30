package org.terraformnether;

import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Standalone custom Nether world generator plugin depending on TerraformGenerator utilities.
 */
public final class TerraformNetherPlugin extends JavaPlugin {

    private static final String CUSTOM_LOGGER_NAME = "TerraformNether-Custom";
    private static final String LOG_FILE_NAME = "terraform-nether.log";

    private volatile NetherConfig netherConfig;
    private final NetherNoise netherNoise = new NetherNoise();
    private Logger fileLogger;
    private FileHandler fileHandler;

    @Override
    public void onEnable() {
        ensureConfigLoaded();

        registerStructureFilter();
        registerCommands();

        logInfo("TerraformNether " + getDescription().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        netherNoise.clear();
        closeFileLogger();
    }

    @Override
    public @Nullable ChunkGenerator getDefaultWorldGenerator(@NotNull String worldName, @Nullable String id) {
        ensureConfigLoaded();
        logInfo("Providing NetherChunkGenerator for world '" + worldName + "'"
                + (id != null && !id.isEmpty() ? " (id=" + id + ")" : ""));
        return new NetherChunkGenerator(this);
    }

    public NetherConfig getNetherConfig() {
        ensureConfigLoaded();
        return netherConfig;
    }

    public NetherNoise getNetherNoise() {
        return netherNoise;
    }

    /**
     * Reads config.yml again. If it can't be read, the settings in use stay as they are.
     *
     * @return whether the new settings are in use now
     */
    public synchronized boolean reloadNetherConfig() {
        NetherConfig loaded = readConfigFile();
        if (loaded == null) {
            return false;
        }
        this.netherConfig = loaded;
        configureFileLogger(loaded.fileLogging());
        return true;
    }

    private void ensureConfigLoaded() {
        if (netherConfig == null) {
            synchronized (this) {
                if (netherConfig == null && !reloadNetherConfig()) {
                    getLogger().severe("=====================================================");
                    getLogger().severe("config.yml is broken, so the nether uses DEFAULT settings.");
                    getLogger().severe("New chunks may not line up with the ones you already have.");
                    getLogger().severe("Stop the server and fix the file before anyone explores.");
                    getLogger().severe("=====================================================");
                    netherConfig = NetherConfig.from(new YamlConfiguration(), getLogger());
                    configureFileLogger(netherConfig.fileLogging());
                }
            }
        }
    }

    /**
     * Not {@link #reloadConfig()}, which treats a file with a mistake in it as an empty one.
     */
    private @Nullable NetherConfig readConfigFile() {
        saveDefaultConfig();
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(new File(getDataFolder(), "config.yml"));
        } catch (IOException | InvalidConfigurationException ex) {
            getLogger().log(Level.SEVERE, "Could not read config.yml: " + ex.getMessage());
            return null;
        }
        return NetherConfig.from(yaml, getLogger());
    }

    private void registerStructureFilter() {
        try {
            Class.forName("org.bukkit.event.world.AsyncStructureSpawnEvent");
            getServer().getPluginManager().registerEvents(new StructureFilterListener(this), this);
            logInfo("Registered Paper AsyncStructureSpawnEvent structure filter.");
        } catch (ClassNotFoundException ex) {
            getLogger().warning("AsyncStructureSpawnEvent is unavailable on this server; "
                    + "nether fossil and ruined portal filtering is disabled.");
        }
    }

    private void registerCommands() {
        PluginCommand cmd = getCommand("terranether");
        if (cmd != null) {
            NetherCommand handler = new NetherCommand(this);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        } else {
            getLogger().warning("Command 'terranether' is missing from plugin.yml.");
        }
    }

    private synchronized void configureFileLogger(boolean enabled) {
        closeFileLogger();
        if (!enabled) {
            return;
        }
        try {
            File dataDir = getDataFolder();
            if (!dataDir.exists() && !dataDir.mkdirs()) {
                getLogger().warning("Could not create plugin data directory: " + dataDir);
                return;
            }
            File logFile = new File(dataDir, LOG_FILE_NAME);
            FileHandler handler = new FileHandler(logFile.getAbsolutePath(), true);
            handler.setFormatter(new SimpleFormatter());
            Logger custom = Logger.getLogger(CUSTOM_LOGGER_NAME);
            custom.setUseParentHandlers(false);
            custom.setLevel(Level.INFO);
            custom.addHandler(handler);
            this.fileHandler = handler;
            this.fileLogger = custom;
        } catch (IOException ex) {
            getLogger().log(Level.WARNING, "Failed to initialize file logger", ex);
        }
    }

    private synchronized void closeFileLogger() {
        if (fileLogger != null && fileHandler != null) {
            fileLogger.removeHandler(fileHandler);
        }
        if (fileHandler != null) {
            try {
                fileHandler.flush();
                fileHandler.close();
            } catch (Exception ignored) {
                // ignore shutdown close errors
            }
            fileHandler = null;
        }
        fileLogger = null;
    }

    public void logInfo(String message) {
        getLogger().info(message);
        Logger fl = this.fileLogger;
        if (fl != null) {
            fl.info(message);
        }
    }
}
