package com.fabian.xcommands.menus;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.menus.MenuHolder;
import com.fabian.xcommands.menus.MenuHolder.MenuType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

/**
 * Menu for configuring PARTICLE actions
 */
public class ParticleMenu extends BaseMenu {

    public ParticleMenu(XCommands plugin) {
        super(plugin);
    }

    public void open(Player player, String commandName, int actionIndex) {
        CustomCommandExecutor executor = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase());
        if (executor == null || actionIndex < 0 || actionIndex >= executor.getActions().size())
            return;

        String currentAction = executor.getActions().get(actionIndex);

        // Parse: [PARTICLE] type;amount;ox;oy;oz
        String[] parts = parseParticle(currentAction);
        String type = parts[0];
        String amount = parts[1];
        String offsetX = parts[2];
        String offsetY = parts[3];
        String offsetZ = parts[4];

        Inventory inv = createInventory(
                new MenuHolder(MenuType.PARTICLE_MENU, commandName, actionIndex),
                27,
                lang.getMessage("gui-particle-menu-title", commandName));

        fillBackground(inv);

        // Particle Type (Slot 10)
        inv.setItem(10, createItem(Material.BLAZE_POWDER,
                lang.getMessage("gui-particle-type"),
                lang.getLore("gui-particle-type-lore", type)));

        // Amount (Slot 11)
        inv.setItem(11, createItem(Material.GOLD_NUGGET,
                lang.getMessage("gui-particle-amount"),
                lang.getLore("gui-particle-amount-lore", amount)));

        // Offset X (Slot 13)
        inv.setItem(13, createItem(Material.REDSTONE,
                lang.getMessage("gui-particle-offset-x"),
                lang.getLore("gui-particle-offset-lore", offsetX)));

        // Offset Y (Slot 14)
        inv.setItem(14, createItem(Material.EMERALD,
                lang.getMessage("gui-particle-offset-y"),
                lang.getLore("gui-particle-offset-lore", offsetY)));

        // Offset Z (Slot 15)
        inv.setItem(15, createItem(Material.LAPIS_LAZULI,
                lang.getMessage("gui-particle-offset-z"),
                lang.getLore("gui-particle-offset-lore", offsetZ)));

        // Live Preview (Slot 22)
        inv.setItem(22, createItem(Material.ENDER_EYE,
                lang.getMessage("gui-particle-preview"),
                lang.getLore("gui-particle-preview-lore")));

        // Confirm (Slot 26)
        inv.setItem(26, createItem(Material.LIME_DYE, lang.getMessage("gui-numeric-confirm")));

        // Back (Slot 18)
        addBackButton(inv, 18);

        smartOpenInventory(player, inv);
    }

    public static String[] parseParticle(String action) {
        String type = "FLAME";
        String amount = "10";
        String offsetX = "0.0";
        String offsetY = "0.0";
        String offsetZ = "0.0";

        if (action != null && action.contains("]")) {
            String content = action.substring(action.indexOf("]") + 1).trim();
            if (!content.isEmpty()) {
                if (content.contains(";")) {
                    String[] parts = content.split(";");
                    if (parts.length > 0 && !parts[0].trim().isEmpty()) type = parts[0].trim();
                    if (parts.length > 1 && !parts[1].trim().isEmpty()) amount = parts[1].trim();
                    if (parts.length > 2 && !parts[2].trim().isEmpty()) offsetX = parts[2].trim();
                    if (parts.length > 3 && !parts[3].trim().isEmpty()) offsetY = parts[3].trim();
                    if (parts.length > 4 && !parts[4].trim().isEmpty()) offsetZ = parts[4].trim();
                } else {
                    String[] parts = content.split("\\s+");
                    if (parts.length > 0 && !parts[0].trim().isEmpty()) type = parts[0].trim();
                    if (parts.length == 2) {
                        amount = parts[1].trim();
                    } else if (parts.length >= 4) {
                        offsetX = parts[1].trim();
                        offsetY = parts[2].trim();
                        offsetZ = parts[3].trim();
                        if (parts.length >= 5) {
                            amount = parts[4].trim();
                        }
                    }
                }
            }
        }

        if (amount.contains(".")) {
            try {
                amount = String.valueOf((int) Math.round(Double.parseDouble(amount)));
            } catch (NumberFormatException ignored) {
            }
        }

        return new String[] { type, amount, offsetX, offsetY, offsetZ };
    }
}
