package com.fabian.xcommands.menus;

import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.listeners.InventoryListener;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Paginated world selector powered by X-API {@link com.fabian.xapi.menu.PaginatedMenu}.
 * Supports Command World Restriction, [TELEPORT] world, and [IF_WORLD] / ![IF_WORLD] actions.
 */
public class WorldPickerMenu extends XPaginatedMenu {

    public enum TargetMode {
        COMMAND_WORLD,
        TELEPORT_WORLD,
        IF_WORLD
    }

    private final TargetMode targetMode;
    private final String commandName;
    private final int actionIndex;

    private WorldPickerMenu(XCommands plugin, Player viewer, TargetMode targetMode, String commandName, int actionIndex) {
        super(plugin, viewer);
        this.targetMode = targetMode;
        this.commandName = commandName;
        this.actionIndex = actionIndex;
    }

    public static WorldPickerMenu forCommandWorld(XCommands plugin, Player viewer, String commandName) {
        return new WorldPickerMenu(plugin, viewer, TargetMode.COMMAND_WORLD, commandName, -1);
    }

    public static WorldPickerMenu forTeleportWorld(XCommands plugin, Player viewer, String commandName, int actionIndex) {
        return new WorldPickerMenu(plugin, viewer, TargetMode.TELEPORT_WORLD, commandName, actionIndex);
    }

    public static WorldPickerMenu forIfWorld(XCommands plugin, Player viewer, String commandName, int actionIndex) {
        return new WorldPickerMenu(plugin, viewer, TargetMode.IF_WORLD, commandName, actionIndex);
    }

    @Override
    public String getTitle() {
        return lang.getMessage("gui-picker-world-title", getDisplayPage(), getTotalPages());
    }

    @Override
    protected List<MenuItem> getEntries() {
        String currentWorld = resolveCurrentWorld();
        List<World> worlds = Bukkit.getWorlds();
        List<MenuItem> entries = new ArrayList<>();

        for (World world : worlds) {
            if (world == null) continue;
            String worldName = world.getName();
            boolean selected = currentWorld != null && !currentWorld.isEmpty() && worldName.equalsIgnoreCase(currentWorld);
            String stateLine = selected ? lang.getMessage("gui-gamemode-selected") : lang.getMessage("gui-picker-click-select");

            ItemBuilder builder = ItemBuilder.of(resolveEnvironmentIcon(world.getEnvironment()))
                    .name((selected ? "&a" : "&b") + worldName)
                    .lore(lang.getLore("gui-picker-world-lore",
                            world.getEnvironment().name(),
                            world.getPlayers().size(),
                            stateLine))
                    .hideAllFlags();
            if (selected) {
                builder.glow(true);
            }

            entries.add(MenuItem.of(builder.build(), event -> {
                Player clicker = (Player) event.getWhoClicked();
                applySelection(clicker, worldName);
            }));
        }

        if (entries.isEmpty()) {
            entries.add(MenuItem.of(ItemBuilder.of("BARRIER")
                    .name(lang.getMessage("gui-picker-empty"))
                    .lore(lang.getLore("gui-picker-empty-lore"))
                    .build()));
        }

        return entries;
    }

    @Override
    protected void onAfterRender() {
        Player player = getViewer();
        if (player == null) return;

        addBackButton(player, this::openParentMenu);

        if (targetMode == TargetMode.COMMAND_WORLD) {
            ItemStack clearBtn = ItemBuilder.of("ENDER_EYE")
                    .name(lang.getMessage("gui-picker-world-clear"))
                    .lore(lang.getLore("gui-picker-world-clear-lore"))
                    .build();
            setItem(SLOT_CENTER, clearBtn, event -> applySelection(player, ""));
        } else {
            addPageIndicator(getDisplayPage(), getTotalPages());
        }

        ItemStack manualBtn = ItemBuilder.of("NAME_TAG")
                .name(lang.getMessage("gui-picker-manual"))
                .lore(lang.getLore("gui-picker-manual-lore"))
                .build();
        setItem(SLOT_MANUAL, manualBtn, event -> {
            setSuppressNextClose(true);
            InventoryListener listener = plugin.getInventoryListener();
            if (listener != null) {
                InventoryListener.InputType inputType;
                if (targetMode == TargetMode.COMMAND_WORLD) {
                    inputType = InventoryListener.InputType.COMMAND_WORLD;
                } else if (targetMode == TargetMode.TELEPORT_WORLD) {
                    inputType = InventoryListener.InputType.TELEPORT_WORLD;
                } else {
                    inputType = InventoryListener.InputType.ACTION_CONTENT;
                }
                listener.requestManualInput(player, commandName, inputType, actionIndex);
            }
        });
    }

    private void applySelection(Player player, String worldName) {
        if (targetMode == TargetMode.COMMAND_WORLD) {
            plugin.getCommandManager().updateConfigValue(commandName, "world", worldName);
            player.sendMessage(lang.getMessageWithPrefix("command-world-updated",
                    worldName.isEmpty() ? lang.getMessage("gui-none") : worldName));
        } else if (targetMode == TargetMode.TELEPORT_WORLD) {
            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
            if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                String action = exec.getActions().get(actionIndex);
                String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                String[] parts = content.isEmpty() ? new String[0] : content.split(";");
                String x = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "0";
                String y = parts.length > 2 && !parts[2].trim().isEmpty() ? parts[2].trim() : "64";
                String z = parts.length > 3 && !parts[3].trim().isEmpty() ? parts[3].trim() : "0";
                String yaw = parts.length > 4 && !parts[4].trim().isEmpty() ? parts[4].trim() : null;
                String pitch = parts.length > 5 && !parts[5].trim().isEmpty() ? parts[5].trim() : null;
                String newAction = "[TELEPORT] " + worldName + ";" + x + ";" + y + ";" + z
                        + (yaw != null ? ";" + yaw + (pitch != null ? ";" + pitch : "") : "");
                plugin.getCommandManager().editAction(commandName, actionIndex, newAction);
                plugin.getCommandManager().markDirty(commandName);
                player.sendMessage(lang.getMessageWithPrefix("action-updated"));
            }
        } else {
            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
            if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                String action = exec.getActions().get(actionIndex);
                String prefix = action.trim().startsWith("!") ? "![IF_WORLD] " : "[IF_WORLD] ";
                plugin.getCommandManager().editAction(commandName, actionIndex, prefix + worldName);
                plugin.getCommandManager().markDirty(commandName);
                player.sendMessage(lang.getMessageWithPrefix("action-updated"));
            }
        }

        SoundUtils.playSound(player, "ENTITY_EXPERIENCE_ORB_PICKUP", 1.0f, 1.2f);
        transitionTo(player, this::openParentMenu);
    }

    private void openParentMenu() {
        Player player = getViewer();
        if (player == null || !player.isOnline()) return;
        if (targetMode == TargetMode.COMMAND_WORLD) {
            plugin.getGUIManager().openCommandEditMenu(player, commandName);
        } else if (targetMode == TargetMode.TELEPORT_WORLD) {
            new TeleportMenu(plugin).open(player, commandName, actionIndex);
        } else {
            plugin.getGUIManager().openActionEditMenu(player, commandName, actionIndex);
        }
    }

    private String resolveCurrentWorld() {
        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
        if (exec == null) return "";
        if (targetMode == TargetMode.COMMAND_WORLD) {
            return exec.getWorld() != null ? exec.getWorld() : "";
        }
        if (actionIndex >= 0 && actionIndex < exec.getActions().size()) {
            String action = exec.getActions().get(actionIndex);
            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
            if (targetMode == TargetMode.TELEPORT_WORLD) {
                String[] parts = content.isEmpty() ? new String[0] : content.split(";", 2);
                return parts.length > 0 && !parts[0].trim().isEmpty() ? parts[0].trim() : "world";
            }
            return content;
        }
        return "";
    }

    private static String resolveEnvironmentIcon(World.Environment env) {
        if (env == null) return "GRASS_BLOCK";
        switch (env) {
            case NETHER:
                return "NETHERRACK";
            case THE_END:
                return "END_STONE";
            case NORMAL:
                return "GRASS_BLOCK";
            default:
                return "BEACON";
        }
    }
}
