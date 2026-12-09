package com.fabian.xcommands.managers;

import com.fabian.xapi.XAPI;
import com.fabian.xapi.config.ConfigUpdater;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.DebugLogger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Manages the main configuration file, delegating loading, corruption recovery,
 * version migration, and comment-preserving updates to X-API's {@link com.fabian.xapi.config.ConfigManager}.
 */
public class ConfigManager {

    private final XCommands plugin;
    private com.fabian.xapi.config.ConfigManager xapiConfigManager;
    private FileConfiguration config;

    private String cachedLanguage;
    private String cachedPrefix;
    private boolean cachedCheckUpdates;
    private boolean cachedHideMinecraftCommands;
    private boolean cachedHidePluginCommands;
    private String cachedEffectDurationUnit;

    public ConfigManager(XCommands plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    /**
     * Loads or reloads the configuration file.
     */
    public void loadConfig() {
        DebugLogger.debug("Loading configuration...");
        boolean needsLanguageSync = isConfigVersionOutdated();

        if (this.xapiConfigManager == null) {
            this.xapiConfigManager = XAPI.createConfigManager(plugin, "code");
        } else {
            this.xapiConfigManager.reload();
        }
        this.config = xapiConfigManager.getConfig();

        validateConfig();

        if (needsLanguageSync) {
            updateLanguageFiles();
        }

        refreshCaches();

        DebugLogger.debug("Configuration loaded successfully (language=" + cachedLanguage + ")");
        plugin.logInfo("&aConfiguration loaded &f(&f" + cachedLanguage + "&f)&a!");
    }

    private void refreshCaches() {
        this.cachedLanguage = config.getString("language", "en").trim().toLowerCase();
        this.cachedPrefix = config.getString("prefix", "&8[&bX-Commands&8]&r");
        this.cachedCheckUpdates = config.getBoolean("updates.check", true);
        this.cachedHideMinecraftCommands = config.getBoolean("hide-namespaced-commands.hide-minecraft", false);
        this.cachedHidePluginCommands = config.getBoolean("hide-namespaced-commands.hide-plugins", false);
        String rawEffectUnit = config.getString("effect-duration-unit", "ticks").trim().toLowerCase();
        this.cachedEffectDurationUnit = rawEffectUnit.equals("seconds") ? "seconds" : "ticks";
    }

    private boolean isConfigVersionOutdated() {
        File configFile = new File(plugin.getDataFolder(), "config.yml");
        if (!configFile.exists()) {
            return false;
        }
        try (InputStream resourceStream = plugin.getResource("config.yml")) {
            if (resourceStream == null) {
                return false;
            }
            YamlConfiguration resConfig = new YamlConfiguration();
            try (InputStreamReader resReader = new InputStreamReader(resourceStream, StandardCharsets.UTF_8)) {
                resConfig.load(resReader);
            }
            YamlConfiguration diskConfig = YamlConfiguration.loadConfiguration(configFile);
            return diskConfig.getInt("code", 0) < resConfig.getInt("code", 1);
        } catch (Exception ignored) {
            return false;
        }
    }

    private void updateLanguageFiles() {
        String[] langFiles = { "messages_en.yml", "messages_es.yml", "messages_ja.yml", "messages_pt.yml", "messages_ru.yml", "messages_custom.yml" };
        File messagesFolder = new File(plugin.getDataFolder(), "messages");
        for (String langFile : langFiles) {
            File diskLangFile = new File(messagesFolder, langFile);
            if (diskLangFile.exists()) {
                ConfigUpdater.update(plugin, "messages/" + langFile, diskLangFile);
            }
        }
    }

    private void validateConfig() {
        boolean changed = false;

        if (!config.contains("language")) {
            config.set("language", "en");
            changed = true;
        }
        if (!config.contains("prefix")) {
            config.set("prefix", "&8[&bX-Commands&8]&r");
            changed = true;
        }
        if (!config.contains("updates.check")) {
            config.set("updates.check", true);
            changed = true;
        }
        if (!config.contains("updates.notify-on-join")) {
            config.set("updates.notify-on-join", true);
            changed = true;
        }
        if (!config.contains("hide-namespaced-commands")) {
            config.set("hide-namespaced-commands.hide-minecraft", false);
            config.set("hide-namespaced-commands.hide-plugins", false);
            changed = true;
        }
        if (!config.contains("effect-duration-unit")) {
            config.set("effect-duration-unit", "ticks");
            changed = true;
        }

        if (changed) {
            DebugLogger.debug("Config validation added missing keys, saving...");
            plugin.saveConfig();
            this.config = plugin.getConfig();
        }
    }

    /**
     * Updates a key in {@code config.yml} while preserving YAML comments and refreshes caches.
     */
    public void setValuePreservingComments(String path, Object value) {
        if (xapiConfigManager != null) {
            xapiConfigManager.setValuePreservingComments(path, value);
            this.config = xapiConfigManager.getConfig();
        } else {
            plugin.getConfig().set(path, value);
            plugin.saveConfig();
            this.config = plugin.getConfig();
        }
        refreshCaches();
    }

    /**
     * Reloads the configuration from disk.
     */
    public void reload() {
        DebugLogger.debug("Reloading configuration...");
        loadConfig();
        plugin.syncCommandFilter();
    }

    public String getPrefix() {
        return cachedPrefix;
    }

    public String getLanguage() {
        return cachedLanguage;
    }

    /**
     * Sets and persists the language setting without stripping YAML comments.
     */
    public void setLanguage(String lang) {
        this.cachedLanguage = lang.toLowerCase();
        setValuePreservingComments("language", this.cachedLanguage);
        plugin.getLanguageManager().reload();
    }

    public boolean isCheckUpdates() {
        return cachedCheckUpdates;
    }

    public boolean isHideMinecraftCommands() {
        return cachedHideMinecraftCommands;
    }

    public boolean isHidePluginCommands() {
        return cachedHidePluginCommands;
    }

    public String getEffectDurationUnit() {
        return cachedEffectDurationUnit;
    }

    public boolean isEffectDurationSeconds() {
        return "seconds".equalsIgnoreCase(cachedEffectDurationUnit);
    }

    public FileConfiguration getConfig() {
        return config;
    }
}
