package com.fabian.xcommands.listeners;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.CompatibilityUtils;
import com.fabian.xcommands.utils.DebugLogger;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.ServerLoadEvent;

/**
 * Listens for players joining the server to notify about updates
 */
public class UpdateListener implements Listener {

    private final XCommands plugin;

    public UpdateListener(XCommands plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        DebugLogger.debug("Server load event received, checking for updates...");
        // Check for updates on server load (after "Done")
        if (plugin.getConfigManager().isCheckUpdates() && plugin.getUpdateChecker() != null) {
            plugin.getUpdateChecker().checkForUpdates();
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Check if notify-on-join is enabled
        if (!plugin.getConfigManager().getConfig().getBoolean("updates.notify-on-join", true)) {
            return;
        }

        // Check if player is OP or has permission
        if (!player.isOp() && !player.hasPermission("xcommands.admin.update")) {
            return;
        }

        // Check if an update is available
        if (plugin.getUpdateChecker() == null)
            return;

        if (plugin.getUpdateChecker().isUpdateAvailable()) {
            DebugLogger.debug("Update available notified to " + player.getName() + " (current=" + CompatibilityUtils.getVersion(plugin) + ", latest=" + plugin.getUpdateChecker().getLatestVersion() + ")");
            String latestVersion = plugin.getUpdateChecker().getLatestVersion();
            String currentVersion = CompatibilityUtils.getVersion(plugin);

            CompatibilityUtils.sendMessage(player,
                    plugin.getLanguageManager().getMessageWithPrefix("update-available", currentVersion, latestVersion));
            CompatibilityUtils.sendMessage(player, plugin.getLanguageManager().getMessageWithPrefix("update-download",
                    plugin.getUpdateChecker().getDownloadUrl()));
        }
    }
}
