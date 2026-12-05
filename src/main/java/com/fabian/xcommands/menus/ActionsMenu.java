package com.fabian.xcommands.menus;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.utils.CompatibilityUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu to list and manage actions of a command
 */
public class ActionsMenu extends BaseMenu {

    public ActionsMenu(XCommands plugin) {
        super(plugin);
    }

    public void open(Player player, String commandName) {
        open(player, commandName, 0);
    }

    public void open(Player player, String commandName, int page) {
        CustomCommandExecutor cmd = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase());
        if (cmd == null) return;

        List<String> actions = cmd.getActions();
        int totalPages = Math.max(1, (int) Math.ceil(actions.size() / 45.0));
        page = Math.max(0, Math.min(page, totalPages - 1));

        Inventory inv = createInventory(new MenuHolder(MenuHolder.MenuType.ACTIONS, commandName, -1, page), 54, 
                lang.getMessage("gui-actions-title", commandName));

        int start = page * 45;
        for (int i = 0; i < 45 && (start + i) < actions.size(); i++) {
            inv.setItem(i, createActionItem(start + i, actions.get(start + i)));
        }

        fillBackground(inv);

        // Previous Page Button (Slot 47)
        if (page > 0) {
            inv.setItem(47, createItem(Material.ARROW,
                    lang.getMessage("gui-main-prev"),
                    lang.getMessage("gui-main-page", page).split("\\|")));
        }

        // Add Action button
        inv.setItem(49, createItem(Material.NETHER_STAR,
                lang.getMessage("gui-actions-add"),
                lang.getMessage("gui-actions-add-lore").split("\\|")));

        // Next Page Button (Slot 51)
        if (page + 1 < totalPages) {
            inv.setItem(51, createItem(Material.ARROW,
                    lang.getMessage("gui-main-next"),
                    lang.getMessage("gui-main-page", page + 2).split("\\|")));
        }

        // Back Button
        addBackButton(inv, 45);

        // Reorder Button
        inv.setItem(53, createItem(Material.HOPPER,
                lang.getMessage("gui-actions-reorder"),
                lang.getMessage("gui-actions-reorder-lore").split("\\|")));

        smartOpenInventory(player, inv);
    }

    private ItemStack createActionItem(int index, String action) {
        ItemStack item = new ItemStack(getActionMaterial(action));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            CompatibilityUtils.setDisplayName(meta, lang.getMessage("gui-actions-item-name", (index + 1)));

            String[] loreArr = lang.getMessage("gui-actions-item-lore", action).split("\\|");
            List<String> loreList = new ArrayList<>(java.util.Arrays.asList(loreArr));
            CompatibilityUtils.setLore(meta, loreList);

            // Store index in PersistentDataContainer
            meta.getPersistentDataContainer().set(keyActionIndex, PersistentDataType.INTEGER, index);

            item.setItemMeta(meta);
        }
        return item;
    }
}
