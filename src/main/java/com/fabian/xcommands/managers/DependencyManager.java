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
            XAPI.loadAdventureLibraries();
            plugin.getLogger().info("All dependencies loaded successfully!");
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to load runtime dependencies! " + e.getMessage());
            e.printStackTrace();
        }
    }
}
