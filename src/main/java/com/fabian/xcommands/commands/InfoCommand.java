package com.fabian.xcommands.commands;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.managers.LanguageManager;
import com.fabian.xcommands.utils.CompatibilityUtils;
import com.fabian.xcommands.utils.TabCompleteProxy;
import org.bukkit.command.CommandSender;

public class InfoCommand {

    private final XCommands plugin;

    public InfoCommand(XCommands plugin) {
        this.plugin = plugin;
    }

    public boolean execute(CommandSender sender, String[] args) {
        LanguageManager lang = plugin.getLanguageManager();
        
        if (!sender.hasPermission("xcommands.admin.info")) {
            CompatibilityUtils.sendMessage(sender, lang.getMessageWithPrefix("no-permission"));
            return true;
        }

        if (args.length < 2) {
            CompatibilityUtils.sendMessage(sender, lang.getMessageWithPrefix("info-usage"));
            return true;
        }

        String cmdName = args[1].toLowerCase();
        CustomCommandExecutor cmd = plugin.getCommandManager().getCustomCommands().get(cmdName);

        if (cmd == null) {
            CompatibilityUtils.sendMessage(sender, lang.getMessageWithPrefix("command-not-found"));
            return true;
        }

        String none = lang.getMessage("gui-none");

        CompatibilityUtils.sendMessage(sender, lang.getMessage("info-header"));
        CompatibilityUtils.sendMessage(sender, lang.getMessage("info-title", cmd.getCommandName()));
        CompatibilityUtils.sendMessage(sender, lang.getMessage("info-perm", (cmd.getPermission().isEmpty() ? none : cmd.getPermission())));
        CompatibilityUtils.sendMessage(sender, lang.getMessage("info-cooldown", cmd.getCooldown()));
        CompatibilityUtils.sendMessage(sender, lang.getMessage("info-actions", cmd.getActions().size()));
        TabCompleteProxy.Target tabTarget = cmd.resolveTabCompleteTarget();
        CompatibilityUtils.sendMessage(sender, lang.getMessage("info-tabcomplete", tabTarget != null ? "/" + tabTarget.getLabel() : none));
        CompatibilityUtils.sendMessage(sender, lang.getMessage("info-desc", (cmd.getDescription().isEmpty() ? none : cmd.getDescription())));
        CompatibilityUtils.sendMessage(sender, lang.getMessage("info-footer"));

        return true;
    }
}
