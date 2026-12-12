package com.fabian.xcommands.managers;

import com.fabian.xapi.XAPI;
import com.fabian.xapi.config.ConfigUpdater;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.ColorUtils;
import com.fabian.xcommands.utils.DebugLogger;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Manages language files and message retrieval by delegating to X-API's
 * {@link com.fabian.xapi.language.LanguageManager} while preserving legacy folder
 * migration and X-Commands' language API surface.
 */
public class LanguageManager {

    private static final String[] DEFAULT_LANGUAGES = {"en", "es", "ja", "pt", "ru", "custom"};
    private static final Pattern ARG_PATTERN = Pattern.compile("\\{(\\d+)}");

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

    /**
     * Resolves a pipe-delimited lore message into individual color-translated lines.
     * Splitting BEFORE color translation prevents Adventure/LegacyComponentSerializer from
     * stripping repeated color codes across lines (which causes uncolored lines to render dark purple).
     */
    public String[] getLore(String key, Object... args) {
        String raw = delegate.getRawMessage(key);
        if (raw == null) {
            return new String[]{ColorUtils.translate("&cMessage not found: " + key)};
        }
        String rawPrefix = plugin.getConfigManager().getPrefix();
        String resolved = rawPrefix != null ? raw.replace("%prefix%", rawPrefix) : raw;
        if (args != null && args.length > 0 && resolved.indexOf('{') != -1) {
            Matcher matcher = ARG_PATTERN.matcher(resolved);
            StringBuffer sb = new StringBuffer();
            while (matcher.find()) {
                int idx;
                try {
                    idx = Integer.parseInt(matcher.group(1));
                } catch (NumberFormatException e) {
                    idx = -1;
                }
                if (idx >= 0 && idx < args.length) {
                    String replacement = args[idx] != null ? String.valueOf(args[idx]) : "";
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
                } else {
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                }
            }
            matcher.appendTail(sb);
            resolved = sb.toString();
        }
        String[] parts = resolved.split("\\|");
        for (int i = 0; i < parts.length; i++) {
            String line = parts[i];
            if (line == null || line.trim().isEmpty()) {
                parts[i] = " ";
            } else {
                String translated = ColorUtils.translate(line);
                if (translated == null || translated.trim().isEmpty()) {
                    parts[i] = " ";
                } else {
                    if (!translated.startsWith("\u00a7")) {
                        translated = "\u00a77" + translated;
                    }
                    parts[i] = translated;
                }
            }
        }
        return parts;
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
