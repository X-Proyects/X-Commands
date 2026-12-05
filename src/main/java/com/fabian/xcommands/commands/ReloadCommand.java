package com.fabian.xcommands.commands;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.CompatibilityUtils;
import com.fabian.xcommands.utils.DebugLogger;
import org.bukkit.command.CommandSender;

public class ReloadCommand {

    private final XCommands plugin;

    public ReloadCommand(XCommands plugin) {
        this.plugin = plugin;
    }

    public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("xcommands.admin.reload")) {
            CompatibilityUtils.sendMessage(sender, plugin.getLanguageManager().getMessageWithPrefix("no-permission"));
            return true;
        }

        try {
            DebugLogger.debug("Reload requested by " + sender.getName());
            // Reload all managers
            plugin.getConfigManager().reload();
            // Keep the unified DebugLogger in sync with the (possibly changed) config
            DebugLogger.setDebug(plugin.getConfig().getBoolean("debug", false));
            plugin.getLanguageManager().reload();
            plugin.getConditionManager().reload();
            plugin.getActionManager().reload();
            plugin.getCooldownManager().reload();
            plugin.getCommandManager().reload();
            plugin.getCommandInterceptorListener().rebuildAliasLookup();
            
            // Re-load GUI manager if needed
            plugin.getGUIManager().reload();

            CompatibilityUtils.sendMessage(sender, plugin.getLanguageManager().getMessageWithPrefix("reload-success"));
            DebugLogger.debug("Reload completed successfully");
        } catch (Exception e) {
            plugin.logError("Error reloading plugin: " + e.getMessage());
            e.printStackTrace();
            DebugLogger.debug("Reload failed: " + e.getMessage());
            CompatibilityUtils.sendMessage(sender, plugin.getLanguageManager().getMessageWithPrefix("reload-error"));
        }

        return true;
    }
}
