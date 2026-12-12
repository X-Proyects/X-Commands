package com.fabian.xcommands;

import com.fabian.xcommands.managers.DependencyManager;
import com.fabian.xcommands.commands.XCCommand;
import com.fabian.xcommands.managers.*;
import com.fabian.xapi.XAPI;
import com.fabian.xapi.input.ChatInputManager;
import com.fabian.xapi.update.UpdateChecker;
import com.fabian.xcommands.utils.DebugLogger;
import com.fabian.xcommands.utils.EconomyUtils;
import com.fabian.xcommands.hooks.XCommandsExpansion;
import com.fabian.xcommands.listeners.UpdateListener;
import com.fabian.xcommands.listeners.InventoryListener;
import com.fabian.xapi.listeners.CommandFilterListener;
import com.fabian.xcommands.listeners.CommandInterceptorListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;

/**
 * Main plugin class for X-Commands
 */
public class XCommands extends JavaPlugin {

    private static final int BSTATS_ID = 30996;
    private static final int UPDATE_CHECKER_ID = 132155;
    private static XCommands instance;

    private ConfigManager configManager;
    private LanguageManager languageManager;
    private ConditionManager conditionManager;
    private ActionManager actionManager;
    private CooldownManager cooldownManager;
    private CommandManager commandManager;
    private GUIManager guiManager;
    private InventoryListener inventoryListener;
    private ChatInputManager chatInputManager;
    private CommandInterceptorListener commandInterceptorListener;
    private CommandFilterListener commandFilterListener;
    private UpdateChecker updateChecker;
    private com.fabian.xapi.metrics.Metrics metrics;

    public void logInfo(String message) {
        com.fabian.xapi.XAPI.log(this, message);
    }

    public void logWarning(String message) {
        com.fabian.xapi.XAPI.logWarning(this, message);
    }

    public void logError(String message) {
        com.fabian.xapi.XAPI.logError(this, message);
    }

    private boolean xapiReady = false;

    @Override
    public void onLoad() {
        this.xapiReady = com.fabian.xcommands.bootstrap.XAPIBootstrapper.ensurePresent(this);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onEnable() {
        if (!xapiReady) {
            this.xapiReady = com.fabian.xcommands.bootstrap.XAPIBootstrapper.ensurePresentOnEnable(this);
        }
        if (!xapiReady) {
            getLogger().severe("X-API is not loaded yet. Disabling X-Commands until the server restarts.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        instance = this;

        // Unified debug system (canonical DebugLogger)
        DebugLogger.init(this, "X-Commands");
        DebugLogger.setDebug(getConfig().getBoolean("debug", false));

        // Load Adventure / runtime libraries before any config or color usage (essential on Spigot 1.16.5+)
        DebugLogger.debug("Dependency", "Initializing DependencyManager...");
        new DependencyManager(this).loadDependencies();

        try {
            // Initialize config managers first
            this.configManager = new ConfigManager(this);
            DebugLogger.debug("Config", "ConfigManager initialized");
            this.languageManager = new LanguageManager(this);
            DebugLogger.debug("Config", "LanguageManager initialized");
        } catch (Exception e) {
            DebugLogger.debug("Config", "Failed to initialize config managers", e);
            e.printStackTrace();
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // Initialize remaining managers
        try {
            // Support for old plugin name
            if (getDescription().getName().equalsIgnoreCase("X-Comands")) {
                logWarning("Deprecated name detected, use X-Commands");
            }

            // Perform Data Folder Migration (X-Comands -> X-Commands)
            performGlobalMigration();

            // Perform Subfolder Migration (comands -> commands)
            performInternalMigration();

            DebugLogger.debug("Init", "Initializing remaining managers...");
            this.cooldownManager = new CooldownManager(this);
            this.conditionManager = new ConditionManager(this);
            this.actionManager = new ActionManager(this);
            this.commandManager = new CommandManager(this);
            this.guiManager = new GUIManager(this);

            // Register BungeeCord and Velocity proxy channels
            getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
            try {
                getServer().getMessenger().registerOutgoingPluginChannel(this, "velocity:main");
            } catch (Exception e) {
                logWarning("Could not register velocity:main channel, falling back to BungeeCord: " + e.getMessage());
            }

            // Setup Economy
            if (getServer().getPluginManager().getPlugin("Vault") != null) {
                if (EconomyUtils.setupEconomy()) {
                    DebugLogger.debug("Vault", "Vault integration enabled using " + EconomyUtils.getEconomy().getName());
                } else {
                    logWarning("Vault found, but economy setup failed. Economy actions will be disabled.");
                }
            } else {
                DebugLogger.debug("Vault", "Vault not found, economy actions will be disabled");
            }

            // Register main command
            XCCommand xcCommand = new XCCommand(this);
            try {
                org.bukkit.command.PluginCommand command = getCommand("xc");
                if (command != null) {
                    command.setExecutor(xcCommand);
                    command.setTabCompleter(xcCommand);
                    try {
                        getServer().getHelpMap().addTopic(new org.bukkit.help.GenericCommandHelpTopic(command));
                    } catch (Throwable ignored) {
                    }
                } else {
                    logWarning("Failed to register /xc command! It might not be defined in plugin.yml.");
                }
            } catch (UnsupportedOperationException e) {
                logWarning("Paper detected: Legacy command registration skipped.");
            }
            DebugLogger.debug("Command", "Commands registered");

            // Register listeners
            getServer().getPluginManager().registerEvents(new UpdateListener(this), this);
            this.inventoryListener = new InventoryListener(this);
            getServer().getPluginManager().registerEvents(this.inventoryListener, this);
            this.chatInputManager = XAPI.createChatInputManager(this);
            XAPI.registerMenuListener(this);
            commandFilterListener = new CommandFilterListener(
                    this,
                    java.util.Arrays.asList("x-commands", "xcommands"),
                    configManager.isHideMinecraftCommands(),
                    configManager.isHideMinecraftCommands(),
                    configManager.isHidePluginCommands(),
                    false,
                    null,
                    null
            );
            commandInterceptorListener = new CommandInterceptorListener(this);
            getServer().getPluginManager().registerEvents(commandInterceptorListener, this);

            // Load custom commands
            commandManager.loadCommands();
            commandInterceptorListener.rebuildAliasLookup();
            DebugLogger.debug("Init", "Custom commands loaded and listeners registered");

            // Export all available guides
            File guidesFolder = new File(getDataFolder(), "guides");
            if (!guidesFolder.exists() && !guidesFolder.mkdirs()) {
                logWarning("Could not create guides folder!");
            }
            String[] guideLangs = { "EN", "ES" };
            for (String lang : guideLangs) {
                File guideFile = new File(guidesFolder, "guides_" + lang + ".yml");
                if (!guideFile.exists()) {
                    saveResource("guides/guides_" + lang + ".yml", false);
                }
            }

            // PlaceholderAPI Integration
            if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
                DebugLogger.debug("PAPI", "PlaceholderAPI found, registering expansion");
                new XCommandsExpansion(this).register();
            } else {
                DebugLogger.debug("PAPI", "PlaceholderAPI not found, skipping expansion");
            }

        } catch (Exception e) {
            DebugLogger.debug("Init", "Failed to initialize managers", e);
            e.printStackTrace();
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // Check for updates
        if (configManager.isCheckUpdates()) {
            DebugLogger.debug("Update", "Update checker enabled");
            updateChecker = createUpdateChecker();
        }

        // Initialize bStats Metrics
        setupMetrics();

        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bX-Commands&8] &7----------------------------------------------"));
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bX-Commands&8]   &aEnabled v" + getDescription().getVersion() + "! Commands are now custom."));
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bX-Commands&8]   &fLanguage: &e" + getConfig().getString("language", "en").toUpperCase()));
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bX-Commands&8] &7----------------------------------------------"));
    }

    @Override
    public void onDisable() {
        if (!xapiReady) {
            return;
        }
        try {
            DebugLogger.debug("Init", "Plugin disabling...");
        } catch (Throwable ignored) {
        }
        if (chatInputManager != null) {
            try {
                chatInputManager.unregister();
            } catch (Throwable ignored) {
            }
            chatInputManager = null;
        }
        if (commandFilterListener != null) {
            try {
                commandFilterListener.unregister();
            } catch (Throwable ignored) {
            }
            commandFilterListener = null;
        }
        if (metrics != null) {
            try {
                metrics.shutdown();
            } catch (Throwable ignored) {
            }
            metrics = null;
        }
        if (instance != null) {
            try {
                com.fabian.xcommands.utils.EconomyUtils.teardown();
            } catch (Throwable ignored) {
            }
        }
        try {
            DebugLogger.unregister(this);
        } catch (Throwable ignored) {
        }

        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bX-Commands&8] &7----------------------------------------------"));
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bX-Commands&8]   &cDisabled v" + getDescription().getVersion() + "! Out."));
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bX-Commands&8] &7----------------------------------------------"));
    }

    private void setupMetrics() {
        if (getConfig().getBoolean("metrics", true)) {
            try {
                metrics = new com.fabian.xapi.metrics.Metrics(this, BSTATS_ID);
            } catch (Exception e) {
                logWarning("Could not start bStats Metrics: " + e.getMessage());
            }
        }
    }

    /**
     * Creates an update checker wired to X-API's UpdateChecker implementation,
     * resolving localized messages through the LanguageManager.
     */
    public UpdateChecker createUpdateChecker() {
        return XAPI.createUpdateChecker(this, UPDATE_CHECKER_ID, this::resolveUpdateMessage);
    }

    /**
     * Adapter for the canonical UpdateChecker message resolver.
     * <p>
     * The LanguageManager stores placeholders in MessageFormat style ({0}/{1}),
     * while the canonical UpdateChecker substitutes %current%/%latest%/%url% —
     * so the placeholders are converted here, key by key. The canonical handles
     * color translation and the English fallback itself.
     */
    private String resolveUpdateMessage(String key) {
        LanguageManager lang = getLanguageManager();
        if (lang == null) return null;
        String raw = lang.getRawMessage(key);
        if (raw == null) return null;
        String prefix = lang.getPrefix() + " ";
        switch (key) {
            case "update-available":
                // {0} = current version, {1} = latest version
                return prefix + raw.replace("{0}", "%current%").replace("{1}", "%latest%");
            case "update-download":
                // {0} = download URL
                return prefix + raw.replace("{0}", "%url%");
            default:
                return prefix + raw;
        }
    }

    /**
     * Performs migration of the data folder from the old name to the new one.
     */
    private void performGlobalMigration() {
        File oldFolder = new File(getDataFolder().getParentFile(), "X-Comands");
        File newFolder = getDataFolder();

        if (oldFolder.exists() && !newFolder.exists()) {
            logInfo("&eOld data folder detected. Migrating &fX-Comands &7-> &fX-Commands&e...");
            if (oldFolder.renameTo(newFolder)) {
                logInfo("&aSuccessfully migrated data folder.");
            } else {
                logWarning("Failed to migrate data folder. Please rename it manually.");
            }
        }
    }

    /**
     * Performs migration of the internal commands folder from the old name to the
     * new one.
     */
    private void performInternalMigration() {
        File legacyCommands = new File(getDataFolder(), "comands");
        File modernCommands = new File(getDataFolder(), "commands");

        if (legacyCommands.exists()) {
            if (!modernCommands.exists()) {
                logInfo("&eLegacy folder &f'comands' &edetected. Renaming to &f'commands'&e...");
                if (legacyCommands.renameTo(modernCommands)) {
                    logInfo("&aSuccessfully renamed folder.");
                } else {
                    logWarning("Could not rename 'comands' folder automatically.");
                }
            } else {
                logInfo("&eBoth &f'comands' &eand &f'commands' &efound. Proceeding with both &f(compatibility)&e.");
            }
        }
    }



    /**
     * Gets the plugin instance
     */
    public static XCommands getInstance() {
        return instance;
    }

    /**
     * Gets the configuration manager
     */
    public ConfigManager getConfigManager() {
        return configManager;
    }

    /**
     * Gets the language manager
     */
    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    /**
     * Gets the condition manager
     */
    public ConditionManager getConditionManager() {
        return conditionManager;
    }

    /**
     * Gets the action manager
     */
    public ActionManager getActionManager() {
        return actionManager;
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    /**
     * Gets the command manager
     */
    public CommandManager getCommandManager() {
        return commandManager;
    }

    /**
     * Gets the command interceptor listener
     */
    public CommandInterceptorListener getCommandInterceptorListener() {
        return commandInterceptorListener;
    }

    /**
     * Gets the GUI manager
     */
    public GUIManager getGUIManager() {
        return guiManager;
    }

    /**
     * Gets the inventory listener
     */
    public InventoryListener getInventoryListener() {
        return inventoryListener;
    }

    /**
     * Gets the X-API chat input manager
     */
    public ChatInputManager getChatInputManager() {
        return chatInputManager;
    }

    /**
     * Gets the update checker instance
     */
    public UpdateChecker getUpdateChecker() {
        return updateChecker;
    }

    public void setUpdateChecker(UpdateChecker checker) {
        this.updateChecker = checker;
    }

    public void syncCommandFilter() {
        if (commandFilterListener != null && configManager != null) {
            boolean hideMc = configManager.isHideMinecraftCommands();
            commandFilterListener.setFilterMinecraft(hideMc);
            commandFilterListener.setFilterBukkit(hideMc);
            commandFilterListener.setFilterPluginNamespaces(configManager.isHidePluginCommands());
        }
    }
}
