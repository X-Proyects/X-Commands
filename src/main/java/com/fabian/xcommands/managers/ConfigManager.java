package com.fabian.xcommands.managers;

import com.fabian.xcommands.XCommands;
import com.fabian.xapi.config.ConfigUpdater;
import com.fabian.xcommands.utils.DebugLogger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Manages the main configuration file
 */
public class ConfigManager {

    private final XCommands plugin;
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
     * Loads or reloads the configuration file
     */
    public void loadConfig() {
        DebugLogger.debug("Loading configuration...");
        // Save default config if it doesn't exist
        plugin.saveDefaultConfig();

        // Reload config from disk
        plugin.reloadConfig();
        config = plugin.getConfig();

        // Cache values
        this.cachedLanguage = config.getString("language", "en").trim().toLowerCase();
        this.cachedPrefix = config.getString("prefix", "&8[&bX-Commands&8]&r");
        this.cachedCheckUpdates = config.getBoolean("updates.check", true);
        this.cachedHideMinecraftCommands = config.getBoolean("hide-namespaced-commands.hide-minecraft", false);
        this.cachedHidePluginCommands = config.getBoolean("hide-namespaced-commands.hide-plugins", false);
        String rawEffectUnit = config.getString("effect-duration-unit", "ticks").trim().toLowerCase();
        this.cachedEffectDurationUnit = rawEffectUnit.equals("seconds") ? "seconds" : "ticks";

        validateConfig();

        // Also check if config needs auto-migration from an older version
        checkUpdate();

        DebugLogger.debug("Configuration loaded successfully (language=" + cachedLanguage + ")");

        plugin.logInfo("&aConfiguration loaded &f(&f" + cachedLanguage + "&f)&a!");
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
        }
    }

    private void checkUpdate() {
        // Load resource config for comparison
        InputStream resourceStream = plugin.getResource("config.yml");
        if (resourceStream == null)
            return;

        try {
            YamlConfiguration resConfig = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(resourceStream, StandardCharsets.UTF_8));

            int currentCode = resConfig.getInt("code", 1);
            int diskCode = config.getInt("code", 0);

            if (diskCode < currentCode) {
                DebugLogger.debug("Config code outdated (disk=" + diskCode + ", resource=" + currentCode + "), updating...");
                plugin.logInfo("&eUpdating configuration files...");

                // Use ConfigUpdater to add missing keys without wiping comments
                ConfigUpdater.update(plugin, "config.yml", new File(plugin.getDataFolder(), "config.yml"));
                
                // Also update all language files
                String[] langFiles = { "messages_en.yml", "messages_es.yml", "messages_ja.yml", "messages_pt.yml", "messages_ru.yml", "messages_custom.yml" };
                File messagesFolder = new File(plugin.getDataFolder(), "messages");
                for (String langFile : langFiles) {
                    File diskLangFile = new File(messagesFolder, langFile);
                    if (diskLangFile.exists()) {
                        ConfigUpdater.update(plugin, "messages/" + langFile, diskLangFile);
                    }
                }

                // Update code in config while preserving YAML comments
                File configFile = new File(plugin.getDataFolder(), "config.yml");
                if (updateTopLevelIntPreservingComments(configFile, "code", currentCode)) {
                    plugin.reloadConfig();
                    this.config = plugin.getConfig();
                } else {
                    config.set("code", currentCode);
                    plugin.saveConfig();
                }
            }
        } finally {
            try {
                resourceStream.close();
            } catch (Exception ignored) {
            }
        }
    }

    private boolean updateTopLevelIntPreservingComments(File file, String key, int newValue) {
        if (file == null || !file.exists()) {
            return false;
        }
        try {
            java.util.List<String> lines = java.nio.file.Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            boolean updated = false;
            for (int i = 0; i < lines.size(); i++) {
                String raw = lines.get(i);
                String trimmed = raw.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                // Top-level key only (no leading indentation)
                if (!raw.isEmpty() && Character.isWhitespace(raw.charAt(0))) continue;
                int colonIdx = raw.indexOf(':');
                if (colonIdx <= 0) continue;
                String candidate = raw.substring(0, colonIdx).trim();
                if ((candidate.startsWith("\"") && candidate.endsWith("\""))
                        || (candidate.startsWith("'") && candidate.endsWith("'"))) {
                    if (candidate.length() >= 2) {
                        candidate = candidate.substring(1, candidate.length() - 1);
                    }
                }
                if (key.equals(candidate)) {
                    int hashIdx = -1;
                    for (int c = colonIdx + 1; c < raw.length(); c++) {
                        if (raw.charAt(c) == '#' && Character.isWhitespace(raw.charAt(c - 1))) {
                            hashIdx = c;
                            break;
                        }
                    }
                    String comment = hashIdx != -1 ? " " + raw.substring(hashIdx).trim() : "";
                    lines.set(i, raw.substring(0, colonIdx + 1) + " " + newValue + comment);
                    updated = true;
                    break;
                }
            }
            if (updated) {
                java.nio.file.Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    /**
     * Reloads the configuration from disk
     */
    public void reload() {
        DebugLogger.debug("Reloading configuration...");
        loadConfig();
        plugin.syncCommandFilter();
    }

    /**
     * Gets the configured plugin prefix
     *
     * @return The prefix string with color codes
     */
    public String getPrefix() {
        return cachedPrefix;
    }

    /**
     * Gets the configured language
     * 
     * @return The language code (EN, ES, or CUSTOM)
     */
    public String getLanguage() {
        return cachedLanguage;
    }

    /**
     * Sets and persists the language setting
     */
    public void setLanguage(String lang) {
        this.cachedLanguage = lang.toLowerCase();
        config.set("language", this.cachedLanguage);
        plugin.saveConfig();
        plugin.getLanguageManager().reload();
    }

    /**
     * Checks if update checking is enabled
     * 
     * @return true if update checking is enabled
     */
    public boolean isCheckUpdates() {
        return cachedCheckUpdates;
    }

    /**
     * Checks if hiding Minecraft namespaced commands is enabled
     * 
     * @return true if Minecraft commands should be hidden
     */
    public boolean isHideMinecraftCommands() {
        return cachedHideMinecraftCommands;
    }

    /**
     * Checks if hiding Plugin namespaced commands is enabled
     * 
     * @return true if Plugin commands should be hidden
     */
    public boolean isHidePluginCommands() {
        return cachedHidePluginCommands;
    }

    /**
     * Gets the configured unit for [EFFECT] durations ("ticks" or "seconds")
     */
    public String getEffectDurationUnit() {
        return cachedEffectDurationUnit;
    }

    /**
     * Returns true if [EFFECT] durations are configured in seconds instead of ticks
     */
    public boolean isEffectDurationSeconds() {
        return "seconds".equalsIgnoreCase(cachedEffectDurationUnit);
    }

    /**
     * Gets the configuration object
     * 
     * @return The FileConfiguration object
     */
    public FileConfiguration getConfig() {
        return config;
    }
}
