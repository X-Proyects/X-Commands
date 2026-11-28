package com.fabian.xcommands.managers;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.ColorUtils;
import com.fabian.xapi.config.ConfigUpdater;
import com.fabian.xcommands.utils.DebugLogger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.io.File;
import java.io.InputStream;
import java.text.MessageFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages language files and message retrieval
 */
public class LanguageManager {

    private final XCommands plugin;
    private FileConfiguration languageConfig;
    // C8 fix: messageCache is read and mutated from event-handler threads, async
    // update-checker tasks, the console thread, and — critically — from Folia
    // region threads (via ActionManager.executeEntry -> SchedulerUtil.runForPlayer).
    // HashMap is not thread-safe: concurrent put can corrupt the internal hash
    // buckets and cause infinite loops or silent data loss. Use ConcurrentHashMap.
    private final Map<String, String> messageCache = new ConcurrentHashMap<>();

    public LanguageManager(XCommands plugin) {
        this.plugin = plugin;
        loadLanguage();
    }

    /**
     * Loads the language file based on config settings
     */
    public void loadLanguage() {
        DebugLogger.debug("Loading language file (lang=" + plugin.getConfigManager().getLanguage() + ")...");
        messageCache.clear();
        String lang = plugin.getConfigManager().getLanguage().toLowerCase().replaceFirst("^messages_", "");
        String langBase = lang.endsWith(".yml") ? lang.substring(0, lang.length() - 4) : lang;
        String fileName = "messages_" + langBase + ".yml";

        File oldFolder = new File(plugin.getDataFolder(), "languages");
        File messagesFolder = new File(plugin.getDataFolder(), "messages");
        
        // Migration: languages -> messages
        if (oldFolder.exists() && !messagesFolder.exists()) {
            plugin.logInfo("&eMigrating &f'languages' &efolder to &f'messages'&e...");
            DebugLogger.debug("Migrating legacy 'languages' folder to 'messages'...");
            if (oldFolder.renameTo(messagesFolder)) {
                plugin.logInfo("&aMigration successful.");
            } else {
                plugin.logError("Failed to migrate 'languages' folder to 'messages'. Please rename it manually.");
            }
        }

        File languageFile = new File(messagesFolder, fileName);

        // Case-insensitive fallback for filenames (useful for Linux)
        if (!languageFile.exists()) {
            File[] files = messagesFolder.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.getName().equalsIgnoreCase(fileName)) {
                        languageFile = f;
                        fileName = f.getName();
                        break;
                    }
                }
            }
        }

        // Create messages folder if it doesn't exist
        if (!messagesFolder.exists() && messagesFolder.mkdirs()) {
            // Optional: log success or do nothing
        }

        // Save default language files only if they don't exist
        // Optimized: Check known defaults once
        saveDefaultLanguageFiles();

        // Update physical files on disk first (adds missing keys)
        updateLanguageFile(fileName);
        if (!langBase.equalsIgnoreCase("en") && !langBase.equalsIgnoreCase("custom")) {
            updateLanguageFile("messages_en.yml");
        }

        // Load the selected language file
        languageConfig = new YamlConfiguration();
        if (languageFile.exists()) {
            try (InputStreamReader reader = new InputStreamReader(
                    java.nio.file.Files.newInputStream(languageFile.toPath()), StandardCharsets.UTF_8)) {
                languageConfig.load(reader);
                DebugLogger.debug("Language file loaded: " + fileName + " (" + languageConfig.getKeys(false).size() + " top-level keys)");
            } catch (Exception e) {
                plugin.logError("Could not read language file " + fileName + ": " + e.getMessage());
            }

            // Load internal fallbacks into memory ONLY
            loadInternalFallbacks(langBase);

            // Fallback for missing keys in memory
            if (!langBase.equalsIgnoreCase("en") && !langBase.equalsIgnoreCase("custom")) {
                loadFallbacks("messages_en.yml");
                loadInternalFallbacks("en");
            }
        } else {
            plugin.logWarning("Target language file not found: " + fileName);
            plugin.logInfo("&eAttempting to fallback to &fmessages_en.yml&e...");
            languageFile = new File(messagesFolder, "messages_en.yml");
            if (languageFile.exists()) {
                languageConfig = YamlConfiguration.loadConfiguration(languageFile);
                loadInternalFallbacks("en");
                plugin.logInfo("&aSuccessfully fell back to &fmessages_en.yml");
            } else {
                plugin.logError("CRITICAL: messages_en.yml not found! Creating an empty configuration.");
                loadInternalFallbacks("en");
            }
        }
    }

    private void saveDefaultLanguageFiles() {
        String[] defaults = { "messages_en.yml", "messages_es.yml", "messages_ja.yml", "messages_pt.yml", "messages_ru.yml", "messages_custom.yml" };
        File messagesFolder = new File(plugin.getDataFolder(), "messages");

        for (String def : defaults) {
            File file = new File(messagesFolder, def);
            if (!file.exists()) {
                saveResource("messages/" + def, file);
            }
        }
    }

    /**
     * Saves a resource from the JAR to the disk
     */
    private void saveResource(String resourcePath, File destination) {
        try {
            if (plugin.getResource(resourcePath) != null) {
                plugin.saveResource(resourcePath, false);
            }
        } catch (Exception e) {
            plugin.logWarning("Could not save default language file: " + resourcePath);
        }
    }

    /**
     * Extracts a resource from the JAR and overwrites the destination file.
     * Used by force-reset to guarantee a fresh copy regardless of disk state.
     */
    private void extractResource(String resourcePath, File destination) {
        try (InputStream in = plugin.getResource(resourcePath);
             java.io.OutputStream out = new java.io.FileOutputStream(destination)) {
            if (in == null) {
                plugin.logWarning("Resource not found in JAR: " + resourcePath);
                return;
            }
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        } catch (Exception e) {
            plugin.logWarning("Could not extract resource: " + resourcePath + " - " + e.getMessage());
        }
    }

    /**
     * Loads fallback messages from a specified file (usually EN.yml)
     */
    private void loadFallbacks(String fallbackFileName) {
        File fallbackFile = new File(new File(plugin.getDataFolder(), "messages"), fallbackFileName);
        if (!fallbackFile.exists())
            return;

        try (InputStreamReader reader = new InputStreamReader(
                java.nio.file.Files.newInputStream(fallbackFile.toPath()), StandardCharsets.UTF_8)) {
            FileConfiguration fallbackConfig = new YamlConfiguration();
            fallbackConfig.load(reader);

            for (String key : fallbackConfig.getKeys(true)) {
                if (!languageConfig.contains(key)) {
                    languageConfig.set(key, fallbackConfig.get(key));
                }
            }
        } catch (Exception e) {
            plugin.logWarning("Could not load fallbacks from " + fallbackFileName);
        }
    }

    /**
     * Updates an existing language file with missing keys from the internal
     * resource
     */
    private void updateLanguageFile(String fileName) {
        File messagesFolder = new File(plugin.getDataFolder(), "messages");
        File diskFile = new File(messagesFolder, fileName);
        if (!diskFile.exists())
            return;

        ConfigUpdater.update(plugin, "messages/" + fileName, diskFile);
    }

    /**
     * Reloads the language file
     */
    public void reload() {
        DebugLogger.debug("Reloading language manager...");
        loadLanguage();
    }

    public String getCurrentLanguage() {
        return plugin.getConfigManager().getLanguage();
    }

    /**
     * Gets a message from the language file
     * 
     * @param key The message key
     * @return The message with colors translated
     */
    public String getMessage(String key) {
        String cached = messageCache.get(key);
        if (cached != null) {
            return cached;
        }

        String message = languageConfig.getString(key);

        if (message == null) {
            plugin.logWarning("Missing language key: " + key);
            DebugLogger.debug("Missing language key: " + key);
            String missing = ColorUtils.translate("&cMissing message: " + key);
            messageCache.put(key, missing);
            return missing;
        }

        String translatedMessage = ColorUtils.translate(message);
        messageCache.put(key, translatedMessage);
        return translatedMessage;
    }

    /**
     * Gets a raw (untranslated) message from the language file.
     * Returns null if the key is missing.
     * <p>
     * Used by the unified UpdateChecker message resolver, which handles color
     * translation and placeholder substitution itself.
     * 
     * @param key The message key
     * @return The raw message string, or null if missing
     */
    public String getRawMessage(String key) {
        if (key == null || languageConfig == null) return null;
        return languageConfig.getString(key);
    }

    /**
     * Gets a message with arguments
     * 
     * @param key  The message key
     * @param args Arguments to format into the message
     * @return The formatted message with colors translated
     */
    public String getMessage(String key, Object... args) {
        String message = getMessage(key);

        if (args.length == 0)
            return message;

        // Escape single quotes for MessageFormat to prevent placeholder breakage
        // Optimization: Only check if quote exists
        if (message.indexOf('\'') != -1 && !message.contains("''")) {
            message = message.replace("'", "''");
        }
        return MessageFormat.format(message, args);
    }

    /**
     * Gets a message with prefix
     * 
     * @param key The message key
     * @return The message with prefix and colors translated
     */
    public String getMessageWithPrefix(String key) {
        return getPrefix() + " " + getMessage(key);
    }

    /**
     * Gets a message with prefix and arguments
     * 
     * @param key  The message key
     * @param args Arguments to format into the message
     * @return The formatted message with prefix and colors translated
     */
    public String getMessageWithPrefix(String key, Object... args) {
        return getPrefix() + " " + getMessage(key, args);
    }

    /**
     * Loads internal language strings from the JAR resources
     */
    private void loadInternalFallbacks(String langCode) {
        langCode = langCode.toLowerCase().replaceFirst("^messages_", "");
        try (InputStream resourceStream = plugin.getResource("messages/messages_" + langCode + ".yml")) {
            if (resourceStream == null)
                return;

            YamlConfiguration internalConfig = YamlConfiguration
                    .loadConfiguration(new InputStreamReader(resourceStream, StandardCharsets.UTF_8));

            for (String key : internalConfig.getKeys(true)) {
                if (!languageConfig.contains(key)) {
                    languageConfig.set(key, internalConfig.get(key));
                }
            }
        } catch (Exception e) {
            // Silently fail if resource doesn't exist (e.g. for CUSTOM)
        }
    }
    /**
     * Gets the universal prefix translated with colors
     * 
     * @return The translated prefix
     */
    public String getPrefix() {
        return ColorUtils.translate(plugin.getConfigManager().getPrefix());
    }

    /**
     * Returns a list of available languages on disk
     */
    public java.util.List<String> getAvailableLanguages() {
        java.util.List<String> languages = new java.util.ArrayList<>();
        File messagesFolder = new File(plugin.getDataFolder(), "messages");
        File[] files = messagesFolder.listFiles((dir, name) -> name.toLowerCase().endsWith(".yml"));
        
        if (files != null) {
            for (File file : files) {
                languages.add(file.getName().replaceFirst("^messages_", "").substring(0, file.getName().replaceFirst("^messages_", "").length() - 4));
            }
        }
        return languages;
    }
    
    public void setLanguage(String lang) {
        plugin.getConfigManager().setLanguage(lang);
    }

    /**
     * Force-updates a specific language file from JAR defaults, then reloads
     * into memory if it is the currently active language.
     *
     * @param langCode language code (e.g. "en", "es")
     * @return true if the active language was reloaded
     */
    public boolean forceReloadMessages(String langCode) {
        String cleanCode = langCode.toLowerCase().replaceFirst("^messages_", "");
        if (cleanCode.endsWith(".yml")) cleanCode = cleanCode.substring(0, cleanCode.length() - 4);
        String fileName = "messages_" + cleanCode + ".yml";
        File messagesFolder = new File(plugin.getDataFolder(), "messages");
        File diskFile = new File(messagesFolder, fileName);

        if (!diskFile.exists()) {
            saveResource("messages/" + fileName, diskFile);
        }

        ConfigUpdater.update(plugin, "messages/" + fileName, diskFile);

        String currentLang = plugin.getConfigManager().getLanguage();
        String currentBase = currentLang.endsWith(".yml") ? currentLang.substring(0, currentLang.length() - 4) : currentLang;
        if (currentBase.equalsIgnoreCase(cleanCode)) {
            reload();
            return true;
        }

        return false;
    }

    /**
     * Force-updates ALL language files found on disk, then reloads the
     * active language into memory.
     *
     * @return the number of language files that were processed
     */
    public int forceReloadAllMessages() {
        java.util.List<String> available = getAvailableLanguages();
        for (String lang : available) {
            String cleanCode = lang.toLowerCase().replaceFirst("^messages_", "");
            if (cleanCode.endsWith(".yml")) cleanCode = cleanCode.substring(0, cleanCode.length() - 4);
            String fileName = "messages_" + cleanCode + ".yml";
            File messagesFolder = new File(plugin.getDataFolder(), "messages");
            File diskFile = new File(messagesFolder, fileName);

            if (diskFile.exists()) {
                ConfigUpdater.update(plugin, "messages/" + fileName, diskFile);
            } else {
                saveResource("messages/" + fileName, diskFile);
            }
        }

        reload();
        return available.size();
    }

    /**
     * Force-reset (overwrite) a specific language file from JAR defaults,
     * then reloads into memory if it is the currently active language.
     *
     * @param langCode language code (e.g. "en", "es")
     * @return true if the active language was reloaded
     */
    public boolean forceResetMessages(String langCode) {
        String cleanCode = langCode.toLowerCase().replaceFirst("^messages_", "");
        if (cleanCode.endsWith(".yml")) cleanCode = cleanCode.substring(0, cleanCode.length() - 4);
        String fileName = "messages_" + cleanCode + ".yml";
        File messagesFolder = new File(plugin.getDataFolder(), "messages");
        File diskFile = new File(messagesFolder, fileName);

        // Delete the existing file and extract fresh from JAR
        if (diskFile.exists()) {
            diskFile.delete();
        }
        extractResource("messages/" + fileName, diskFile);

        String currentLang = plugin.getConfigManager().getLanguage();
        String currentBase = currentLang.endsWith(".yml") ? currentLang.substring(0, currentLang.length() - 4) : currentLang;
        if (currentBase.equalsIgnoreCase(cleanCode)) {
            reload();
            return true;
        }

        return false;
    }

    /**
     * Force-reset (overwrite) ALL default language files from JAR,
     * then reloads the active language into memory.
     *
     * @return the number of language files that were reset
     */
    public int forceResetAllMessages() {
        String[] defaults = { "messages_en.yml", "messages_es.yml", "messages_ja.yml", "messages_pt.yml", "messages_ru.yml", "messages_custom.yml" };
        File messagesFolder = new File(plugin.getDataFolder(), "messages");

        for (String def : defaults) {
            File diskFile = new File(messagesFolder, def);
            extractResource("messages/" + def, diskFile);
        }

        reload();
        return defaults.length;
    }
}
