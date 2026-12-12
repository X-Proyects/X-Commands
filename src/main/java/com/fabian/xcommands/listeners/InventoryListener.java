package com.fabian.xcommands.listeners;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.utils.DebugLogger;
import com.fabian.xcommands.actions.ParticleAction;
import com.fabian.xcommands.menus.TitleMenu;
import com.fabian.xcommands.menus.TeleportMenu;
import com.fabian.xcommands.menus.EffectMenu;
import com.fabian.xcommands.menus.GiveMenu;
import com.fabian.xcommands.menus.ParticleMenu;
import com.fabian.xcommands.menus.ActionReorderMenu;
import com.fabian.xcommands.menus.NumericActionMenu;
import com.fabian.xcommands.menus.AliasMenu;
import com.fabian.xcommands.menus.SoundMenu;
import com.fabian.xcommands.menus.GamemodeMenu;
import com.fabian.xcommands.menus.MaterialPickerMenu;
import com.fabian.xcommands.menus.SoundPickerMenu;
import com.fabian.xcommands.menus.EffectPickerMenu;
import com.fabian.xcommands.menus.ParticlePickerMenu;
import com.fabian.xcommands.menus.WorldPickerMenu;
import com.fabian.xcommands.menus.SettingsMenu;
import com.fabian.xcommands.menus.PlayerPickerMenu;
import com.fabian.xcommands.menus.MenuHolder;
import com.fabian.xcommands.menus.MenuHolder.MenuType;
import com.fabian.xcommands.utils.CompatibilityUtils;
import com.fabian.xcommands.utils.SoundUtils;
import com.fabian.xapi.input.ChatInputManager;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.InventoryUtil;
import com.fabian.xapi.utils.ParticleUtil;
import com.fabian.xapi.utils.PlayerUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InventoryListener implements Listener {

    private final XCommands plugin;
    private final Map<UUID, Long> closeWarningTimestamps = new ConcurrentHashMap<>();
    private final Map<UUID, Long> scheduledTransitions = new ConcurrentHashMap<>();
    private static final long INPUT_TIMEOUT_TICKS = 600L; // 30 seconds

    // Cached Keys
    private final NamespacedKey keyCommandName;
    private final NamespacedKey keyActionIndex;
    private final NamespacedKey keyActionType;

    public InventoryListener(XCommands plugin) {
        this.plugin = plugin;

        // Initialize keys once
        this.keyCommandName = new NamespacedKey(plugin, "command_name");
        this.keyActionIndex = new NamespacedKey(plugin, "action_index");
        this.keyActionType = new NamespacedKey(plugin, "action_type");
    }

    @EventHandler
    public void onPlayerQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        closeWarningTimestamps.remove(uuid);
        scheduledTransitions.remove(uuid);
        plugin.getCommandManager().clearPlayerCooldowns(uuid);
        plugin.getGUIManager().clearPlayerSortMode(uuid);
        plugin.getGUIManager().clearPlayerSearchQuery(uuid);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder)) {
            return;
        }

        // Clear cursor to prevent ghost items
        if (event.getPlayer().getItemOnCursor() != null
                && event.getPlayer().getItemOnCursor().getType() != Material.AIR) {
            
            MenuHolder holder = (MenuHolder) event.getInventory().getHolder();
            // If in ACTION_REORDER, handle cursor item BEFORE clearing it
            if (holder.getMenuType() == MenuType.ACTION_REORDER) {
                ItemStack cursor = event.getPlayer().getItemOnCursor();
                org.bukkit.inventory.Inventory topInv = event.getInventory();
                for (int i = 0; i < 36; i++) {
                    if (topInv.getItem(i) == null || topInv.getItem(i).getType() == Material.AIR) {
                        topInv.setItem(i, cursor);
                        break;
                    }
                }
            }
            
            event.getPlayer().setItemOnCursor(null);
        }

        UUID uuid = event.getPlayer().getUniqueId();

        // Check if there's a scheduled transition (within last 1500ms)
        if (scheduledTransitions.containsKey(uuid)) {
            long transitionTime = scheduledTransitions.remove(uuid); // Consume the transition
            if (System.currentTimeMillis() - transitionTime < 1500) {
                // This is a scheduled transition, allow it
                return;
            }
        }

        ChatInputManager chatManager = plugin.getChatInputManager();
        if (chatManager != null && event.getPlayer() instanceof Player && chatManager.isWaiting((Player) event.getPlayer())) {
            return; // Player is typing in chat, do not warn about unsaved changes
        }

        MenuHolder holder = (MenuHolder) event.getInventory().getHolder();
        if (holder.getMenuType() == MenuType.CONFIRM_DELETE) {
            return;
        }

        String cmdName = holder.getCommandName();

        // Automatically save reordered actions on close, so that changes are tracked
        if (holder.getMenuType() == MenuType.ACTION_REORDER) {
            saveReorderedActions((Player) event.getPlayer(), event.getInventory(), cmdName, holder.getPage());
        }

        if (cmdName != null && plugin.getCommandManager().isDirty(cmdName)) {
            long currentTime = System.currentTimeMillis();

            if (closeWarningTimestamps.containsKey(uuid)) {
                long lastTime = closeWarningTimestamps.get(uuid);
                if (currentTime - lastTime < 5000) {
                    // User confirmed exit
                    closeWarningTimestamps.remove(uuid);
                    event.getPlayer().sendMessage(plugin.getLanguageManager().getMessageWithPrefix("changes-discarded"));
                    plugin.getCommandManager().reloadCommand(cmdName);
                    return;
                }
            }

            // First attempt or expired time: Re-open and Warn
            closeWarningTimestamps.put(uuid, currentTime);

            // Re-open inventory to cancel close
            SchedulerUtil.runForPlayer(plugin, event.getPlayer(), () -> {
                event.getPlayer().openInventory(event.getInventory());
            });
            
            event.getPlayer().sendMessage(plugin.getLanguageManager().getMessageWithPrefix("unsaved-changes-warning"));
        }
    }

    @EventHandler
    public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();

        // Block clicks during transitions (with 500ms safety timeout)
        if (scheduledTransitions.containsKey(player.getUniqueId())) {
            long time = scheduledTransitions.get(player.getUniqueId());
            if (System.currentTimeMillis() - time > 500) {
                scheduledTransitions.remove(player.getUniqueId());
            } else {
                event.setCancelled(true);
                return;
            }
        }

        MenuHolder holder = (MenuHolder) event.getInventory().getHolder();
        event.setCancelled(true);

        // Guard against clicks in the player's own bottom inventory triggering menu buttons
        if (event.getClickedInventory() == null || event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        String cmdName = holder.getCommandName();
        DebugLogger.debug("Inventory click: type=" + holder.getMenuType() + " slot=" + event.getSlot() + " cmd=" + cmdName + " player=" + player.getName());

        // Allow REORDER menu to handle clicks on empty slots (for placing items)
        if (holder.getMenuType() == MenuType.ACTION_REORDER) {
            handleActionReorderMenu(event, player, clicked, holder);
            return;
        }

        if (clicked == null || clicked.getType() == Material.AIR || clicked.getItemMeta() == null)
            return;

        ItemMeta meta = clicked.getItemMeta();
        // Ignore filler items with empty name " "
        if (com.fabian.xcommands.utils.ColorUtils.stripColor(com.fabian.xcommands.utils.CompatibilityUtils.getDisplayName(meta)).trim().isEmpty()) {
            return;
        }

        switch (holder.getMenuType()) {
            case MAIN:
                handleMainMenu(event, player, clicked, meta, holder);
                break;

            case EDIT:
                handleEditMenu(event, player, clicked, meta, cmdName);
                break;

            case CONFIRM_DELETE:
                handleConfirmDelete(player, clicked, cmdName);
                break;

            case ACTIONS:
                handleActionsMenu(event, player, clicked, meta, holder);
                break;

            case ACTION_EDIT:
                handleActionEditMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;

            case ACTION_TYPE_SELECTION:
                handleActionTypeSelection(event, player, clicked, meta, cmdName, holder.getActionIndex());
                break;

            case NUMERIC_ACTION:
                handleNumericActionMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;

            case TITLE_MENU:
                handleTitleMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;

            case ALIAS_MENU:
                handleAliasMenu(event, player, clicked, cmdName);
                break;

            case GIVE_MENU:
                handleGiveMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;
            case TELEPORT_MENU:
                handleTeleportMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;
            case EFFECT_MENU:
                handleEffectMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;
            case PARTICLE_MENU:
                handleParticleMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;
            case SOUND_MENU:
                handleSoundMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;
            case GAMEMODE_MENU:
                handleGamemodeMenu(event, player, clicked, cmdName, holder.getActionIndex());
                break;
            default:
                break;
        }
    }

    private void handleMainMenu(InventoryClickEvent event, Player player, ItemStack clicked, ItemMeta meta,
            MenuHolder holder) {
        int page = holder.getPage();
        int slot = event.getSlot();

        // Check command items first so commands using BOOK/ARROW/HOPPER/NETHER_STAR icons work properly
        String targetCmd = meta.getPersistentDataContainer().get(keyCommandName, PersistentDataType.STRING);
        if (targetCmd != null) {
            if (event.getClick() == ClickType.RIGHT) {
                showActionsInChat(player, targetCmd);
                player.closeInventory();
            } else {
                plugin.getGUIManager().openCommandEditMenu(player, targetCmd);
            }
            return;
        }

        // Bottom-left Sort button (Slot 45)
        if (slot == 45) {
            com.fabian.xcommands.menus.MainMenu.SortMode current = plugin.getGUIManager().getSortMode(player.getUniqueId());
            com.fabian.xcommands.menus.MainMenu.SortMode next = event.isRightClick() ? current.previous() : current.next();
            plugin.getGUIManager().setSortMode(player.getUniqueId(), next);
            plugin.getGUIManager().openMainMenu(player, 0);
            return;
        }

        // Previous Page button (Slot 46)
        if (slot == 46 && clicked.getType() == Material.ARROW && page > 0) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            plugin.getGUIManager().openMainMenu(player, page - 1);
            return;
        }

        // Settings button (Slot 48)
        if (slot == 48 && clicked.getType() == Material.COMPARATOR) {
            if (!hasPermission(player, "xcommands.admin.reload")) {
                return;
            }
            scheduleTransition(player, () -> new SettingsMenu(plugin, player).open(player));
            return;
        }

        // Create Command button (Slot 49)
        if (slot == 49 && clicked.getType() == Material.NETHER_STAR) {
            if (!player.isOp() && !player.hasPermission("xcommands.admin.create")) {
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("no-permission"));
                return;
            }
            requestChatInput(player, "NEW", InputType.CREATE_COMMAND, -1);
            return;
        }

        // Search Commands button (Slot 50, right side of Nether Star)
        if (slot == 50 && clicked.getType() == Material.COMPASS) {
            String activeQuery = plugin.getGUIManager().getSearchQuery(player.getUniqueId());
            if (!activeQuery.isEmpty() && event.isRightClick()) {
                plugin.getGUIManager().setSearchQuery(player.getUniqueId(), "");
                SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
                plugin.getGUIManager().openMainMenu(player, 0);
            } else {
                requestChatInput(player, "SEARCH", InputType.COMMAND_SEARCH, -1);
            }
            return;
        }

        // Clear Search button (Slot 51)
        if (slot == 51 && clicked.getType() == Material.BARRIER) {
            plugin.getGUIManager().setSearchQuery(player.getUniqueId(), "");
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            plugin.getGUIManager().openMainMenu(player, 0);
            return;
        }

        // Next Page button (Slot 52)
        if (slot == 52 && clicked.getType() == Material.ARROW) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            plugin.getGUIManager().openMainMenu(player, page + 1);
            return;
        }

        // Help button (Slot 53)
        if (slot == 53 && clicked.getType() == Material.BOOK) {
            player.closeInventory();
            player.performCommand("xc");
        }
    }

    private void handleEditMenu(InventoryClickEvent event, Player player, ItemStack clicked, ItemMeta meta,
            String cmdName) {
        int slot = event.getSlot();

        // Check permission once for most edit actions (45 = Back, 53 = Delete)
        if (slot != 45 && !hasPermission(player, "xcommands.admin.edit")) {
            if (slot != 53 || !hasPermission(player, "xcommands.admin.delete")) {
                return;
            }
        }

        switch (slot) {
            case 10: // Name
                requestChatInput(player, cmdName, InputType.COMMAND_NAME, -1);
                break;

            case 11: // Description
                requestChatInput(player, cmdName, InputType.COMMAND_DESCRIPTION, -1);
                break;

            case 12: // Permission
                requestChatInput(player, cmdName, InputType.COMMAND_PERMISSION, -1);
                break;

            case 13: // Registration Toggle
                scheduleTransition(player, () -> {
                    plugin.getCommandManager().toggleCommandRegistration(cmdName);
                    SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
                    plugin.getGUIManager().openCommandEditMenu(player, cmdName);
                });
                break;

            case 15: // Actions Menu
                scheduleTransition(player, () -> {
                    plugin.getGUIManager().openActionsMenu(player, cmdName);
                });
                break;

            case 16: // Reorder Menu
                scheduleTransition(player, () -> {
                    new ActionReorderMenu(plugin).open(player, cmdName, 0);
                });
                break;

            case 19: // Cooldown -> NumericActionMenu
                CustomCommandExecutor cdExec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
                double currentCooldown = cdExec != null ? cdExec.getCooldown() : 0;
                scheduleTransition(player, () -> new NumericActionMenu(plugin).open(player, cmdName, -1, "COMMAND_COOLDOWN", currentCooldown));
                break;

            case 20: // Aliases
                scheduleTransition(player, () -> {
                    new AliasMenu(plugin).open(player, cmdName);
                });
                break;

            case 21: // Interval -> NumericActionMenu
                CustomCommandExecutor intExec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
                double currentInterval = intExec != null ? intExec.getInterval() : 0;
                scheduleTransition(player, () -> new NumericActionMenu(plugin).open(player, cmdName, -1, "COMMAND_INTERVAL", currentInterval));
                break;

            case 22: // Material/Icon Change
                scheduleTransition(player, () -> MaterialPickerMenu.forCommandIcon(plugin, player, cmdName).open(player));
                break;

            case 28: // World Restriction
                scheduleTransition(player, () -> WorldPickerMenu.forCommandWorld(plugin, player, cmdName).open(player));
                break;

            case 29: // Display Name
                requestChatInput(player, cmdName, InputType.COMMAND_DISPLAYNAME, -1);
                break;

            case 33: // Test Command
                CustomCommandExecutor testExec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
                if (testExec != null) {
                    SoundUtils.playSound(player, "ENTITY_PLAYER_LEVELUP", 0.7f, 1.4f);
                    plugin.getActionManager().executeActions(player, new java.util.ArrayList<>(testExec.getActions()));
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-test-executed", cmdName));
                }
                break;

            case 34: // Clone / Duplicate Command
                if (!hasPermission(player, "xcommands.admin.create"))
                    return;
                String clonedName = plugin.getCommandManager().cloneCommand(cmdName);
                if (clonedName != null) {
                    SoundUtils.playSound(player, "ENTITY_EXPERIENCE_ORB_PICKUP", 1.0f, 1.2f);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-cloned", cmdName, clonedName));
                    scheduleTransition(player, () -> plugin.getGUIManager().openCommandEditMenu(player, clonedName));
                }
                break;

            case 45: // Back Button
                SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
                scheduleTransition(player, () -> {
                    plugin.getGUIManager().openMainMenu(player);
                });
                break;

            case 49: // Save Changes
                scheduleTransition(player, () -> {
                    plugin.getCommandManager().saveCommand(cmdName);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-saved"));
                    plugin.getGUIManager().openMainMenu(player);
                });
                break;

            case 53: // Delete Command
                if (!hasPermission(player, "xcommands.admin.delete"))
                    return;
                scheduleTransition(player, () -> {
                    plugin.getGUIManager().openConfirmationMenu(player, cmdName);
                });
                break;

            default:
                break;
        }
    }

    private void handleConfirmDelete(Player player, ItemStack clicked, String cmdName) {
        if (clicked.getType() == Material.LIME_CONCRETE) {
            if (!hasPermission(player, "xcommands.admin.delete")) {
                player.closeInventory();
                return;
            }
            if (plugin.getCommandManager().deleteCommand(cmdName)) {
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-deleted-success"));
                plugin.getGUIManager().openMainMenu(player);
            }
        } else if (clicked.getType() == Material.RED_CONCRETE) {
            // Cancel deletion - don't show unsaved changes warning
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openCommandEditMenu(player, cmdName);
            });
        }
    }

    private void handleActionsMenu(InventoryClickEvent event, Player player, ItemStack clicked, ItemMeta meta,
            MenuHolder holder) {
        String cmdName = holder.getCommandName();
        int page = holder.getPage();
        int slot = event.getSlot();

        if (clicked.getType() == Material.ARROW) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                if (slot == 47 && page > 0) {
                    plugin.getGUIManager().openActionsMenu(player, cmdName, page - 1);
                } else if (slot == 51) {
                    plugin.getGUIManager().openActionsMenu(player, cmdName, page + 1);
                } else {
                    plugin.getGUIManager().openCommandEditMenu(player, cmdName);
                }
            });
            return;
        }

        if (clicked.getType() == Material.HOPPER) {
            scheduleTransition(player, () -> {
                new ActionReorderMenu(plugin).open(player, cmdName, 0);
            });
            return;
        }

        if (clicked.getType() == Material.NETHER_STAR && !meta.getPersistentDataContainer().has(keyActionIndex, PersistentDataType.INTEGER)) {
            if (!hasPermission(player, "xcommands.admin.edit"))
                return;

            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
            if (exec != null) {
                scheduleTransition(player, () -> {
                    plugin.getGUIManager().openActionTypeSelectionMenu(player, cmdName, -1);
                });
            }
            return;
        }

        // Identify if it's an action item by checking for the action_index key
        if (meta.getPersistentDataContainer().has(keyActionIndex, PersistentDataType.INTEGER)) {
            int index = meta.getPersistentDataContainer().get(keyActionIndex, PersistentDataType.INTEGER);
            
            if (event.getClick() == ClickType.SHIFT_RIGHT || event.getClick() == ClickType.SHIFT_LEFT) {
                if (!hasPermission(player, "xcommands.admin.edit"))
                    return;

                CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
                if (exec != null) {
                    List<String> actions = exec.getActions();
                    if (index >= 0 && index < actions.size()) {
                        actions.remove(index);
                        plugin.getCommandManager().markDirty(cmdName);
                        scheduleTransition(player, () -> {
                            plugin.getGUIManager().openActionsMenu(player, cmdName, page);
                        });
                    }
                }
            } else {
                if (!hasPermission(player, "xcommands.admin.edit"))
                    return;

                scheduleTransition(player, () -> {
                    plugin.getGUIManager().openActionEditMenu(player, cmdName, index);
                });
            }
        }
    }

    private void handleActionEditMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName, int actionIdx) {
        if (clicked.getType() == Material.ARROW) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionsMenu(player, cmdName);
            });
            return;
        }

        if (clicked.getType() == Material.COMPARATOR) {
            if (!hasPermission(player, "xcommands.admin.edit"))
                return;

            // Right-Click toggles '!' negation directly on conditional actions ([IF_*] <-> ![IF_*])
            if (event.isRightClick()) {
                CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
                if (exec != null && actionIdx >= 0 && actionIdx < exec.getActions().size()) {
                    String current = exec.getActions().get(actionIdx).trim();
                    String upper = current.toUpperCase(java.util.Locale.ROOT);
                    if (upper.startsWith("[IF_") || upper.startsWith("![IF_")) {
                        String toggled = upper.startsWith("!") ? current.substring(1) : "!" + current;
                        plugin.getCommandManager().editAction(cmdName, actionIdx, toggled);
                        plugin.getCommandManager().markDirty(cmdName);
                        SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, upper.startsWith("!") ? 0.9f : 1.2f);
                        String typeLabel = toggled.contains("]") ? toggled.substring(0, toggled.indexOf("]") + 1) : toggled;
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-condition-toggled", typeLabel));
                        scheduleTransition(player, () -> plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIdx));
                        return;
                    }
                }
            }

            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionTypeSelectionMenu(player, cmdName, actionIdx);
            });
        } else if (clicked.getType() == Material.PAPER) {
            if (!hasPermission(player, "xcommands.admin.edit"))
                return;

            // Get current action to determine which menu to open
            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
            if (exec != null && actionIdx >= 0 && actionIdx < exec.getActions().size()) {
                String action = exec.getActions().get(actionIdx);
                String actionType = "MESSAGE";

                if (action.trim().equals("[") || action.trim().equals("]")) {
                    actionType = action.trim();
                } else if (action.startsWith("[") || action.startsWith("![")) {
                    int start = action.indexOf("[") + 1;
                    int end = action.indexOf("]");
                    if (end != -1) {
                        actionType = action.substring(start, end);
                    }
                }

                // Route to specialized menu based on action type
                switch (actionType.toUpperCase()) {
                    case "GIVE_MONEY":
                    case "TAKE_MONEY":
                    case "DAMAGE":
                    case "DELAY":
                    case "HEAL":
                    case "FEED":
                    case "IF_CHANCE":
                    case "IF_MONEY":
                        // Open numeric menu
                        double currentValue = 0;
                        try {
                            String valueStr = action.substring(action.indexOf("]") + 1).trim();
                            currentValue = Double.parseDouble(valueStr);
                        } catch (Exception ignored) {
                        }

                        final double finalValue = currentValue;
                        final String finalType = actionType;
                        scheduleTransition(player, () -> {
                            new NumericActionMenu(plugin).open(player, cmdName, actionIdx, finalType, finalValue);
                        });
                        break;

                    case "TITLE":
                        // Open title menu
                        scheduleTransition(player, () -> {
                            new TitleMenu(plugin).open(player, cmdName, actionIdx);
                        });
                        break;

                    case "TELEPORT":
                        // Open teleport menu
                        scheduleTransition(player, () -> {
                            new TeleportMenu(plugin).open(player, cmdName, actionIdx);
                        });
                        break;

                    case "EFFECT":
                        // Open effect menu
                        scheduleTransition(player, () -> {
                            new EffectMenu(plugin).open(player, cmdName, actionIdx);
                        });
                        break;

                    case "GIVE":
                        // Open give menu
                        scheduleTransition(player, () -> {
                            new GiveMenu(plugin).open(player, cmdName, actionIdx);
                        });
                        break;

                    case "PARTICLE":
                        // Open particle menu
                        scheduleTransition(player, () -> {
                            new ParticleMenu(plugin).open(player, cmdName, actionIdx);
                        });
                        break;

                    case "SOUND":
                        // Open sound menu
                        scheduleTransition(player, () -> {
                            new SoundMenu(plugin).open(player, cmdName, actionIdx);
                        });
                        break;

                    case "GAMEMODE":
                        // Open gamemode menu
                        scheduleTransition(player, () -> {
                            new GamemodeMenu(plugin).open(player, cmdName, actionIdx);
                        });
                        break;

                    case "IF_WORLD":
                        scheduleTransition(player, () -> WorldPickerMenu.forIfWorld(plugin, player, cmdName, actionIdx).open(player));
                        break;

                    case "IF_OP":
                    case "CLOSE":
                    case "CLOSE_INVENTORY":
                    case "[":
                    case "]":
                        // IF_OP, CLOSE, CLOSE_INVENTORY, and brackets do not take values
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-no-value-needed"));
                        break;
                        
                    // For simple text actions, use chat input
                    case "MESSAGE":
                    case "BROADCAST":
                    case "ACTIONBAR":
                    case "CONSOLE":
                    case "PLAYER":
                    case "KICK":
                    case "BUNGEE":
                    case "VELOCITY":
                    case "SEND_TO":
                    case "SENT_TO":
                    default:
                        requestChatInput(player, cmdName, InputType.ACTION_CONTENT, actionIdx);
                        break;
                }
            }
        }
    }

    private void handleActionTypeSelection(org.bukkit.event.inventory.InventoryClickEvent event, Player player, ItemStack clicked, ItemMeta meta, String cmdName,
            int actionIndex) {
        if (clicked.getType() == Material.ARROW) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                if (actionIndex == -1) {
                    plugin.getGUIManager().openActionsMenu(player, cmdName);
                } else {
                    CustomCommandExecutor executor = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
                    if (executor != null && actionIndex >= executor.getActions().size()) {
                        plugin.getGUIManager().openActionsMenu(player, cmdName);
                    } else {
                        plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex);
                    }
                }
            });
            return;
        }

        // Try to get action tag from PDC first (Robust method)
        String tag = null;
        if (meta.getPersistentDataContainer().has(keyActionType, PersistentDataType.STRING)) {
            tag = meta.getPersistentDataContainer().get(keyActionType, PersistentDataType.STRING);
        }

        // Fallback to Display Name parsing (Legacy method)
        if (tag == null) {
            tag = com.fabian.xcommands.utils.ColorUtils.stripColor(com.fabian.xcommands.utils.CompatibilityUtils.getDisplayName(meta)).toUpperCase().replace(" ", "_");
            // Map legacy localized names to tags
            if (tag.equals("DAR_ITEM"))
                tag = "GIVE";
            if (tag.equals("TELETRANSPORTE"))
                tag = "TELEPORT";
            if (tag.equals("ESPERA_(TICKS)"))
                tag = "DELAY";
            if (tag.equals("CONSOLA"))
                tag = "CONSOLE";
            if (tag.equals("JUGADOR"))
                tag = "PLAYER";
            if (tag.equals("EXPULSAR"))
                tag = "KICK";
            if (tag.equals("CERRAR_INV"))
                tag = "CLOSE_INVENTORY";
        }

        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
        if (exec != null) {
            if ("BRACKET".equals(tag)) {
                String newAction = event.isLeftClick() ? "[" : "]";
                if (actionIndex == -1) {
                    exec.getActions().add(newAction);
                } else if (actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                    plugin.getCommandManager().editAction(cmdName, actionIndex, newAction);
                }
                plugin.getCommandManager().markDirty(cmdName);
                scheduleTransition(player, () -> {
                    plugin.getGUIManager().openActionsMenu(player, cmdName);
                });
                return;
            }

            String newAction;
            int finalActionIndex;

            if (actionIndex == -1) {
                // Adding a new action
                newAction = "[" + tag + "] ";
                if (tag.startsWith("IF_") && event.isRightClick()) {
                    newAction = "!" + newAction;
                }
                exec.getActions().add(newAction.trim());
                finalActionIndex = exec.getActions().size() - 1;
                plugin.getCommandManager().markDirty(cmdName);
                // We don't have a specific language key for action added in this context, but dirty is marked
            } else if (actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                // Editing existing action
                String oldAction = exec.getActions().get(actionIndex);
                String params = "";
                if (oldAction.contains("]")) {
                    params = oldAction.substring(oldAction.indexOf("]") + 1).trim();
                } else {
                    if (!oldAction.startsWith("[") && !oldAction.startsWith("![")) {
                        params = oldAction;
                    }
                }

                if (tag.equalsIgnoreCase("IF_OP") || tag.equalsIgnoreCase("CLOSE") || tag.equalsIgnoreCase("CLOSE_INVENTORY")) {
                    params = "";
                }

                newAction = "[" + tag + "] " + params;
                
                // Negate condition if right-clicked
                if (tag.startsWith("IF_") && event.isRightClick()) {
                    newAction = "!" + newAction;
                }
                
                plugin.getCommandManager().editAction(cmdName, actionIndex, newAction.trim());
                plugin.getCommandManager().markDirty(cmdName);
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-type-changed", tag));
                finalActionIndex = actionIndex;
            } else {
                return;
            }

            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionEditMenu(player, cmdName, finalActionIndex);
            });
        }
    }

    private void processChatInput(Player player, ChatInputRequest request, String input) {
            switch (request.type) {
                case COMMAND_SEARCH:
                    plugin.getGUIManager().setSearchQuery(player.getUniqueId(), input.trim());
                    plugin.getGUIManager().openMainMenu(player, 0);
                    return;
                case COMMAND_NAME:
                    String trimmedName = input.trim();
                    if (!trimmedName.matches("[a-zA-Z0-9_]+")) {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-invalid-name"));
                        plugin.getGUIManager().openCommandEditMenu(player, request.commandName);
                        return;
                    }
                    if (!trimmedName.equalsIgnoreCase(request.commandName)
                            && plugin.getCommandManager().getCustomCommands().containsKey(trimmedName.toLowerCase())) {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-command-exists"));
                        plugin.getGUIManager().openCommandEditMenu(player, request.commandName);
                        return;
                    }
                    String newName = plugin.getCommandManager().updateConfigValue(request.commandName, "name", trimmedName);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-name-updated", trimmedName));
                    plugin.getGUIManager().openCommandEditMenu(player, newName);
                    return;

                case COMMAND_DESCRIPTION:
                    String descInput = isNoneInput(input) ? "" : input;
                    plugin.getCommandManager().updateConfigValue(request.commandName, "description", descInput);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-description-updated"));
                    break;

                case COMMAND_PERMISSION:
                    String permInput = isNoneInput(input) ? "" : input.trim();
                    plugin.getCommandManager().updateConfigValue(request.commandName, "permission", permInput);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-permission-updated",
                            permInput.isEmpty() ? plugin.getLanguageManager().getMessage("gui-none") : permInput));
                    break;

                case COMMAND_WORLD:
                    String worldInput = input.trim();
                    if (isNoneInput(worldInput)) {
                        worldInput = "";
                    } else if (Bukkit.getWorld(worldInput) == null) {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-invalid-world"));
                        break;
                    }
                    plugin.getCommandManager().updateConfigValue(request.commandName, "world", worldInput);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-world-updated",
                            worldInput.isEmpty() ? plugin.getLanguageManager().getMessage("gui-none") : worldInput));
                    break;

                case COMMAND_DISPLAYNAME:
                    String dnInput = isNoneInput(input) ? "" : input;
                    plugin.getCommandManager().updateConfigValue(request.commandName, "displayname", dnInput);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-displayname-updated",
                            dnInput.isEmpty() ? plugin.getLanguageManager().getMessage("gui-none") : dnInput));
                    break;

                case COMMAND_COOLDOWN:
                    plugin.getCommandManager().updateConfigValue(request.commandName, "cooldown", input);
                    plugin.getCommandManager().markDirty(request.commandName);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-cooldown-updated", input));
                    break;

                case COMMAND_INTERVAL:
                    plugin.getCommandManager().updateConfigValue(request.commandName, "interval", input);
                    plugin.getCommandManager().markDirty(request.commandName);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-interval-updated", input));
                    break;

                case COMMAND_ALIAS:
                    plugin.getCommandManager().updateConfigValue(request.commandName, "aliases", input);
                    plugin.getCommandManager().markDirty(request.commandName);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-alias-updated"));
                    break;

                case COMMAND_MATERIAL:
                    Material matchedCmdMat = InventoryUtil.matchMaterial(input);
                    if (matchedCmdMat == null) {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-invalid-material"));
                        break;
                    }
                    plugin.getCommandManager().updateConfigValue(request.commandName, "material", matchedCmdMat.name());
                    plugin.getCommandManager().markDirty(request.commandName);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-material-updated", matchedCmdMat.name()));
                    break;

                case ALIAS_NEW:
                    CustomCommandExecutor aliasExecNew = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (aliasExecNew != null) {
                        aliasExecNew.getAliases().add(input);
                        plugin.getCommandManager().markDirty(request.commandName);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("alias-added"));
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new AliasMenu(plugin).open(player, request.commandName);
                    }, 1L);
                    return;

                case ALIAS_EDIT:
                    CustomCommandExecutor aliasExecEdit = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (aliasExecEdit != null && request.actionIndex >= 0
                            && request.actionIndex < aliasExecEdit.getAliases().size()) {
                        aliasExecEdit.getAliases().set(request.actionIndex, input);
                        plugin.getCommandManager().markDirty(request.commandName);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("alias-updated"));
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new AliasMenu(plugin).open(player, request.commandName);
                    }, 1L);
                    return;

                case ACTION_CONTENT:
                    // Fix: Preserve Action Type
                    CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    String currentAction = "";
                    if (exec != null && request.actionIndex >= 0 && request.actionIndex < exec.getActions().size()) {
                        currentAction = exec.getActions().get(request.actionIndex);
                    }

                    String newContent = input;
                    // Scan for [TYPE]
                    if (currentAction.startsWith("[") || currentAction.startsWith("![")) {
                        int endIdx = currentAction.indexOf("]");
                        if (endIdx != -1) {
                            String type = currentAction.substring(0, endIdx + 1);
                            newContent = type + " " + input;
                        }
                    }

                    plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newContent);
                    plugin.getCommandManager().markDirty(request.commandName);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                    plugin.getGUIManager().openActionEditMenu(player, request.commandName, request.actionIndex);
                    return;

                case CREATE_COMMAND:
                    if (!input.matches("[a-zA-Z0-9_]+")) {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-invalid-name"));
                        plugin.getGUIManager().openMainMenu(player);
                        return;
                    }
                    if (plugin.getCommandManager().createCommand(input)) {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("create-success-msg"));
                        plugin.getGUIManager().openCommandEditMenu(player, input);
                        return;
                    } else {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-command-exists"));
                    }
                    plugin.getGUIManager().openMainMenu(player);
                    return;

                case TITLE_MAIN:
                case TITLE_SUB:
                case TITLE_FADEIN:
                case TITLE_STAY:
                case TITLE_FADEOUT:
                    // Update title action with new value
                    CustomCommandExecutor titleExecutor = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (titleExecutor != null && request.actionIndex >= 0
                            && request.actionIndex < titleExecutor.getActions().size()) {
                        String titleAction = titleExecutor.getActions().get(request.actionIndex);
                        String[] parts = TitleMenu.parseTitle(titleAction);

                        // Update the appropriate field
                        switch (request.type) {
                            case TITLE_MAIN:
                                parts[0] = isNoneInput(input) ? "" : input;
                                break;
                            case TITLE_SUB:
                                parts[1] = isNoneInput(input) ? "" : input;
                                break;
                            case TITLE_FADEIN:
                                parts[2] = input;
                                break;
                            case TITLE_STAY:
                                parts[3] = input;
                                break;
                            case TITLE_FADEOUT:
                                parts[4] = input;
                                break;
                            default:
                                break;
                        }

                        // Rebuild action string
                        String newAction = "[TITLE] " + parts[0] + ";" + parts[1] + ";" + parts[2] + ";" + parts[3]
                                + ";" + parts[4];
                        plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newAction);
                        plugin.getCommandManager().markDirty(request.commandName);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                    }

                    // Reopen title menu
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new TitleMenu(plugin).open(player, request.commandName, request.actionIndex);
                    }, 1L);
                    return;

                case TELEPORT_WORLD:
                case TELEPORT_COORDS:
                    CustomCommandExecutor tpExec = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (tpExec != null && request.actionIndex >= 0
                            && request.actionIndex < tpExec.getActions().size()) {
                        String action = tpExec.getActions().get(request.actionIndex);
                        String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                        String[] parts = content.split(";");
                        String world = parts.length > 0 && !parts[0].trim().isEmpty() ? parts[0].trim() : "world";
                        String x = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "0";
                        String y = parts.length > 2 && !parts[2].trim().isEmpty() ? parts[2].trim() : "64";
                        String z = parts.length > 3 && !parts[3].trim().isEmpty() ? parts[3].trim() : "0";
                        String yaw = parts.length > 4 && !parts[4].trim().isEmpty() ? parts[4].trim() : null;
                        String pitch = parts.length > 5 && !parts[5].trim().isEmpty() ? parts[5].trim() : null;

                        boolean validTp = true;
                        if (request.type == InputType.TELEPORT_WORLD) {
                            String trimmedWorld = input.trim();
                            if (Bukkit.getWorld(trimmedWorld) == null) {
                                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-invalid-world"));
                                validTp = false;
                            } else {
                                world = trimmedWorld;
                            }
                        } else if (request.type == InputType.TELEPORT_COORDS) {
                            String[] coords = input.trim().split("[;\\s]+");
                            if (coords.length < 3) {
                                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-invalid-number"));
                                validTp = false;
                            } else {
                                try {
                                    Double.parseDouble(coords[0]);
                                    Double.parseDouble(coords[1]);
                                    Double.parseDouble(coords[2]);
                                    x = coords[0];
                                    y = coords[1];
                                    z = coords[2];
                                    if (coords.length >= 4) {
                                        Double.parseDouble(coords[3]);
                                        yaw = coords[3];
                                    }
                                    if (coords.length >= 5) {
                                        Double.parseDouble(coords[4]);
                                        pitch = coords[4];
                                    }
                                } catch (NumberFormatException e) {
                                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-invalid-number"));
                                    validTp = false;
                                }
                            }
                        }

                        if (validTp) {
                            String newAction = "[TELEPORT] " + world + ";" + x + ";" + y + ";" + z
                                    + (yaw != null ? ";" + yaw + (pitch != null ? ";" + pitch : "") : "");
                            plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newAction);
                            plugin.getCommandManager().markDirty(request.commandName);
                            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                        }
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new TeleportMenu(plugin).open(player, request.commandName, request.actionIndex);
                    }, 1L);
                    return;

                case EFFECT_TYPE:
                case EFFECT_DURATION:
                case EFFECT_AMPLIFIER:
                    CustomCommandExecutor effExec = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (effExec != null && request.actionIndex >= 0
                            && request.actionIndex < effExec.getActions().size()) {
                        String action = effExec.getActions().get(request.actionIndex);
                        String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                        String[] parts = content.split(";");
                        String type = parts.length > 0 && !parts[0].trim().isEmpty() ? parts[0].trim() : "SPEED";
                        String duration = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "60";
                        String amplifier = parts.length > 2 && !parts[2].trim().isEmpty() ? parts[2].trim() : "1";

                        if (request.type == InputType.EFFECT_TYPE) {
                            type = input.trim().toUpperCase().replace(" ", "_");
                        } else if (request.type == InputType.EFFECT_DURATION) {
                            duration = input.trim();
                        } else if (request.type == InputType.EFFECT_AMPLIFIER) {
                            amplifier = input.trim();
                        }

                        String newAction = "[EFFECT] " + type + ";" + duration + ";" + amplifier;
                        plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newAction);
                        plugin.getCommandManager().markDirty(request.commandName);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new EffectMenu(plugin).open(player, request.commandName, request.actionIndex);
                    }, 1L);
                    return;

                case SOUND_TYPE:
                    CustomCommandExecutor sndExec = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (sndExec != null && request.actionIndex >= 0
                            && request.actionIndex < sndExec.getActions().size()) {
                        String action = sndExec.getActions().get(request.actionIndex);
                        String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                        String[] parts = content.split(";");
                        String sound = input.trim().toUpperCase().replace(" ", "_");
                        String volume = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "1.0";
                        String pitch = parts.length > 2 && !parts[2].trim().isEmpty() ? parts[2].trim() : "1.0";

                        String newAction = "[SOUND] " + sound + ";" + volume + ";" + pitch;
                        plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newAction);
                        plugin.getCommandManager().markDirty(request.commandName);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new SoundMenu(plugin).open(player, request.commandName, request.actionIndex);
                    }, 1L);
                    return;

                case GIVE_MATERIAL:
                    CustomCommandExecutor giveMatExec = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (giveMatExec != null && request.actionIndex >= 0
                            && request.actionIndex < giveMatExec.getActions().size()) {
                        Material matchedGiveMat = InventoryUtil.matchMaterial(input);
                        if (matchedGiveMat == null) {
                            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-invalid-material"));
                        } else {
                            String action = giveMatExec.getActions().get(request.actionIndex);
                            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                            String[] parts = content.split(";", 3);
                            String amount = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "1";
                            String customName = parts.length > 2 ? parts[2] : "";
                            String newAction = "[GIVE] " + matchedGiveMat.name() + ";" + amount + (customName.isEmpty() ? "" : ";" + customName);
                            plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newAction);
                            plugin.getCommandManager().markDirty(request.commandName);
                            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                        }
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new GiveMenu(plugin).open(player, request.commandName, request.actionIndex);
                    }, 1L);
                    return;

                case GIVE_DISPLAYNAME:
                    CustomCommandExecutor giveDnExec = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (giveDnExec != null && request.actionIndex >= 0
                            && request.actionIndex < giveDnExec.getActions().size()) {
                        String action = giveDnExec.getActions().get(request.actionIndex);
                        String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                        String[] parts = content.split(";", 3);
                        String material = parts.length > 0 && !parts[0].trim().isEmpty() ? parts[0].trim() : "DIAMOND";
                        String amount = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "1";
                        String customItemName = isNoneInput(input) ? "" : input;
                        String newAction = "[GIVE] " + material + ";" + amount + (customItemName.isEmpty() ? "" : ";" + customItemName);
                        plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newAction);
                        plugin.getCommandManager().markDirty(request.commandName);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new GiveMenu(plugin).open(player, request.commandName, request.actionIndex);
                    }, 1L);
                    return;

                case PARTICLE_TYPE:
                case PARTICLE_COUNT:
                    CustomCommandExecutor partExec = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (partExec != null && request.actionIndex >= 0
                            && request.actionIndex < partExec.getActions().size()) {
                        String action = partExec.getActions().get(request.actionIndex);
                        String[] parts = ParticleMenu.parseParticle(action);
                        String type = parts[0];
                        String amount = parts[1];
                        String ox = parts[2];
                        String oy = parts[3];
                        String oz = parts[4];

                        boolean validParticle = true;
                        if (request.type == InputType.PARTICLE_TYPE) {
                            org.bukkit.Particle resolved = ParticleAction.resolveParticle(input);
                            if (resolved == null) {
                                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-invalid-particle"));
                                validParticle = false;
                            } else {
                                Object resolvedObj = resolved;
                                if (resolvedObj instanceof Enum<?>) {
                                    type = ((Enum<?>) resolvedObj).name();
                                } else if (resolvedObj instanceof org.bukkit.Keyed) {
                                    type = ((org.bukkit.Keyed) resolvedObj).getKey().getKey().toUpperCase(java.util.Locale.ROOT);
                                }
                            }
                        } else if (request.type == InputType.PARTICLE_COUNT) {
                            try {
                                int parsedCount = Math.max(1, Integer.parseInt(input.trim()));
                                amount = String.valueOf(parsedCount);
                            } catch (NumberFormatException e) {
                                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-invalid-number"));
                                validParticle = false;
                            }
                        }

                        if (validParticle) {
                            String newAction = "[PARTICLE] " + type + ";" + amount + ";" + ox + ";" + oy + ";" + oz;
                            plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newAction);
                            plugin.getCommandManager().markDirty(request.commandName);
                            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                        }
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new ParticleMenu(plugin).open(player, request.commandName, request.actionIndex);
                    }, 1L);
                    return;

                case GAMEMODE_PLAYER:
                    CustomCommandExecutor gmExec = plugin.getCommandManager().getCustomCommands()
                            .get(request.commandName.toLowerCase());
                    if (gmExec != null && request.actionIndex >= 0
                            && request.actionIndex < gmExec.getActions().size()) {
                        String action = gmExec.getActions().get(request.actionIndex);
                        String[] parsedGm = GamemodeMenu.parseGamemode(action);
                        String mode = parsedGm[0];
                        String target = input.trim();
                        if (isNoneInput(target) || target.equalsIgnoreCase("self")) {
                            target = "";
                        }
                        String newAction = "[GAMEMODE] " + mode + (target.isEmpty() ? "" : " " + target);
                        plugin.getCommandManager().editAction(request.commandName, request.actionIndex, newAction);
                        plugin.getCommandManager().markDirty(request.commandName);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                    }
                    CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                        new GamemodeMenu(plugin).open(player, request.commandName, request.actionIndex);
                    }, 1L);
                    return;

                default:
                    break;
            }
            plugin.getGUIManager().openCommandEditMenu(player, request.commandName);
    }

    private void showActionsInChat(Player player, String commandName) {
        CustomCommandExecutor executor = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase());
        if (executor == null)
            return;

        player.sendMessage(plugin.getLanguageManager().getMessage("help-header")); // Reusing help header for
                                                                                   // consistency
        List<String> actions = executor.getActions();
        for (int i = 0; i < actions.size(); i++) {
            player.sendMessage(com.fabian.xcommands.utils.ColorUtils.translate("&e" + (i + 1) + ". &f" + actions.get(i)));
        }
        player.sendMessage(plugin.getLanguageManager().getMessage("help-footer"));
    }

    private boolean isNoneInput(String raw) {
        if (raw == null) return false;
        String trimmed = raw.trim();
        String langNone = com.fabian.xcommands.utils.ColorUtils.stripColor(
                plugin.getLanguageManager().getMessage("gui-none")).trim();
        return trimmed.equalsIgnoreCase("none")
                || (!langNone.isEmpty() && trimmed.equalsIgnoreCase(langNone));
    }

    private String getNoneOptionLabel() {
        String langNone = com.fabian.xcommands.utils.ColorUtils.stripColor(
                plugin.getLanguageManager().getMessage("gui-none")).trim();
        if (langNone.isEmpty() || langNone.equalsIgnoreCase("none")) {
            return "none";
        }
        return langNone + " / none";
    }

    public void requestManualInput(Player player, String commandName, InputType type, int actionIndex) {
        requestChatInput(player, commandName, type, actionIndex);
    }

    private void reopenCancelledParentMenu(Player player, ChatInputRequest request) {
        switch (request.type) {
            case COMMAND_SEARCH:
            case CREATE_COMMAND:
                plugin.getGUIManager().openMainMenu(player);
                break;
            case ALIAS_NEW:
            case ALIAS_EDIT:
                new AliasMenu(plugin).open(player, request.commandName);
                break;
            case ACTION_CONTENT:
                plugin.getGUIManager().openActionEditMenu(player, request.commandName, request.actionIndex);
                break;
            case TITLE_MAIN:
            case TITLE_SUB:
            case TITLE_FADEIN:
            case TITLE_STAY:
            case TITLE_FADEOUT:
                new TitleMenu(plugin).open(player, request.commandName, request.actionIndex);
                break;
            case TELEPORT_WORLD:
            case TELEPORT_COORDS:
                new TeleportMenu(plugin).open(player, request.commandName, request.actionIndex);
                break;
            case EFFECT_TYPE:
            case EFFECT_DURATION:
            case EFFECT_AMPLIFIER:
                new EffectMenu(plugin).open(player, request.commandName, request.actionIndex);
                break;
            case PARTICLE_TYPE:
            case PARTICLE_COORDS:
            case PARTICLE_COUNT:
                new ParticleMenu(plugin).open(player, request.commandName, request.actionIndex);
                break;
            case SOUND_TYPE:
                new SoundMenu(plugin).open(player, request.commandName, request.actionIndex);
                break;
            case GIVE_MATERIAL:
            case GIVE_DISPLAYNAME:
                new GiveMenu(plugin).open(player, request.commandName, request.actionIndex);
                break;
            case GAMEMODE_PLAYER:
                new GamemodeMenu(plugin).open(player, request.commandName, request.actionIndex);
                break;
            default:
                plugin.getGUIManager().openCommandEditMenu(player, request.commandName);
                break;
        }
    }

    private void requestChatInput(Player player, String commandName, InputType type, int actionIndex) {
        ChatInputManager chatManager = plugin.getChatInputManager();
        if (chatManager == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        scheduledTransitions.put(uuid, System.currentTimeMillis());
        ChatInputRequest request = new ChatInputRequest(commandName, type, actionIndex);
        player.closeInventory();
        player.sendMessage("");

        String noneOpt = getNoneOptionLabel();
        String rawCancel = com.fabian.xcommands.utils.ColorUtils.stripColor(
                plugin.getLanguageManager().getMessage("chat-input-cancel")).trim();
        final String cancelWord = rawCancel.isEmpty() ? "cancel" : rawCancel;

        // Type-specific prompt
        switch (type) {
            case COMMAND_SEARCH:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("gui-picker-search-prompt", cancelWord));
                break;
            case COMMAND_NAME:
            case CREATE_COMMAND:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-name", cancelWord));
                break;
            case COMMAND_DESCRIPTION:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-desc", noneOpt, cancelWord));
                break;
            case COMMAND_PERMISSION:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-perm", noneOpt, cancelWord));
                break;
            case COMMAND_WORLD:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-world-optional", noneOpt, cancelWord));
                break;
            case TELEPORT_WORLD:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-world", cancelWord));
                break;
            case TELEPORT_COORDS:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-teleport-coords", cancelWord));
                break;
            case COMMAND_DISPLAYNAME:
            case GIVE_DISPLAYNAME:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-displayname", noneOpt, cancelWord));
                break;
            case TITLE_MAIN:
            case TITLE_SUB:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-title-text", noneOpt, cancelWord));
                break;
            case COMMAND_MATERIAL:
            case GIVE_MATERIAL:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-material", cancelWord));
                break;
            case ALIAS_NEW:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-alias-new", cancelWord));
                break;
            case ALIAS_EDIT:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-alias-edit", cancelWord));
                break;
            case COMMAND_ALIAS:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-alias", cancelWord));
                break;
            case GAMEMODE_PLAYER:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-gamemode-player", noneOpt, cancelWord));
                break;
            case ACTION_CONTENT:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-action-content", cancelWord));
                break;
            default:
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-wait"));
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-instructions", cancelWord));
                break;
        }

        player.sendMessage("");

        chatManager.prompt(
                player,
                null,
                cancelWord,
                INPUT_TIMEOUT_TICKS,
                input -> {
                    String trimmed = input != null ? input.trim() : "";
                    if (trimmed.equalsIgnoreCase(cancelWord) || trimmed.equalsIgnoreCase("cancel")) {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-cancelled"));
                        reopenCancelledParentMenu(player, request);
                        return;
                    }
                    processChatInput(player, request, input);
                },
                () -> {
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-cancelled"));
                    reopenCancelledParentMenu(player, request);
                },
                () -> player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("chat-input-timeout"))
        );
    }

    private void scheduleTransition(Player player, Runnable action) {
        scheduledTransitions.put(player.getUniqueId(), System.currentTimeMillis());
        CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
            try {
                action.run();
            } finally {
                scheduledTransitions.remove(player.getUniqueId());
            }
        }, 1L);
    }

    @SuppressWarnings("deprecation")
    private void handleActionReorderMenu(InventoryClickEvent event, Player player, ItemStack clicked, MenuHolder holder) {
        // Block interaction with anything other than the top inventory
        if (event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) {
            event.setCancelled(true);
            return;
        }

        String cmdName = holder.getCommandName();
        int page = holder.getPage();
        int slot = event.getSlot();

        // Auto-shift items to the right on Shift+Right-Click
        if (event.getClick() == org.bukkit.event.inventory.ClickType.SHIFT_RIGHT && slot >= 0 && slot < 36) {
            event.setCancelled(true);
            org.bukkit.inventory.Inventory topInv = CompatibilityUtils.getTopInventory(event);
            
            // Check if last slot is empty
            ItemStack lastItem = topInv.getItem(35);
            if (lastItem != null && lastItem.getType() != Material.AIR) {
                // Cannot shift, it would delete the last item
                SoundUtils.playSound(player, "ENTITY_VILLAGER_NO", 1.0f, 1.0f);
                return;
            }

            for (int i = 34; i >= slot; i--) {
                topInv.setItem(i + 1, topInv.getItem(i));
            }
            topInv.setItem(slot, null);
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            return;
        }

        // Prevent taking/stacking/merging items out using Hotbar keys, Drop, Shift-Click, Double-Click Collect, etc.
        org.bukkit.event.inventory.InventoryAction action = event.getAction();
        if (action == org.bukkit.event.inventory.InventoryAction.MOVE_TO_OTHER_INVENTORY || 
            action == org.bukkit.event.inventory.InventoryAction.HOTBAR_SWAP || 
            action == org.bukkit.event.inventory.InventoryAction.HOTBAR_MOVE_AND_READD ||
            action == org.bukkit.event.inventory.InventoryAction.COLLECT_TO_CURSOR ||
            action == org.bukkit.event.inventory.InventoryAction.DROP_ALL_SLOT ||
            action == org.bukkit.event.inventory.InventoryAction.DROP_ONE_SLOT ||
            action == org.bukkit.event.inventory.InventoryAction.DROP_ALL_CURSOR ||
            action == org.bukkit.event.inventory.InventoryAction.DROP_ONE_CURSOR ||
            action == org.bukkit.event.inventory.InventoryAction.CLONE_STACK) {
            event.setCancelled(true);
            return;
        }

        // 1. Handle Trash Can (Slot 49)
        if (slot == 49) {
            event.setCancelled(true);
            // If cursor has an item, delete it
            ItemStack cursor = event.getCursor();
            if (cursor != null && cursor.getType() != Material.AIR) {
                CompatibilityUtils.setViewCursor(event, null); // Delete item across 1.16.5-26.3
                SoundUtils.playSound(player, "BLOCK_LAVA_EXTINGUISH", 1.0f, 1.0f);
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-deleted"));
            }
            return;
        }

        // Handle Previous Page (Slot 47) & Next Page (Slot 51)
        if ((slot == 47 || slot == 51) && clicked != null && clicked.getType() == Material.ARROW) {
            event.setCancelled(true);
            returnCursorToEmptySlot(event);
            saveReorderedActions(player, InventoryUtil.getTopInventory(event), cmdName, page);
            int targetPage = slot == 47 ? Math.max(0, page - 1) : page + 1;
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                new ActionReorderMenu(plugin).open(player, cmdName, targetPage);
            });
            return;
        }

        // 2. Handle Back Button (Slot 45) -> CommandEditMenu
        if (slot == 45) {
            event.setCancelled(true);
            returnCursorToEmptySlot(event);
            saveReorderedActions(player, InventoryUtil.getTopInventory(event), cmdName, page);
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openCommandEditMenu(player, cmdName);
            });
            return;
        }

        // Handle Hopper (Slot 53) -> ActionsMenu
        if (slot == 53) {
            event.setCancelled(true);
            returnCursorToEmptySlot(event);
            saveReorderedActions(player, InventoryUtil.getTopInventory(event), cmdName, page);
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionsMenu(player, cmdName);
            });
            return;
        }

        // 3. Block other functional slots
        if (slot >= 36) {
            event.setCancelled(true);
            return;
        }

        // 4. On action slots (0-35), only allow clean single-item pickup/place/swap
        if (action != org.bukkit.event.inventory.InventoryAction.PICKUP_ALL &&
            action != org.bukkit.event.inventory.InventoryAction.PLACE_ALL &&
            action != org.bukkit.event.inventory.InventoryAction.SWAP_WITH_CURSOR) {
            event.setCancelled(true);
            return;
        }

        event.setCancelled(false);
    }

    private void returnCursorToEmptySlot(InventoryClickEvent event) {
        ItemStack cursor = InventoryUtil.getViewCursor(event);
        if (!InventoryUtil.isAir(cursor)) {
            org.bukkit.inventory.Inventory topInv = InventoryUtil.getTopInventory(event);
            if (topInv != null) {
                for (int i = 0; i < 36; i++) {
                    if (InventoryUtil.isAir(topInv.getItem(i))) {
                        topInv.setItem(i, cursor);
                        break;
                    }
                }
            }
            InventoryUtil.setViewCursor(event, null);
        }
    }

    private void handleNumericActionMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName,
            int actionIndex) {
        if (event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) {
            return;
        }

        // Back button
        if (clicked.getType() == Material.ARROW) {
            ItemStack centerItem = CompatibilityUtils.getTopInventory(event).getItem(13);
            String actionType = "";
            if (centerItem != null && centerItem.getItemMeta() != null) {
                String tag = centerItem.getItemMeta().getPersistentDataContainer()
                        .get(new NamespacedKey(plugin, "action_type_tag"), PersistentDataType.STRING);
                if (tag != null) actionType = tag;
            }
            final String backTarget = actionType;
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                if ("COMMAND_COOLDOWN".equals(backTarget) || "COMMAND_INTERVAL".equals(backTarget)) {
                    plugin.getGUIManager().openCommandEditMenu(player, cmdName);
                } else if ("GIVE_AMOUNT".equals(backTarget)) {
                    new GiveMenu(plugin).open(player, cmdName, actionIndex);
                } else if ("EFFECT_DURATION".equals(backTarget) || "EFFECT_AMPLIFIER".equals(backTarget)) {
                    new EffectMenu(plugin).open(player, cmdName, actionIndex);
                } else if ("PARTICLE_COUNT".equals(backTarget) || backTarget.startsWith("PARTICLE_OFFSET_")) {
                    new ParticleMenu(plugin).open(player, cmdName, actionIndex);
                } else if (backTarget.startsWith("SOUND_")) {
                    new SoundMenu(plugin).open(player, cmdName, actionIndex);
                } else {
                    plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex);
                }
            });
            return;
        }

        // Confirm button
        if (clicked.getType() == Material.LIME_DYE) {
            // Get current value from center item
            ItemStack centerItem = CompatibilityUtils.getTopInventory(event).getItem(13);
            if (centerItem != null && centerItem.getItemMeta() != null) {
                ItemMeta meta = centerItem.getItemMeta();
                if (meta.getPersistentDataContainer().has(new NamespacedKey(plugin, "numeric_value"),
                        PersistentDataType.DOUBLE)) {
                    double value = meta.getPersistentDataContainer().get(new NamespacedKey(plugin, "numeric_value"),
                            PersistentDataType.DOUBLE);
                    String actionType = meta.getPersistentDataContainer()
                            .get(new NamespacedKey(plugin, "action_type_tag"), PersistentDataType.STRING);
                    String formattedVal = NumericActionMenu.formatNumericValue(actionType, value);

                    // Command-level numeric settings (actionIndex == -1)
                    if ("COMMAND_COOLDOWN".equals(actionType)) {
                        int cd = Math.max(0, (int) Math.round(value));
                        plugin.getCommandManager().updateConfigValue(cmdName, "cooldown", cd);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-cooldown-updated", String.valueOf(cd)));
                        scheduleTransition(player, () -> plugin.getGUIManager().openCommandEditMenu(player, cmdName));
                        return;
                    }
                    if ("COMMAND_INTERVAL".equals(actionType)) {
                        int iv = Math.max(0, (int) Math.round(value));
                        plugin.getCommandManager().updateConfigValue(cmdName, "interval", iv);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("command-interval-updated", String.valueOf(iv)));
                        scheduleTransition(player, () -> plugin.getGUIManager().openCommandEditMenu(player, cmdName));
                        return;
                    }

                    // Update action
                    CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
                    if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                        String action = exec.getActions().get(actionIndex);
                        String newAction;

                        if (actionType.equals("GIVE_AMOUNT")) {
                            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                            String[] parts = content.split(";");
                            String material = parts.length > 0 && !parts[0].trim().isEmpty() ? parts[0].trim() : "DIAMOND";
                            String customName = parts.length > 2 ? parts[2] : "";
                            newAction = "[GIVE] " + material + ";" + (int) Math.round(value) + (customName.isEmpty() ? "" : ";" + customName);
                        } else if (actionType.equals("SOUND_VOLUME")) {
                            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                            String[] parts = content.split(";");
                            String sound = parts.length > 0 && !parts[0].trim().isEmpty() ? parts[0].trim() : "BLOCK_NOTE_BLOCK_PLING";
                            String pitch = parts.length > 2 && !parts[2].trim().isEmpty() ? parts[2].trim() : "1.0";
                            newAction = "[SOUND] " + sound + ";" + formattedVal + ";" + pitch;
                        } else if (actionType.equals("SOUND_PITCH")) {
                            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                            String[] parts = content.split(";");
                            String sound = parts.length > 0 && !parts[0].trim().isEmpty() ? parts[0].trim() : "BLOCK_NOTE_BLOCK_PLING";
                            String volume = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "1.0";
                            newAction = "[SOUND] " + sound + ";" + volume + ";" + formattedVal;
                        } else if (actionType.equals("EFFECT_DURATION") || actionType.equals("EFFECT_AMPLIFIER")) {
                            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                            String[] parts = content.split(";");
                            String effType = parts.length > 0 && !parts[0].trim().isEmpty() ? parts[0].trim() : "SPEED";
                            String dur = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "60";
                            String amp = parts.length > 2 && !parts[2].trim().isEmpty() ? parts[2].trim() : "1";
                            if (actionType.equals("EFFECT_DURATION")) dur = formattedVal;
                            else amp = formattedVal;
                            newAction = "[EFFECT] " + effType + ";" + dur + ";" + amp;
                        } else if (actionType.equals("PARTICLE_COUNT") || actionType.startsWith("PARTICLE_OFFSET_")) {
                            String[] parts = ParticleMenu.parseParticle(action);
                            String pType = parts[0];
                            String pCount = parts[1];
                            String ox = parts[2];
                            String oy = parts[3];
                            String oz = parts[4];
                            if (actionType.equals("PARTICLE_COUNT")) pCount = formattedVal;
                            else if (actionType.equals("PARTICLE_OFFSET_X")) ox = formattedVal;
                            else if (actionType.equals("PARTICLE_OFFSET_Y")) oy = formattedVal;
                            else if (actionType.equals("PARTICLE_OFFSET_Z")) oz = formattedVal;
                            newAction = "[PARTICLE] " + pType + ";" + pCount + ";" + ox + ";" + oy + ";" + oz;
                        } else {
                            String negPrefix = action.trim().startsWith("!") ? "!" : "";
                            newAction = negPrefix + "[" + actionType + "] " + formattedVal;
                        }

                        plugin.getCommandManager().editAction(cmdName, actionIndex, newAction);
                        plugin.getCommandManager().markDirty(cmdName);
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                    }

                    scheduleTransition(player, () -> {
                        if (actionType.equals("GIVE_AMOUNT")) {
                            new GiveMenu(plugin).open(player, cmdName, actionIndex);
                        } else if (actionType.equals("EFFECT_DURATION") || actionType.equals("EFFECT_AMPLIFIER")) {
                            new EffectMenu(plugin).open(player, cmdName, actionIndex);
                        } else if (actionType.equals("PARTICLE_COUNT") || actionType.startsWith("PARTICLE_OFFSET_")) {
                            new ParticleMenu(plugin).open(player, cmdName, actionIndex);
                        } else if (actionType.startsWith("SOUND_")) {
                            new SoundMenu(plugin).open(player, cmdName, actionIndex);
                        } else {
                            plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex);
                        }
                    });
                }
            }
            return;
        }

        // Reset button
        if (clicked.getType() == Material.BARRIER) {
            ItemStack centerItem = CompatibilityUtils.getTopInventory(event).getItem(13);
            if (centerItem != null && centerItem.getItemMeta() != null) {
                ItemMeta meta = centerItem.getItemMeta();
                String actionType = meta.getPersistentDataContainer().get(new NamespacedKey(plugin, "action_type_tag"),
                        PersistentDataType.STRING);
                double resetVal;
                if ("SOUND_PITCH".equals(actionType)
                        || "EFFECT_AMPLIFIER".equals(actionType)
                        || "GIVE_AMOUNT".equals(actionType)
                        || "PARTICLE_COUNT".equals(actionType)) {
                    resetVal = 1.0;
                } else if ("EFFECT_DURATION".equals(actionType)) {
                    resetVal = 60.0;
                } else {
                    resetVal = 0.0;
                }
                meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "numeric_value"),
                        PersistentDataType.DOUBLE, resetVal);
                com.fabian.xcommands.utils.CompatibilityUtils.setDisplayName(meta,
                        "&e" + actionType + ": &f" + NumericActionMenu.formatNumericValue(actionType, resetVal));
                centerItem.setItemMeta(meta);
                CompatibilityUtils.getTopInventory(event).setItem(13, centerItem);
                playNumericFeedback(player, cmdName, actionIndex, actionType, resetVal, 1.0f);
            }
            return;
        }

        // Add buttons (LIME_WOOL) & Subtract buttons (RED_WOOL)
        if (clicked.getType() == Material.LIME_WOOL || clicked.getType() == Material.RED_WOOL) {
            boolean isAdd = clicked.getType() == Material.LIME_WOOL;
            String displayName = com.fabian.xcommands.utils.ColorUtils.stripColor(
                    com.fabian.xcommands.utils.CompatibilityUtils.getDisplayName(clicked.getItemMeta()));
            if ((isAdd && displayName.startsWith("+")) || (!isAdd && displayName.startsWith("-"))) {
                try {
                    double delta = Double.parseDouble(displayName.substring(1));
                    ItemStack centerItem = CompatibilityUtils.getTopInventory(event).getItem(13);
                    if (centerItem != null && centerItem.getItemMeta() != null) {
                        ItemMeta meta = centerItem.getItemMeta();
                        double currentValue = meta.getPersistentDataContainer()
                                .get(new NamespacedKey(plugin, "numeric_value"), PersistentDataType.DOUBLE);
                        String actionType = meta.getPersistentDataContainer()
                                .get(new NamespacedKey(plugin, "action_type_tag"), PersistentDataType.STRING);
                        double newValue = isAdd ? (currentValue + delta) : (currentValue - delta);
                        newValue = Math.round(newValue * 100.0) / 100.0;

                        if ("GIVE_AMOUNT".equals(actionType)) {
                            newValue = Math.max(1, Math.min(2304, newValue));
                        } else if ("IF_CHANCE".equals(actionType)) {
                            newValue = Math.max(0.0, Math.min(100.0, newValue));
                        } else if ("DELAY".equals(actionType)
                                || "HEAL".equals(actionType)
                                || "FEED".equals(actionType)
                                || "DAMAGE".equals(actionType)
                                || "COMMAND_COOLDOWN".equals(actionType)
                                || "COMMAND_INTERVAL".equals(actionType)) {
                            newValue = Math.max(0, newValue);
                        } else if ("EFFECT_DURATION".equals(actionType)) {
                            newValue = Math.max(1, newValue);
                        } else if ("EFFECT_AMPLIFIER".equals(actionType)) {
                            newValue = Math.max(1, Math.min(256, newValue));
                        } else if ("PARTICLE_COUNT".equals(actionType)) {
                            newValue = Math.max(1, Math.min(1000, newValue));
                        } else if (actionType.startsWith("PARTICLE_OFFSET_")) {
                            newValue = Math.max(0.0, Math.min(50.0, newValue));
                        } else if ("SOUND_VOLUME".equals(actionType)) {
                            newValue = Math.max(0.0, Math.min(10.0, newValue));
                        } else if ("SOUND_PITCH".equals(actionType)) {
                            newValue = Math.max(0.1, Math.min(2.0, newValue));
                        }

                        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "numeric_value"),
                                PersistentDataType.DOUBLE, newValue);
                        String displayValue = NumericActionMenu.formatNumericValue(actionType, newValue);
                        com.fabian.xcommands.utils.CompatibilityUtils.setDisplayName(meta, "&e" + actionType + ": &f" + displayValue);
                        centerItem.setItemMeta(meta);
                        CompatibilityUtils.getTopInventory(event).setItem(13, centerItem);
                        playNumericFeedback(player, cmdName, actionIndex, actionType, newValue, isAdd ? 1.0f : 0.8f);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            return;
        }
    }

    private void playNumericFeedback(Player player, String cmdName, int actionIndex, String actionType,
            double newValue, float defaultPitch) {
        if ("SOUND_VOLUME".equals(actionType) || "SOUND_PITCH".equals(actionType)) {
            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
            String sound = "BLOCK_NOTE_BLOCK_PLING";
            float vol = 1.0f;
            float pitch = 1.0f;
            if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                String act = exec.getActions().get(actionIndex);
                String content = act.contains("]") ? act.substring(act.indexOf("]") + 1).trim() : "";
                String[] parts = content.split(";");
                if (parts.length > 0 && !parts[0].trim().isEmpty()) sound = parts[0].trim();
                try { if (parts.length > 1) vol = Float.parseFloat(parts[1].trim()); } catch (NumberFormatException ignored) {}
                try { if (parts.length > 2) pitch = Float.parseFloat(parts[2].trim()); } catch (NumberFormatException ignored) {}
            }
            if ("SOUND_VOLUME".equals(actionType)) vol = (float) newValue;
            if ("SOUND_PITCH".equals(actionType)) pitch = (float) newValue;
            SoundUtils.playSound(player, sound, Math.max(0f, Math.min(10f, vol)), Math.max(0.1f, Math.min(2f, pitch)));
        } else {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, defaultPitch);
        }
    }

    private void handleAliasMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName) {
        event.setCancelled(true);
        if (clicked == null || clicked.getType() == Material.AIR)
            return;

        int slot = event.getRawSlot();
        CustomCommandExecutor executor = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
        if (executor == null)
            return;

        // Back button
        if (slot == 27) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openCommandEditMenu(player, cmdName);
            });
            return;
        }

        // Add alias button
        if (slot == 31) {
            if (!hasPermission(player, "xcommands.admin.edit"))
                return;
            requestChatInput(player, cmdName, InputType.ALIAS_NEW, -1);
            return;
        }

        // Alias item interaction
        for (int i = 0; i < AliasMenu.ALIAS_SLOTS.length; i++) {
            if (slot == AliasMenu.ALIAS_SLOTS[i] && i < executor.getAliases().size()) {
                if (!hasPermission(player, "xcommands.admin.edit"))
                    return;
                if (event.isLeftClick() && event.isShiftClick()) {
                    // Delete with transition to avoid close warning
                    executor.getAliases().remove(i);
                    plugin.getCommandManager().markDirty(cmdName);
                    player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("alias-deleted"));
                    scheduleTransition(player, () -> new AliasMenu(plugin).open(player, cmdName));
                } else if (event.isRightClick()) {
                    // Edit
                    requestChatInput(player, cmdName, InputType.ALIAS_EDIT, i);
                }
                return;
            }
        }
    }

    private void handleTitleMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName,
            int actionIndex) {
        if (event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) {
            return;
        }

        event.setCancelled(true);

        if (clicked == null || !clicked.hasItemMeta())
            return;

        int slot = event.getSlot();

        // Slot 10: Main Title
        if (slot == 10) {
            requestChatInput(player, cmdName, InputType.TITLE_MAIN, actionIndex);
            return;
        }

        // Slot 11: Subtitle
        if (slot == 11) {
            requestChatInput(player, cmdName, InputType.TITLE_SUB, actionIndex);
            return;
        }

        // Slot 13: Fade In
        if (slot == 13) {
            requestChatInput(player, cmdName, InputType.TITLE_FADEIN, actionIndex);
            return;
        }

        // Slot 14: Stay
        if (slot == 14) {
            requestChatInput(player, cmdName, InputType.TITLE_STAY, actionIndex);
            return;
        }

        // Slot 15: Fade Out
        if (slot == 15) {
            requestChatInput(player, cmdName, InputType.TITLE_FADEOUT, actionIndex);
            return;
        }

        // Slot 22: Live Preview Title (closes menu, shows title+subtitle, allows chat cancel, reopens on finish/cancel)
        if (slot == 22) {
            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
            if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                String[] parts = TitleMenu.parseTitle(exec.getActions().get(actionIndex));
                int fadeIn = parseFlexibleIntOrDefault(parts[2], 10);
                int stay = parseFlexibleIntOrDefault(parts[3], 70);
                int fadeOut = parseFlexibleIntOrDefault(parts[4], 20);
                long totalTicks = Math.max(5L, (long) fadeIn + (long) stay + (long) fadeOut);

                String rawCancel = com.fabian.xcommands.utils.ColorUtils.stripColor(
                        plugin.getLanguageManager().getMessage("chat-input-cancel")).trim();
                String cancelWord = rawCancel.isEmpty() ? "cancel" : rawCancel;

                scheduledTransitions.put(player.getUniqueId(), System.currentTimeMillis());
                player.closeInventory();
                PlayerUtil.sendTitle(player, parts[0], parts[1], fadeIn, stay, fadeOut);
                SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.2f);
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("gui-title-preview-sent", cancelWord));

                long endTimeMs = System.currentTimeMillis() + (totalTicks * 50L);
                startTitlePreviewWait(player, cmdName, actionIndex, cancelWord, endTimeMs);
            }
            return;
        }

        // Slot 26: Confirm
        if (slot == 26) {
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionsMenu(player, cmdName);
            });
            return;
        }

        // Slot 18: Back
        if (slot == 18) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex);
            });
        }
    }

    private void startTitlePreviewWait(Player player, String cmdName, int actionIndex, String cancelWord, long endTimeMs) {
        ChatInputManager chatManager = plugin.getChatInputManager();
        long remainingTicks = Math.max(1L, (endTimeMs - System.currentTimeMillis() + 49L) / 50L);
        if (chatManager == null) {
            CompatibilityUtils.runPlayerTaskLater(plugin, player, () -> {
                if (player.isOnline()) {
                    new TitleMenu(plugin).open(player, cmdName, actionIndex);
                }
            }, remainingTicks);
            return;
        }
        chatManager.prompt(
                player,
                null,
                cancelWord,
                remainingTicks,
                input -> {
                    String trimmed = input != null ? input.trim() : "";
                    if (trimmed.equalsIgnoreCase(cancelWord) || trimmed.equalsIgnoreCase("cancel")) {
                        cancelTitlePreview(player, cmdName, actionIndex);
                    } else {
                        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("gui-title-preview-cancel-hint", cancelWord));
                        startTitlePreviewWait(player, cmdName, actionIndex, cancelWord, endTimeMs);
                    }
                },
                () -> cancelTitlePreview(player, cmdName, actionIndex),
                () -> {
                    if (player.isOnline()) {
                        new TitleMenu(plugin).open(player, cmdName, actionIndex);
                    }
                }
        );
    }

    private void cancelTitlePreview(Player player, String cmdName, int actionIndex) {
        if (!player.isOnline()) {
            return;
        }
        try {
            player.resetTitle();
        } catch (Throwable ignored) {
            PlayerUtil.sendTitle(player, "", "", 0, 1, 0);
        }
        player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("input-cancelled"));
        new TitleMenu(plugin).open(player, cmdName, actionIndex);
    }

    private int parseFlexibleIntOrDefault(String raw, int fallback) {
        try {
            return Math.max(0, (int) Math.round(Double.parseDouble(raw.trim())));
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private double parseFlexibleDoubleOrDefault(String raw, double fallback) {
        try {
            return Double.parseDouble(raw.trim().replace(",", "."));
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private void saveReorderedActions(Player player, org.bukkit.inventory.Inventory inv, String cmdName, int page) {
        CustomCommandExecutor executor = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
        if (executor == null)
            return;

        List<String> oldActions = executor.getActions();
        List<String> pageActions = new java.util.ArrayList<>();
        for (int i = 0; i < 36; i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.getType() != Material.AIR) {
                if (item.getItemMeta() != null && item.getItemMeta().getPersistentDataContainer().has(
                        new NamespacedKey(plugin, "action_content"), PersistentDataType.STRING)) {
                    String action = item.getItemMeta().getPersistentDataContainer().get(
                            new NamespacedKey(plugin, "action_content"), PersistentDataType.STRING);
                    pageActions.add(action);
                } else {
                    String strippedName = com.fabian.xcommands.utils.ColorUtils.stripColor(com.fabian.xcommands.utils.CompatibilityUtils.getDisplayName(item.getItemMeta()));
                    pageActions.add(strippedName);
                }
            }
        }

        // Only replace the active 36-action window so actions on other pages remain intact
        int start = Math.max(0, page) * 36;
        int end = Math.min(start + 36, oldActions.size());
        List<String> newActions = new java.util.ArrayList<>();
        if (start > 0) {
            newActions.addAll(oldActions.subList(0, Math.min(start, oldActions.size())));
        }
        newActions.addAll(pageActions);
        if (end < oldActions.size()) {
            newActions.addAll(oldActions.subList(end, oldActions.size()));
        }

        // Only mark dirty if something actually changed
        if (!newActions.equals(oldActions)) {
            plugin.getCommandManager().saveActions(cmdName, newActions);
            plugin.getCommandManager().markDirty(cmdName);
            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("actions-reordered"));
        }
    }

    private boolean hasPermission(Player player, String permission) {
        if (!player.isOp() && !player.hasPermission(permission)) {
            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("no-permission"));
            return false;
        }
        return true;
    }

    public enum InputType {
        COMMAND_NAME, COMMAND_DESCRIPTION, COMMAND_PERMISSION, COMMAND_WORLD, COMMAND_DISPLAYNAME,
        COMMAND_COOLDOWN, COMMAND_INTERVAL, COMMAND_ALIAS, COMMAND_MATERIAL, COMMAND_SEARCH,
        ALIAS_NEW, ALIAS_EDIT,
        ACTION_CONTENT, CREATE_COMMAND,
        TITLE_MAIN, TITLE_SUB, TITLE_FADEIN, TITLE_STAY, TITLE_FADEOUT,
        TELEPORT_WORLD, TELEPORT_COORDS,
        EFFECT_TYPE, EFFECT_DURATION, EFFECT_AMPLIFIER,
        PARTICLE_TYPE, PARTICLE_COORDS, PARTICLE_COUNT,
        SOUND_TYPE, GIVE_MATERIAL, GIVE_DISPLAYNAME,
        GAMEMODE_PLAYER
    }

    private void handleTeleportMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName, int actionIndex) {
        if (event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) return;
        event.setCancelled(true);
        if (clicked == null || !clicked.hasItemMeta()) return;
        int slot = event.getSlot();

        if (slot == 11) {
            // Current location (including yaw and pitch)
            org.bukkit.Location loc = player.getLocation();
            String world = loc.getWorld().getName();
            int x = loc.getBlockX();
            int y = loc.getBlockY();
            int z = loc.getBlockZ();
            int yaw = Math.round(loc.getYaw());
            int pitch = Math.round(loc.getPitch());
            String newAction = "[TELEPORT] " + world + ";" + x + ";" + y + ";" + z + ";" + yaw + ";" + pitch;
            plugin.getCommandManager().editAction(cmdName, actionIndex, newAction);
            plugin.getCommandManager().markDirty(cmdName);
            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
            scheduleTransition(player, () -> new TeleportMenu(plugin).open(player, cmdName, actionIndex));
        } else if (slot == 13) {
            requestChatInput(player, cmdName, InputType.TELEPORT_COORDS, actionIndex);
        } else if (slot == 15) {
            scheduleTransition(player, () -> WorldPickerMenu.forTeleportWorld(plugin, player, cmdName, actionIndex).open(player));
        } else if (slot == 26) {
            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
            if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                String action = exec.getActions().get(actionIndex);
                String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                if (content.isEmpty()) {
                    plugin.getCommandManager().editAction(cmdName, actionIndex, "[TELEPORT] world;0;64;0;0;0");
                    plugin.getCommandManager().markDirty(cmdName);
                }
            }
            scheduleTransition(player, () -> plugin.getGUIManager().openActionsMenu(player, cmdName));
        } else if (slot == 18) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex));
        }
    }

    private void handleEffectMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName, int actionIndex) {
        if (event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) return;
        event.setCancelled(true);
        if (clicked == null || !clicked.hasItemMeta()) return;
        int slot = event.getSlot();

        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
        if (exec == null || actionIndex < 0 || actionIndex >= exec.getActions().size()) return;

        String action = exec.getActions().get(actionIndex);
        String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
        String[] parts = content.isEmpty() ? new String[0] : content.split(";");
        double currentDuration = parts.length > 1 ? parseFlexibleDoubleOrDefault(parts[1], 60) : 60;
        double currentAmplifier = parts.length > 2 ? parseFlexibleDoubleOrDefault(parts[2], 1) : 1;

        if (slot == 11) {
            scheduleTransition(player, () -> new EffectPickerMenu(plugin, player, cmdName, actionIndex).open(player));
        } else if (slot == 13) {
            scheduleTransition(player, () -> new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "EFFECT_DURATION", currentDuration));
        } else if (slot == 15) {
            scheduleTransition(player, () -> new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "EFFECT_AMPLIFIER", currentAmplifier));
        } else if (slot == 26) {
            scheduleTransition(player, () -> plugin.getGUIManager().openActionsMenu(player, cmdName));
        } else if (slot == 18) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex));
        }
    }

    private void handleParticleMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName, int actionIndex) {
        if (event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) return;
        event.setCancelled(true);
        if (clicked == null || !clicked.hasItemMeta()) return;
        int slot = event.getSlot();

        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
        if (exec == null || actionIndex < 0 || actionIndex >= exec.getActions().size()) return;

        String action = exec.getActions().get(actionIndex);
        String[] parsed = ParticleMenu.parseParticle(action);
        String type = parsed[0];
        double count = Math.max(1, parseFlexibleIntOrDefault(parsed[1], 10));
        double ox = parseFlexibleDoubleOrDefault(parsed[2], 0.0);
        double oy = parseFlexibleDoubleOrDefault(parsed[3], 0.0);
        double oz = parseFlexibleDoubleOrDefault(parsed[4], 0.0);

        if (slot == 10) {
            scheduleTransition(player, () -> new ParticlePickerMenu(plugin, player, cmdName, actionIndex).open(player));
        } else if (slot == 11) {
            scheduleTransition(player, () -> new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "PARTICLE_COUNT", count));
        } else if (slot == 13) {
            scheduleTransition(player, () -> new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "PARTICLE_OFFSET_X", ox));
        } else if (slot == 14) {
            scheduleTransition(player, () -> new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "PARTICLE_OFFSET_Y", oy));
        } else if (slot == 15) {
            scheduleTransition(player, () -> new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "PARTICLE_OFFSET_Z", oz));
        } else if (slot == 22) {
            org.bukkit.Location previewLoc = player.getEyeLocation().add(player.getLocation().getDirection().multiply(2.5));
            ParticleUtil.spawn(previewLoc, type, Math.max(1, Math.min(250, (int) Math.round(count))), ox, oy, oz, 0.02);
            SoundUtils.playSound(player, "ENTITY_EXPERIENCE_ORB_PICKUP", 0.8f, 1.3f);
            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("gui-particle-preview-sent", type));
        } else if (slot == 26) {
            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
            if (content.isEmpty()) {
                plugin.getCommandManager().editAction(cmdName, actionIndex, "[PARTICLE] FLAME;10;0.0;0.0;0.0");
                plugin.getCommandManager().markDirty(cmdName);
            }
            scheduleTransition(player, () -> plugin.getGUIManager().openActionsMenu(player, cmdName));
        } else if (slot == 18) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex));
        }
    }

    private void handleSoundMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName, int actionIndex) {
        if (event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) return;
        event.setCancelled(true);
        if (clicked == null || clicked.getType() == Material.AIR) return;
        int slot = event.getSlot();

        // Get current values
        com.fabian.xcommands.commands.CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
        if (exec == null || actionIndex < 0 || actionIndex >= exec.getActions().size()) return;

        String action = exec.getActions().get(actionIndex);
        String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
        String[] parts = content.isEmpty() ? new String[0] : content.split(";");
        
        double tmpVol = 1.0;
        double tmpPitch = 1.0;
        try { tmpVol = parts.length > 1 ? Double.parseDouble(parts[1]) : 1.0; } catch (NumberFormatException e) { /* default */ }
        try { tmpPitch = parts.length > 2 ? Double.parseDouble(parts[2]) : 1.0; } catch (NumberFormatException e) { /* default */ }
        final double volume = tmpVol;
        final double pitch = tmpPitch;

        if (slot == 11) { // Sound Select
            scheduleTransition(player, () -> new SoundPickerMenu(plugin, player, cmdName, actionIndex).open(player));
        } else if (slot == 13) { // Volume
            scheduleTransition(player, () -> {
                new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "SOUND_VOLUME", volume);
            });
        } else if (slot == 15) { // Pitch
            scheduleTransition(player, () -> {
                new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "SOUND_PITCH", pitch);
            });
        } else if (slot == 26) { // Confirm
            if (content.isEmpty()) {
                plugin.getCommandManager().editAction(cmdName, actionIndex, "[SOUND] BLOCK_NOTE_BLOCK_PLING;1.0;1.0");
                plugin.getCommandManager().markDirty(cmdName);
            }
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionsMenu(player, cmdName);
            });
        } else if (slot == 18) { // Back
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex);
            });
        }
    }

    private void handleGamemodeMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName, int actionIndex) {
        if (event.getClickedInventory() != CompatibilityUtils.getTopInventory(event)) return;
        event.setCancelled(true);
        if (clicked == null || !clicked.hasItemMeta()) return;
        int slot = event.getSlot();

        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
        if (exec == null || actionIndex < 0 || actionIndex >= exec.getActions().size()) return;

        String action = exec.getActions().get(actionIndex);
        String[] parsed = GamemodeMenu.parseGamemode(action);
        String currentMode = parsed[0];
        String targetPlayer = parsed[1];

        String selectedMode = null;
        if (slot == 10) selectedMode = "SURVIVAL";
        else if (slot == 11) selectedMode = "CREATIVE";
        else if (slot == 12) selectedMode = "ADVENTURE";
        else if (slot == 13) selectedMode = "SPECTATOR";

        if (selectedMode != null) {
            String newAction = "[GAMEMODE] " + selectedMode + (targetPlayer.isEmpty() ? "" : " " + targetPlayer);
            plugin.getCommandManager().editAction(cmdName, actionIndex, newAction);
            plugin.getCommandManager().markDirty(cmdName);
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
            scheduleTransition(player, () -> new GamemodeMenu(plugin).open(player, cmdName, actionIndex));
            return;
        }

        if (slot == 16) {
            if (event.isRightClick()) {
                String newAction = "[GAMEMODE] " + currentMode;
                plugin.getCommandManager().editAction(cmdName, actionIndex, newAction);
                plugin.getCommandManager().markDirty(cmdName);
                SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("action-updated"));
                scheduleTransition(player, () -> new GamemodeMenu(plugin).open(player, cmdName, actionIndex));
            } else {
                scheduleTransition(player, () -> new PlayerPickerMenu(plugin, player, cmdName, actionIndex).open(player));
            }
            return;
        }

        if (slot == 26) {
            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
            if (content.isEmpty()) {
                plugin.getCommandManager().editAction(cmdName, actionIndex, "[GAMEMODE] SURVIVAL");
                plugin.getCommandManager().markDirty(cmdName);
            }
            scheduleTransition(player, () -> plugin.getGUIManager().openActionsMenu(player, cmdName));
        } else if (slot == 18) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex));
        }
    }

    private void handleGiveMenu(InventoryClickEvent event, Player player, ItemStack clicked, String cmdName,
            int actionIndex) {
        event.setCancelled(true);
        if (clicked == null || clicked.getType() == Material.AIR)
            return;

        int slot = event.getSlot();

        // Back button
        if (slot == 18) {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex);
            });
            return;
        }

        // Amount button (Slot 13)
        if (slot == 13) {
            // Get current amount from action
            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(cmdName.toLowerCase());
            if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                String action = exec.getActions().get(actionIndex);
                String amountStr = "1";
                if (action.contains("]")) {
                    String content = action.substring(action.indexOf("]") + 1).trim();
                    String[] parts = content.split(";");
                    if (parts.length > 1)
                        amountStr = parts[1];
                }

                double currentAmount = 1;
                try {
                    currentAmount = Double.parseDouble(amountStr);
                } catch (Exception ignored) {
                }

                final double finalAmount = currentAmount;
                scheduleTransition(player, () -> {
                    new NumericActionMenu(plugin).open(player, cmdName, actionIndex, "GIVE_AMOUNT", finalAmount);
                });
            }
            return;
        }

        // Material (Slot 11)
        if (slot == 11) {
            scheduleTransition(player, () -> MaterialPickerMenu.forGiveAction(plugin, player, cmdName, actionIndex).open(player));
            return;
        }

        // Display Name (Slot 15)
        if (slot == 15) {
            requestChatInput(player, cmdName, InputType.GIVE_DISPLAYNAME, actionIndex);
            return;
        }

        // Confirm
        if (slot == 26) {
            scheduleTransition(player, () -> {
                plugin.getGUIManager().openActionEditMenu(player, cmdName, actionIndex);
            });
        }
    }

    private static class ChatInputRequest {
        String commandName;
        InputType type;
        int actionIndex;

        ChatInputRequest(String commandName, InputType type, int actionIndex) {
            this.commandName = commandName;
            this.type = type;
            this.actionIndex = actionIndex;
        }
    }
}
