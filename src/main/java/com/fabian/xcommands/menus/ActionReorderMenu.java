package com.fabian.xcommands.menus;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.menus.MenuHolder;
import com.fabian.xcommands.menus.MenuHolder.MenuType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * Menu for reordering actions via Drag & Drop
 */
public class ActionReorderMenu extends BaseMenu {

    public ActionReorderMenu(XCommands plugin) {
        super(plugin);
    }

    public void open(Player player, String commandName) {
        open(player, commandName, 0);
    }

    public void open(Player player, String commandName, int page) {
        CustomCommandExecutor executor = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase());
        if (executor == null)
            return;

        List<String> actions = executor.getActions();
        int totalPages = Math.max(1, (int) Math.ceil(actions.size() / 36.0));
        page = Math.max(0, Math.min(page, totalPages - 1));

        Inventory inv = createInventory(
                new MenuHolder(MenuType.ACTION_REORDER, commandName, -1, page),
                54,
                lang.getMessage("gui-reorder-title", commandName));

        // Fill background for non-action slots (bottom rows)
        ItemStack glass = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 36; i < 54; i++) {
            inv.setItem(i, glass);
        }

        // Add actions for the active 36-slot page
        int start = page * 36;
        for (int i = 0; i < 36 && (start + i) < actions.size(); i++) {
            String action = actions.get(start + i);
            Material mat = getActionMaterial(action);

            ItemStack item = createItem(mat, "&e" + action,
                    lang.getMessage("gui-reorder-lore").split("\\|"));

            ItemMeta meta = item.getItemMeta();
            meta.getPersistentDataContainer().set(
                    new org.bukkit.NamespacedKey(plugin, "action_content"),
                    PersistentDataType.STRING,
                    action);
            meta.getPersistentDataContainer().set(
                    new org.bukkit.NamespacedKey(plugin, "reorder_uid"),
                    PersistentDataType.STRING,
                    java.util.UUID.randomUUID().toString());
            item.setItemMeta(meta);

            inv.setItem(i, item);
        }

        // Previous Page (Slot 47)
        if (page > 0) {
            inv.setItem(47, createItem(Material.ARROW,
                    lang.getMessage("gui-main-prev"),
                    lang.getMessage("gui-main-page", page).split("\\|")));
        }

        // Trash Can (Slot 49)
        inv.setItem(49, createItem(Material.BARRIER, lang.getMessage("gui-reorder-trash"),
                lang.getMessage("gui-reorder-trash-lore").split("\\|")));

        // Next Page (Slot 51)
        if (page + 1 < totalPages) {
            inv.setItem(51, createItem(Material.ARROW,
                    lang.getMessage("gui-main-next"),
                    lang.getMessage("gui-main-page", page + 2).split("\\|")));
        }

        // Go to Edit Actions (Slot 53)
        inv.setItem(53, createItem(Material.HOPPER,
                lang.getMessage("gui-reorder-edit"),
                lang.getMessage("gui-reorder-edit-lore").split("\\|")));

        // Back/Save Button (Slot 45)
        inv.setItem(45, createItem(Material.ARROW, lang.getMessage("gui-back"), lang.getMessage("gui-back-lore")));

        smartOpenInventory(player, inv);
    }
}
