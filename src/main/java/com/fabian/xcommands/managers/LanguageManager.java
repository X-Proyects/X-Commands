package com.fabian.xcommands.managers;

import com.fabian.xapi.XAPI;
import com.fabian.xapi.config.ConfigUpdater;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.ColorUtils;
import com.fabian.xcommands.utils.DebugLogger;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * Manages language files and message retrieval by delegating to X-API's
 * {@link com.fabian.xapi.language.LanguageManager} while preserving legacy folder
 * migration and X-Commands' language API surface.
 */
public class LanguageManager {

    private static final String[] DEFAULT_LANGUAGES = {"en", "es", "ja", "pt", "ru", "custom"};

    private final XCommands plugin;
    private com.fabian.xapi.language.LanguageManager delegate;

    public LanguageManager(XCommands plugin) {
        this.plugin = plugin;
        loadLanguage();
    }

    /**
     * Loads or reloads the active language via X-API's {@link com.fabian.xapi.language.LanguageManager}.
     */
    public void loadLanguage() {
        migrateLegacyLanguagesFolder();

        String lang = normalizeLangCode(plugin.getConfigManager().getLanguage());
        String rawPrefix = plugin.getConfigManager().getPrefix();
        DebugLogger.debug("Loading language file (lang=" + lang + ")...");

        if (this.delegate == null) {
            this.delegate = XAPI.createLanguageManager(plugin, lang, rawPrefix, false, DEFAULT_LANGUAGES)
                    .setTranslateColorsOnGet(true)
                    .setAutoPrefixSpace(true);
        } else {
            this.delegate.reload(lang, rawPrefix);
        }
    }

    private void migrateLegacyLanguagesFolder() {
        File oldFolder = new File(plugin.getDataFolder(), "languages");
        File messagesFolder = new File(plugin.getDataFolder(), "messages");
        if (oldFolder.exists() && !messagesFolder.exists()) {
            plugin.logInfo("&eMigrating &f'languages' &efolder to &f'messages'&e...");
            DebugLogger.debug("Migrating legacy 'languages' folder to 'messages'...");
            if (oldFolder.renameTo(messagesFolder)) {
                plugin.logInfo("&aMigration successful.");
            } else {
                plugin.logError("Failed to migrate 'languages' folder to 'messages'. Please rename it manually.");
            }
        }
    }

    private static String normalizeLangCode(String lang) {
        if (lang == null || lang.isEmpty()) {
            return "en";
        }
        String clean = lang.trim().toLowerCase(Locale.ROOT).replaceFirst("^messages_", "");
        if (clean.endsWith(".yml")) {
            clean = clean.substring(0, clean.length() - 4);
        }
        return clean.isEmpty() ? "en" : clean;
    }

    private boolean isActiveLanguage(String cleanCode) {
        String current = normalizeLangCode(getCurrentLanguage());
        return current.equalsIgnoreCase(cleanCode);
    }

    public void reload() {
        DebugLogger.debug("Reloading language manager...");
        loadLanguage();
    }

    public String getCurrentLanguage() {
        return plugin.getConfigManager().getLanguage();
    }

    public String getMessage(String key) {
        return delegate.getMessage(key);
    }

    public String getRawMessage(String key) {
        return delegate.getRawMessage(key);
    }

    public String getMessage(String key, Object... args) {
        return delegate.getMessage(key, args);
    }

    public String getMessageWithPrefix(String key) {
        return delegate.getMessageWithPrefix(key);
    }

    public String getMessageWithPrefix(String key, Object... args) {
        return delegate.getMessageWithPrefix(key, args);
    }

    public String getPrefix() {
        return ColorUtils.translate(plugin.getConfigManager().getPrefix());
    }

    public List<String> getAvailableLanguages() {
        return delegate.getAvailableLanguages();
    }

    public void setLanguage(String lang) {
        plugin.getConfigManager().setLanguage(lang);
    }

    /**
     * Force-updates a specific language file from JAR defaults, then reloads
     * into memory if it is the currently active language.
     *
     * @return {@code true} if the active language was reloaded
     */
    public boolean forceReloadMessages(String langCode) {
        String cleanCode = normalizeLangCode(langCode);
        delegate.forceKeep(cleanCode);
        if (isActiveLanguage(cleanCode)) {
            delegate.reload(cleanCode, plugin.getConfigManager().getPrefix());
            return true;
        }
        return false;
    }

    /**
     * Force-updates ALL language files found on disk, then reloads the active language.
     *
     * @return the number of language files processed
     */
    public int forceReloadAllMessages() {
        List<String> available = getAvailableLanguages();
        delegate.forceKeep();
        File messagesFolder = new File(plugin.getDataFolder(), "messages");
        for (String lang : available) {
            String cleanCode = normalizeLangCode(lang);
            String fileName = "messages_" + cleanCode + ".yml";
            File diskFile = new File(messagesFolder, fileName);
            if (diskFile.exists()) {
                ConfigUpdater.update(plugin, "messages/" + fileName, diskFile);
            }
        }
        reload();
        return Math.max(available.size(), DEFAULT_LANGUAGES.length);
    }

    /**
     * Force-reset (overwrite) a specific language file from JAR defaults,
     * then reloads into memory if it is the currently active language.
     *
     * @return {@code true} if the active language was reloaded
     */
    public boolean forceResetMessages(String langCode) {
        String cleanCode = normalizeLangCode(langCode);
        delegate.forceNew(cleanCode);
        if (isActiveLanguage(cleanCode)) {
            delegate.reload(cleanCode, plugin.getConfigManager().getPrefix());
            return true;
        }
        return false;
    }

    /**
     * Force-reset (overwrite) ALL default language files from JAR, then reloads active language.
     *
     * @return the number of language files reset
     */
    public int forceResetAllMessages() {
        int updated = delegate.forceNew();
        reload();
        return Math.max(updated, DEFAULT_LANGUAGES.length);
    }
}
