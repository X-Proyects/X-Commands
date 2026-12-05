package com.fabian.xcommands.menus;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.menus.MenuHolder.MenuType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

/**
 * Menu for configuring [GAMEMODE] actions
 */
public class GamemodeMenu extends BaseMenu {

    public GamemodeMenu(XCommands plugin) {
        super(plugin);
    }

    public void open(Player player, String commandName, int actionIndex) {
        CustomCommandExecutor executor = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase());
        if (executor == null || actionIndex < 0 || actionIndex >= executor.getActions().size())
            return;

        String currentAction = executor.getActions().get(actionIndex);
        String[] parsed = parseGamemode(currentAction);
        String currentMode = parsed[0];
        String targetPlayer = parsed[1];

        Inventory inv = createInventory(
                new MenuHolder(MenuType.GAMEMODE_MENU, commandName, actionIndex),
                27,
                lang.getMessage("gui-gamemode-menu-title", commandName));

        fillBackground(inv);

        // Survival (Slot 10)
        inv.setItem(10, createModeItem(Material.IRON_SWORD, "gui-gamemode-survival", currentMode.equals("SURVIVAL")));

        // Creative (Slot 11)
        inv.setItem(11, createModeItem(Material.GRASS_BLOCK, "gui-gamemode-creative", currentMode.equals("CREATIVE")));

        // Adventure (Slot 12)
        inv.setItem(12, createModeItem(Material.FILLED_MAP, "gui-gamemode-adventure", currentMode.equals("ADVENTURE")));

        // Spectator (Slot 13)
        inv.setItem(13, createModeItem(Material.ENDER_EYE, "gui-gamemode-spectator", currentMode.equals("SPECTATOR")));

        // Target Player (Slot 16)
        String displayTarget = targetPlayer.isEmpty() ? lang.getMessage("gui-gamemode-self") : targetPlayer;
        inv.setItem(16, createItem(Material.PLAYER_HEAD,
                lang.getMessage("gui-gamemode-player"),
                lang.getMessage("gui-gamemode-player-lore", displayTarget).split("\\|")));

        // Confirm (Slot 26)
        inv.setItem(26, createItem(Material.LIME_DYE, lang.getMessage("gui-numeric-confirm")));

        // Back (Slot 18)
        addBackButton(inv, 18);

        smartOpenInventory(player, inv);
    }

    private org.bukkit.inventory.ItemStack createModeItem(Material mat, String nameKey, boolean selected) {
        String stateLine = selected ? lang.getMessage("gui-gamemode-selected") : lang.getMessage("gui-gamemode-select");
        return createItem(mat, lang.getMessage(nameKey), stateLine.split("\\|"));
    }

    public static String[] parseGamemode(String action) {
        String mode = "SURVIVAL";
        String target = "";

        if (action != null && action.contains("]")) {
            String content = action.substring(action.indexOf("]") + 1).trim();
            if (!content.isEmpty()) {
                String[] parts = content.split("[;\\s]+");
                if (parts.length > 0 && !parts[0].trim().isEmpty()) {
                    mode = normalizeMode(parts[0].trim());
                }
                if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                    String rawTarget = parts[1].trim();
                    if (!rawTarget.equalsIgnoreCase("self") && !rawTarget.equalsIgnoreCase("none")) {
                        target = rawTarget;
                    }
                }
            }
        }

        return new String[] { mode, target };
    }

    private static String normalizeMode(String raw) {
        switch (raw.toLowerCase()) {
            case "1":
            case "c":
            case "creative":
                return "CREATIVE";
            case "2":
            case "a":
            case "adventure":
                return "ADVENTURE";
            case "3":
            case "sp":
            case "spectator":
                return "SPECTATOR";
            case "0":
            case "s":
            case "survival":
            default:
                return "SURVIVAL";
        }
    }
}
