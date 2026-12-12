package com.fabian.xcommands.menus;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xapi.utils.InventoryUtil;
import com.fabian.xapi.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Main menu of the plugin GUI
 */
public class MainMenu extends BaseMenu {

    public enum SortMode {
        NAME("gui-main-sort-name"),
        MATERIAL("gui-main-sort-material"),
        ACTIONS("gui-main-sort-actions"),
        NEWEST("gui-main-sort-newest"),
        REGISTERED("gui-main-sort-registered");

        private final String messageKey;

        SortMode(String messageKey) {
            this.messageKey = messageKey;
        }

        public String getMessageKey() {
            return messageKey;
        }

        public SortMode next() {
            SortMode[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }

        public SortMode previous() {
            SortMode[] values = values();
            return values[(this.ordinal() - 1 + values.length) % values.length];
        }
    }

    public MainMenu(XCommands plugin) {
        super(plugin);
    }

    public void open(Player player, int page) {
        open(player, page, SortMode.NAME);
    }

    public void open(Player player, int page, SortMode sortMode) {
        open(player, page, sortMode, null);
    }

    public void open(Player player, int page, SortMode sortMode, String searchQuery) {
        if (sortMode == null) {
            sortMode = SortMode.NAME;
        }
        String query = searchQuery != null ? searchQuery.trim() : "";
        boolean hasQuery = !query.isEmpty();
        String lowerQuery = query.toLowerCase(java.util.Locale.ROOT);

        Map<String, CustomCommandExecutor> commands = plugin.getCommandManager().getCustomCommands();
        List<CustomCommandExecutor> executorList = new ArrayList<>();
        for (CustomCommandExecutor exec : commands.values()) {
            if (!hasQuery || matchesSearch(exec, lowerQuery)) {
                executorList.add(exec);
            }
        }
        executorList.sort(getComparator(sortMode));

        int totalPages = Math.max(1, (int) Math.ceil(executorList.size() / 45.0));
        page = Math.max(0, Math.min(page, totalPages - 1));

        String title = hasQuery
                ? lang.getMessage("gui-main-title-search", query)
                : lang.getMessage("gui-main-title");
        Inventory inv = createInventory(new MenuHolder(MenuHolder.MenuType.MAIN, null, -1, page), 54, title);

        int start = page * 45;
        for (int i = 0; i < 45 && (start + i) < executorList.size(); i++) {
            inv.setItem(i, createCommandItem(executorList.get(start + i)));
        }
        if (executorList.isEmpty() && hasQuery) {
            inv.setItem(22, createItem(Material.BARRIER,
                    lang.getMessage("gui-picker-empty"),
                    lang.getLore("gui-picker-empty-lore")));
        }

        fillBackground(inv);

        // Sort button in bottom-left corner (Slot 45)
        inv.setItem(45, createSortItem(sortMode));

        // Previous Page button (Slot 46, mirrored with Next Page at Slot 52)
        if (page > 0) {
            inv.setItem(46, createItem(Material.ARROW,
                    lang.getMessage("gui-main-prev"),
                    lang.getLore("gui-main-page", page)));
        }

        // Settings button (Slot 48)
        if (player.isOp() || player.hasPermission("xcommands.admin.reload")) {
            inv.setItem(48, createItem(Material.COMPARATOR,
                    lang.getMessage("gui-main-settings"),
                    lang.getLore("gui-main-settings-lore")));
        }

        // Add Command button (Slot 49)
        inv.setItem(49, createItem(Material.NETHER_STAR,
                lang.getMessage("gui-main-create"),
                lang.getLore("gui-main-create-lore")));

        // Search Commands button (Slot 50, right side of Nether Star)
        String queryLabel = hasQuery ? query : lang.getMessage("gui-none");
        String searchLoreKey = hasQuery ? "gui-picker-search-active-lore" : "gui-picker-search-lore";
        ItemBuilder searchBtn = ItemBuilder.of(Material.COMPASS)
                .name(lang.getMessage("gui-picker-search"))
                .lore(lang.getLore(searchLoreKey, queryLabel));
        if (hasQuery) {
            searchBtn.glow(true);
        }
        inv.setItem(50, searchBtn.build());

        // Clear Search button when a query is active (Slot 51)
        if (hasQuery) {
            inv.setItem(51, createItem(Material.BARRIER,
                    lang.getMessage("gui-picker-clear-search"),
                    lang.getLore("gui-picker-clear-search-lore", query)));
        }

        // Next Page button (Slot 52)
        if (page + 1 < totalPages) {
            inv.setItem(52, createItem(Material.ARROW,
                    lang.getMessage("gui-main-next"),
                    lang.getLore("gui-main-page", page + 2)));
        }

        // Help Button (Slot 53)
        inv.setItem(53, createItem(Material.BOOK,
                lang.getMessage("gui-main-help"),
                lang.getLore("gui-main-help-lore")));

        smartOpenInventory(player, inv);
    }

    private boolean matchesSearch(CustomCommandExecutor exec, String lowerQuery) {
        if (exec.getCommandName() != null && exec.getCommandName().toLowerCase(java.util.Locale.ROOT).contains(lowerQuery)) {
            return true;
        }
        String strippedDisplay = exec.getDisplayName() != null
                ? com.fabian.xcommands.utils.ColorUtils.stripColor(exec.getDisplayName()).toLowerCase(java.util.Locale.ROOT)
                : "";
        if (strippedDisplay.contains(lowerQuery)) {
            return true;
        }
        if (exec.getDescription() != null && exec.getDescription().toLowerCase(java.util.Locale.ROOT).contains(lowerQuery)) {
            return true;
        }
        for (String alias : exec.getAliases()) {
            if (alias != null && alias.toLowerCase(java.util.Locale.ROOT).contains(lowerQuery)) {
                return true;
            }
        }
        return false;
    }

    private Comparator<CustomCommandExecutor> getComparator(SortMode sortMode) {
        switch (sortMode) {
            case MATERIAL:
                return Comparator.comparing((CustomCommandExecutor e) -> {
                    Material mat = InventoryUtil.matchMaterial(e.getMaterial());
                    return (mat != null ? mat : Material.COMMAND_BLOCK).name();
                }, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(CustomCommandExecutor::getCommandName, String.CASE_INSENSITIVE_ORDER);
            case ACTIONS:
                return Comparator.comparingInt((CustomCommandExecutor e) -> e.getActions().size())
                        .reversed()
                        .thenComparing(CustomCommandExecutor::getCommandName, String.CASE_INSENSITIVE_ORDER);
            case NEWEST:
                return Comparator.comparingLong(CustomCommandExecutor::getCreationTime)
                        .reversed()
                        .thenComparing(CustomCommandExecutor::getCommandName, String.CASE_INSENSITIVE_ORDER);
            case REGISTERED:
                return Comparator.comparing(CustomCommandExecutor::isRegistered)
                        .reversed()
                        .thenComparing(CustomCommandExecutor::getCommandName, String.CASE_INSENSITIVE_ORDER);
            case NAME:
            default:
                return Comparator.comparing(CustomCommandExecutor::getCommandName, String.CASE_INSENSITIVE_ORDER);
        }
    }

    private ItemStack createSortItem(SortMode currentMode) {
        List<String> lore = new ArrayList<>();
        for (SortMode mode : SortMode.values()) {
            String label = lang.getMessage(mode.getMessageKey());
            if (mode == currentMode) {
                lore.add(lang.getMessage("gui-main-sort-active", label));
            } else {
                lore.add(lang.getMessage("gui-main-sort-inactive", label));
            }
        }
        lore.add("");
        lore.add(lang.getMessage("gui-main-sort-click-left"));
        lore.add(lang.getMessage("gui-main-sort-click-right"));

        return createItem(Material.HOPPER, lang.getMessage("gui-main-sort"), lore.toArray(new String[0]));
    }

    private ItemStack createCommandItem(CustomCommandExecutor executor) {
        Material mat = InventoryUtil.matchMaterial(executor.getMaterial());
        if (mat == null) mat = Material.COMMAND_BLOCK;

        List<String> lore = new ArrayList<>();
        String descText = executor.getDescription() != null ? executor.getDescription() : "";
        lore.add(com.fabian.xcommands.utils.ColorUtils.translate("&7" + descText));
        lore.add("");
        String statusText = executor.isRegistered()
                ? lang.getMessage("gui-edit-reg-on")
                : lang.getMessage("gui-edit-reg-off");
        String permText = (executor.getPermission() == null || executor.getPermission().isEmpty())
                ? lang.getMessage("gui-none")
                : executor.getPermission();
        String rawFileBase = (executor.getOriginalName() != null && !executor.getOriginalName().trim().isEmpty())
                ? executor.getOriginalName().trim()
                : executor.getCommandName();
        String fileName = com.fabian.xapi.utils.FileUtil.sanitizeYamlFileName(rawFileBase);
        if (fileName == null || fileName.isEmpty()) {
            fileName = rawFileBase + ".yml";
        }
        lore.add(lang.getMessage("gui-main-lore-file", fileName));
        lore.add(lang.getMessage("gui-main-lore-status", statusText));
        lore.add(lang.getMessage("gui-main-lore-actions", executor.getActions().size()));
        lore.add(lang.getMessage("gui-main-lore-permission", permText));
        lore.add(lang.getMessage("gui-main-lore-cooldown", executor.getCooldown()));
        lore.add("");
        lore.add(lang.getMessage("gui-main-click-left"));
        lore.add(lang.getMessage("gui-main-click-right"));

        ItemStack item = ItemBuilder.of(mat)
                .name(executor.getDisplayName())
                .lore(lore)
                .build();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(keyCommandName, PersistentDataType.STRING, executor.getCommandName());
            item.setItemMeta(meta);
        }
        return item;
    }
}
