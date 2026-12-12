package com.fabian.xcommands.menus;

import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.listeners.InventoryListener;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Paginated online player skull picker powered by X-API {@link ItemBuilder#playerSkull(org.bukkit.OfflinePlayer)}
 * and {@link com.fabian.xapi.menu.PaginatedMenu}. Used for selecting target players in [GAMEMODE] actions.
 */
public class PlayerPickerMenu extends XPaginatedMenu {

    private static final int SLOT_SELF = 46;

    private final String commandName;
    private final int actionIndex;
    private String searchQuery = "";

    public PlayerPickerMenu(XCommands plugin, Player viewer, String commandName, int actionIndex) {
        super(plugin, viewer);
        this.commandName = commandName;
        this.actionIndex = actionIndex;
    }

    @Override
    public String getTitle() {
        return lang.getMessage("gui-picker-player-title", getDisplayPage(), getTotalPages());
    }

    @Override
    protected List<MenuItem> getEntries() {
        String currentTarget = resolveCurrentTarget();
        String query = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.ROOT) : "";

        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));

        List<MenuItem> entries = new ArrayList<>();
        for (Player target : online) {
            if (target == null) continue;
            String targetName = target.getName();
            if (!query.isEmpty() && !targetName.toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }

            boolean selected = !currentTarget.isEmpty() && targetName.equalsIgnoreCase(currentTarget);
            String stateLine = selected ? lang.getMessage("gui-gamemode-selected") : lang.getMessage("gui-picker-click-select");
            String worldName = target.getWorld() != null ? target.getWorld().getName() : "-";

            ItemBuilder builder = ItemBuilder.playerSkull(target)
                    .name((selected ? "&a" : "&e") + targetName)
                    .lore(lang.getLore("gui-picker-player-lore",
                            worldName,
                            target.getGameMode().name(),
                            stateLine))
                    .hideAllFlags();
            if (selected) {
                builder.glow(true);
            }

            entries.add(MenuItem.of(builder.build(), event -> {
                Player clicker = (Player) event.getWhoClicked();
                applyTarget(clicker, targetName);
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

        addBackButton(player, () -> new GamemodeMenu(plugin).open(player, commandName, actionIndex));

        ItemStack selfBtn = ItemBuilder.of("ENDER_EYE")
                .name(lang.getMessage("gui-picker-player-self"))
                .lore(lang.getLore("gui-picker-player-self-lore"))
                .build();
        setItem(SLOT_SELF, selfBtn, event -> applyTarget(player, ""));

        addSearchControls(
                player,
                searchQuery,
                newQuery -> {
                    this.searchQuery = newQuery;
                    setPage(0);
                    open(player);
                },
                () -> open(player)
        );

        ItemStack manualBtn = ItemBuilder.of("NAME_TAG")
                .name(lang.getMessage("gui-picker-manual"))
                .lore(lang.getLore("gui-picker-manual-lore"))
                .build();
        setItem(SLOT_MANUAL, manualBtn, event -> {
            setSuppressNextClose(true);
            InventoryListener listener = plugin.getInventoryListener();
            if (listener != null) {
                listener.requestManualInput(player, commandName, InventoryListener.InputType.GAMEMODE_PLAYER, actionIndex);
            }
        });
    }

    private void applyTarget(Player player, String targetName) {
        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
        if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
            String action = exec.getActions().get(actionIndex);
            String[] parsed = GamemodeMenu.parseGamemode(action);
            String mode = parsed[0];
            String newAction = "[GAMEMODE] " + mode + (targetName.isEmpty() ? "" : " " + targetName);
            plugin.getCommandManager().editAction(commandName, actionIndex, newAction);
            plugin.getCommandManager().markDirty(commandName);
            player.sendMessage(lang.getMessageWithPrefix("action-updated"));
        }
        SoundUtils.playSound(player, "ENTITY_EXPERIENCE_ORB_PICKUP", 1.0f, 1.2f);
        transitionTo(player, () -> new GamemodeMenu(plugin).open(player, commandName, actionIndex));
    }

    private String resolveCurrentTarget() {
        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
        if (exec == null || actionIndex < 0 || actionIndex >= exec.getActions().size()) {
            return "";
        }
        String[] parsed = GamemodeMenu.parseGamemode(exec.getActions().get(actionIndex));
        return parsed[1];
    }
}
