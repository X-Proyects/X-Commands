package com.fabian.xcommands.managers;

import com.fabian.xapi.XAPI;
import com.fabian.xcommands.XCommands;

public class DependencyManager {

    private final XCommands plugin;

    public DependencyManager(XCommands plugin) {
        this.plugin = plugin;
    }

    public void loadDependencies() {
        try {
            plugin.getLogger().info("Loading runtime dependencies via X-API...");
            if (!XAPI.isInitialized()) {
                XAPI.init(plugin);
            }
            XAPI.loadAdventureLibraries();
            plugin.getLogger().info("All dependencies loaded successfully!");
        } catch (Throwable e) {
            plugin.getLogger().warning("Could not load optional Adventure libraries (" + e.getMessage() + "). Falling back to legacy/hex colors.");
        }
    }
}
