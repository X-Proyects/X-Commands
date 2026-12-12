package com.fabian.xcommands.managers;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.menus.*;
import com.fabian.xcommands.utils.DebugLogger;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manager responsible for opening all plugin menus by delegating to specific
 * menu classes
 */
public class GUIManager {

        private final MainMenu mainMenu;
        private final CommandEditMenu commandEditMenu;
        private final ActionsMenu actionsMenu;
        private final ActionEditMenu actionEditMenu;
        private final ActionTypeSelectionMenu actionTypeSelectionMenu;
        private final ConfirmDeleteMenu confirmDeleteMenu;
        private final Map<UUID, MainMenu.SortMode> playerSortModes = new ConcurrentHashMap<>();
        private final Map<UUID, String> playerSearchQueries = new ConcurrentHashMap<>();

        public GUIManager(XCommands plugin) {
                this.mainMenu = new MainMenu(plugin);
                this.commandEditMenu = new CommandEditMenu(plugin);
                this.actionsMenu = new ActionsMenu(plugin);
                this.actionEditMenu = new ActionEditMenu(plugin);
                this.actionTypeSelectionMenu = new ActionTypeSelectionMenu(plugin);
                this.confirmDeleteMenu = new ConfirmDeleteMenu(plugin);
        }

        public MainMenu.SortMode getSortMode(UUID uuid) {
                return playerSortModes.getOrDefault(uuid, MainMenu.SortMode.NAME);
        }

        public void setSortMode(UUID uuid, MainMenu.SortMode mode) {
                if (mode == null) {
                        playerSortModes.remove(uuid);
                } else {
                        playerSortModes.put(uuid, mode);
                }
        }

        public void clearPlayerSortMode(UUID uuid) {
                playerSortModes.remove(uuid);
        }

        public String getSearchQuery(UUID uuid) {
                return playerSearchQueries.getOrDefault(uuid, "");
        }

        public void setSearchQuery(UUID uuid, String query) {
                if (query == null || query.trim().isEmpty()) {
                        playerSearchQueries.remove(uuid);
                } else {
                        playerSearchQueries.put(uuid, query.trim());
                }
        }

        public void clearPlayerSearchQuery(UUID uuid) {
                playerSearchQueries.remove(uuid);
        }

        /**
         * Opens the main menu with all custom commands (default page 0)
         */
        public void openMainMenu(Player player) {
                DebugLogger.debug("Opening main menu for " + player.getName());
                openMainMenu(player, 0);
        }

        /**
         * Opens the main menu with all custom commands on a specific page
         */
        public void openMainMenu(Player player, int page) {
                UUID uuid = player.getUniqueId();
                mainMenu.open(player, page, getSortMode(uuid), getSearchQuery(uuid));
        }

        /**
         * Opens the edit menu for a specific command
         */
        public void openCommandEditMenu(Player player, String commandName) {
                DebugLogger.debug("Opening command edit menu: " + commandName + " for " + player.getName());
                commandEditMenu.open(player, commandName);
        }

        /**
         * Opens the confirmation menu for deletion
         */
        public void openConfirmationMenu(Player player, String commandName) {
                confirmDeleteMenu.open(player, commandName);
        }

        /**
         * Opens the actions list menu (default page 0)
         */
        public void openActionsMenu(Player player, String commandName) {
                actionsMenu.open(player, commandName, 0);
        }

        /**
         * Opens the actions list menu on a specific page
         */
        public void openActionsMenu(Player player, String commandName, int page) {
                actionsMenu.open(player, commandName, page);
        }

        /**
         * Opens the action type selection menu
         */
        public void openActionTypeSelectionMenu(Player player, String commandName, int actionIndex) {
                actionTypeSelectionMenu.open(player, commandName, actionIndex);
        }

        /**
         * Opens the specific action edit menu (Type and Value)
         */
        public void openActionEditMenu(Player player, String commandName, int actionIndex) {
                actionEditMenu.open(player, commandName, actionIndex);
        }

        /**
         * Reloads the GUI manager (placeholder)
         */
        public void reload() {
            // Nothing to reload here as menus are dynamic
        }
}
