package com.fabian.xcommands.menus;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.menus.MenuHolder.MenuType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public class NumericActionMenu extends BaseMenu {

        public NumericActionMenu(XCommands plugin) {
                super(plugin);
        }

        // Action types that use decimal display (others use integer)
        private static final java.util.Set<String> DECIMAL_TYPES = new java.util.HashSet<>(
                java.util.Arrays.asList("HEAL", "FEED", "IF_CHANCE", "IF_MONEY", "SOUND_VOLUME", "SOUND_PITCH"));

        public static String formatNumericValue(String actionType, double value) {
                boolean isDecimal = DECIMAL_TYPES.contains(actionType) || actionType.startsWith("SOUND_");
                if (!isDecimal) {
                        return String.valueOf((int) value);
                }
                BigDecimal bd = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
                String s = bd.toPlainString();
                if (!s.contains(".")) {
                        s = s + ".0";
                }
                return s;
        }

        public void open(Player player, String commandName, int actionIndex, String actionType, double currentValue) {
                Inventory inv = createInventory(
                                new MenuHolder(MenuType.NUMERIC_ACTION, commandName, actionIndex),
                                54,
                                lang.getMessage("gui-numeric-title", actionType));

                fillBackground(inv);

                String formattedValue = formatNumericValue(actionType, currentValue);

                // Current Value Display (Center)
                ItemStack center = createItem(Material.PAPER,
                                "&e" + actionType + ": &f" + formattedValue,
                                lang.getMessage("gui-numeric-current"));
                // Store current value in PDC
                ItemMeta meta = center.getItemMeta();
                meta.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin, "numeric_value"),
                                PersistentDataType.DOUBLE, currentValue);
                meta.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin, "action_type_tag"),
                                PersistentDataType.STRING, actionType);
                center.setItemMeta(meta);
                inv.setItem(13, center);

                // Step labels depend on action type
                String[] steps;
                if ("SOUND_VOLUME".equals(actionType)) {
                        steps = new String[]{ "0.1", "0.2", "0.5", "1", "2", "5", "10" };
                } else if ("SOUND_PITCH".equals(actionType)) {
                        steps = new String[]{ "0.05", "0.1", "0.2", "0.3", "0.5", "0.8", "1" };
                } else if ("DELAY".equals(actionType)) {
                        steps = new String[]{ "1", "2", "5", "10", "20", "40", "60" };
                } else {
                        steps = new String[]{ "1", "5", "10", "50", "100", "1000", "5000" };
                }

                // Add Buttons — row 4 (slots 28-34)
                int[] addSlots = { 28, 29, 30, 31, 32, 33, 34 };
                for (int i = 0; i < addSlots.length; i++) {
                        inv.setItem(addSlots[i], createItem(Material.LIME_WOOL, "&a+" + steps[i],
                                        lang.getMessage("gui-numeric-add")));
                }

                // Subtract Buttons — row 5 (slots 37-43)
                int[] subSlots = { 37, 38, 39, 40, 41, 42, 43 };
                for (int i = 0; i < subSlots.length; i++) {
                        inv.setItem(subSlots[i], createItem(Material.RED_WOOL, "&c-" + steps[i],
                                        lang.getMessage("gui-numeric-subtract")));
                }

                // Reset to zero (Barrier) — slot 49
                inv.setItem(49, createItem(Material.BARRIER, lang.getMessage("gui-numeric-reset"),
                                lang.getMessage("gui-numeric-reset-lore")));

                // Confirm (Lime Dye) — slot 53
                inv.setItem(53, createItem(Material.LIME_DYE, lang.getMessage("gui-numeric-confirm")));

                // Back — slot 45
                addBackButton(inv, 45);

                smartOpenInventory(player, inv);
        }
}
