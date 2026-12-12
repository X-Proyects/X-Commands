package com.fabian.xcommands.menus;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xapi.utils.ItemBuilder;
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

        int[] depths = computeNestingDepths(actions);

        int start = page * 45;
        for (int i = 0; i < 45 && (start + i) < actions.size(); i++) {
            inv.setItem(i, createActionItem(start + i, actions.get(start + i), depths[start + i]));
        }

        fillBackground(inv);

        // Previous Page Button (Slot 47)
        if (page > 0) {
            inv.setItem(47, createItem(Material.ARROW,
                    lang.getMessage("gui-main-prev"),
                    lang.getLore("gui-main-page", page)));
        }

        // Add Action button
        inv.setItem(49, createItem(Material.NETHER_STAR,
                lang.getMessage("gui-actions-add"),
                lang.getLore("gui-actions-add-lore")));

        // Next Page Button (Slot 51)
        if (page + 1 < totalPages) {
            inv.setItem(51, createItem(Material.ARROW,
                    lang.getMessage("gui-main-next"),
                    lang.getLore("gui-main-page", page + 2)));
        }

        // Back Button
        addBackButton(inv, 45);

        // Reorder Button
        inv.setItem(53, createItem(Material.HOPPER,
                lang.getMessage("gui-actions-reorder"),
                lang.getLore("gui-actions-reorder-lore")));

        smartOpenInventory(player, inv);
    }

    private int[] computeNestingDepths(List<String> actions) {
        int[] depths = new int[actions.size()];
        int bracketDepth = 0;
        boolean singleLineIndent = false;

        for (int i = 0; i < actions.size(); i++) {
            String trimmed = actions.get(i) != null ? actions.get(i).trim() : "";
            if (trimmed.equals("]")) {
                singleLineIndent = false;
                bracketDepth = Math.max(0, bracketDepth - 1);
                depths[i] = bracketDepth;
            } else {
                int effectiveDepth = bracketDepth + (singleLineIndent && !trimmed.equals("[") ? 1 : 0);
                depths[i] = effectiveDepth;
                if (trimmed.equals("[")) {
                    singleLineIndent = false;
                    bracketDepth++;
                } else {
                    String upper = trimmed.toUpperCase(java.util.Locale.ROOT);
                    if (upper.startsWith("[IF_") || upper.startsWith("![IF_")) {
                        boolean hasOpenBracketNext = (i + 1 < actions.size())
                                && actions.get(i + 1) != null
                                && actions.get(i + 1).trim().equals("[");
                        singleLineIndent = !hasOpenBracketNext;
                    } else {
                        singleLineIndent = false;
                    }
                }
            }
        }
        return depths;
    }

    private ItemStack createActionItem(int index, String action, int depth) {
        String indent = "";
        if (depth > 0) {
            StringBuilder sb = new StringBuilder();
            for (int d = 1; d < depth; d++) {
                sb.append("  ");
            }
            sb.append("&8↳ ");
            indent = sb.toString();
        }

        String baseName = lang.getMessage("gui-actions-item-name", (index + 1));
        String displayName = depth > 0 ? indent + baseName : baseName;

        String[] rawLore = lang.getLore("gui-actions-item-lore", action);
        List<String> loreList = new ArrayList<>();
        if (depth > 0) {
            loreList.add(lang.getMessage("gui-actions-block-depth", depth));
        }
        for (String line : rawLore) {
            loreList.add(line);
        }

        ItemBuilder builder = ItemBuilder.of(getActionMaterial(action))
                .name(displayName)
                .lore(loreList);
        if (action != null && action.trim().toUpperCase(java.util.Locale.ROOT).startsWith("![IF_")) {
            builder.glow(true);
        }

        ItemStack item = builder.build();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(keyActionIndex, PersistentDataType.INTEGER, index);
            item.setItemMeta(meta);
        }
        return item;
    }
}
