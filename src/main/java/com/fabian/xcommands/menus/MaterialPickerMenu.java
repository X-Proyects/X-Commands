package com.fabian.xcommands.menus;

import com.fabian.xapi.utils.InventoryUtil;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.listeners.InventoryListener;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Paginated material/item picker powered by X-API {@link com.fabian.xapi.menu.PaginatedMenu}.
 * Used for both Command Edit Icons and [GIVE] action materials.
 */
public class MaterialPickerMenu extends XPaginatedMenu {

    public enum TargetMode {
        COMMAND_ICON,
        GIVE_MATERIAL
    }

    public enum Category {
        ALL("CHEST", "gui-picker-cat-all"),
        BLOCKS("GRASS_BLOCK", "gui-picker-cat-blocks"),
        EQUIPMENT("DIAMOND_SWORD", "gui-picker-cat-equipment"),
        CONSUMABLES("GOLDEN_APPLE", "gui-picker-cat-consumables"),
        UTILITY("REDSTONE", "gui-picker-cat-utility");

        private final String icon;
        private final String langKey;

        Category(String icon, String langKey) {
            this.icon = icon;
            this.langKey = langKey;
        }
    }

    private static volatile List<Material> cachedMaterials;

    private final TargetMode targetMode;
    private final String commandName;
    private final int actionIndex;
    private Category category;
    private String searchQuery;

    private MaterialPickerMenu(XCommands plugin, Player viewer, TargetMode targetMode,
                               String commandName, int actionIndex, Category category, String searchQuery) {
        super(plugin, viewer);
        this.targetMode = targetMode;
        this.commandName = commandName;
        this.actionIndex = actionIndex;
        this.category = category != null ? category : Category.ALL;
        this.searchQuery = searchQuery != null ? searchQuery : "";
    }

    public static MaterialPickerMenu forCommandIcon(XCommands plugin, Player viewer, String commandName) {
        return new MaterialPickerMenu(plugin, viewer, TargetMode.COMMAND_ICON, commandName, -1, Category.ALL, "");
    }

    public static MaterialPickerMenu forGiveAction(XCommands plugin, Player viewer, String commandName, int actionIndex) {
        return new MaterialPickerMenu(plugin, viewer, TargetMode.GIVE_MATERIAL, commandName, actionIndex, Category.ALL, "");
    }

    @Override
    public String getTitle() {
        return lang.getMessage("gui-picker-material-title", getDisplayPage(), getTotalPages());
    }

    @Override
    protected List<MenuItem> getEntries() {
        String currentMatName = resolveCurrentMaterialName();
        String lowerQuery = searchQuery.trim().toLowerCase(Locale.ROOT);
        List<Material> all = getDisplayableMaterials();
        List<MenuItem> entries = new ArrayList<>();

        for (Material mat : all) {
            if (!matchesCategory(mat, category)) {
                continue;
            }
            if (!lowerQuery.isEmpty() && !mat.name().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                continue;
            }

            boolean selected = currentMatName != null && mat.name().equalsIgnoreCase(currentMatName);
            String stateLine = selected ? lang.getMessage("gui-gamemode-selected") : lang.getMessage("gui-picker-click-select");

            ItemBuilder builder = ItemBuilder.of(mat)
                    .name((selected ? "&a" : "&e") + mat.name())
                    .lore(lang.getLore("gui-picker-material-lore", formatPrettyName(mat.name()), stateLine))
                    .hideAllFlags();
            if (selected) {
                builder.glow(true);
            }

            ItemStack display = builder.build();
            if (InventoryUtil.isAir(display)) {
                continue;
            }

            entries.add(MenuItem.of(display, event -> {
                Player clicker = (Player) event.getWhoClicked();
                applySelection(clicker, mat);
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

        // Top category bar (slots 2..6)
        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            Category cat = categories[i];
            boolean active = (cat == this.category);
            ItemBuilder btn = ItemBuilder.of(cat.icon)
                    .name((active ? "&a" : "&e") + lang.getMessage(cat.langKey))
                    .lore(lang.getLore(active ? "gui-gamemode-selected" : "gui-gamemode-select"))
                    .hideAllFlags();
            if (active) {
                btn.glow(true);
            }
            setItem(2 + i, btn.build(), event -> {
                SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
                this.category = cat;
                this.page = 0;
                reopenFresh(player);
            });
        }

        // Back (45)
        addBackButton(player, this::openParentMenu);

        // Search & Clear/Page Indicator (48, 49)
        addSearchControls(
                player,
                searchQuery,
                newQuery -> {
                    this.searchQuery = newQuery;
                    this.page = 0;
                    reopenFresh(player);
                },
                () -> reopenFresh(player)
        );

        // Manual Chat Input (53)
        ItemStack manualBtn = ItemBuilder.of("NAME_TAG")
                .name(lang.getMessage("gui-picker-manual"))
                .lore(lang.getLore("gui-picker-manual-lore"))
                .build();
        setItem(SLOT_MANUAL, manualBtn, event -> {
            setSuppressNextClose(true);
            InventoryListener listener = plugin.getInventoryListener();
            if (listener != null) {
                InventoryListener.InputType inputType = targetMode == TargetMode.COMMAND_ICON
                        ? InventoryListener.InputType.COMMAND_MATERIAL
                        : InventoryListener.InputType.GIVE_MATERIAL;
                listener.requestManualInput(player, commandName, inputType, actionIndex);
            }
        });
    }

    private void reopenFresh(Player player) {
        setSuppressNextClose(true);
        new MaterialPickerMenu(plugin, player, targetMode, commandName, actionIndex, category, searchQuery).open(player);
    }

    private void applySelection(Player player, Material mat) {
        if (targetMode == TargetMode.COMMAND_ICON) {
            plugin.getCommandManager().updateConfigValue(commandName, "material", mat.name());
            plugin.getCommandManager().markDirty(commandName);
            player.sendMessage(lang.getMessageWithPrefix("command-material-updated", mat.name()));
        } else {
            CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
            if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
                String action = exec.getActions().get(actionIndex);
                String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
                String[] parts = content.split(";", 3);
                String amount = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : "1";
                String customName = parts.length > 2 ? parts[2] : "";
                String newAction = "[GIVE] " + mat.name() + ";" + amount + (customName.isEmpty() ? "" : ";" + customName);
                plugin.getCommandManager().editAction(commandName, actionIndex, newAction);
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
        if (targetMode == TargetMode.COMMAND_ICON) {
            plugin.getGUIManager().openCommandEditMenu(player, commandName);
        } else {
            new GiveMenu(plugin).open(player, commandName, actionIndex);
        }
    }

    private String resolveCurrentMaterialName() {
        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
        if (exec == null) return null;
        if (targetMode == TargetMode.COMMAND_ICON) {
            Material matched = InventoryUtil.matchMaterial(exec.getMaterial());
            return matched != null ? matched.name() : exec.getMaterial();
        }
        if (actionIndex >= 0 && actionIndex < exec.getActions().size()) {
            String action = exec.getActions().get(actionIndex);
            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
            String[] parts = content.split(";", 2);
            if (parts.length > 0 && !parts[0].trim().isEmpty()) {
                Material matched = InventoryUtil.matchMaterial(parts[0].trim());
                return matched != null ? matched.name() : parts[0].trim();
            }
        }
        return "DIAMOND";
    }

    private static List<Material> getDisplayableMaterials() {
        List<Material> cached = cachedMaterials;
        if (cached != null) {
            return cached;
        }
        List<Material> list = new ArrayList<>();
        for (Material mat : Material.values()) {
            if (mat == null || InventoryUtil.isAir(mat) || mat.name().startsWith("LEGACY_")) {
                continue;
            }
            try {
                if (!mat.isItem()) {
                    continue;
                }
            } catch (Throwable ignored) {
            }
            try {
                ItemStack probe = new ItemStack(mat);
                if (InventoryUtil.isAir(probe)) {
                    continue;
                }
            } catch (Throwable ignored) {
                continue;
            }
            list.add(mat);
        }
        list.sort(Comparator.comparing(Material::name));
        cachedMaterials = Collections.unmodifiableList(list);
        return cachedMaterials;
    }

    private static boolean matchesCategory(Material mat, Category cat) {
        if (cat == Category.ALL) return true;
        if (cat == Category.BLOCKS) return mat.isBlock();

        String name = mat.name();
        boolean equipment = name.endsWith("_SWORD") || name.endsWith("_AXE") || name.endsWith("_PICKAXE")
                || name.endsWith("_SHOVEL") || name.endsWith("_HOE") || name.endsWith("_HELMET")
                || name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")
                || name.endsWith("_HORSE_ARMOR") || name.equals("BOW") || name.equals("CROSSBOW")
                || name.equals("TRIDENT") || name.equals("SHIELD") || name.equals("ELYTRA")
                || name.equals("FISHING_ROD") || name.equals("FLINT_AND_STEEL") || name.equals("SHEARS")
                || name.equals("TOTEM_OF_UNDYING") || name.equals("ARROW") || name.equals("SPECTRAL_ARROW")
                || name.equals("TIPPED_ARROW") || name.equals("MACE");
        if (cat == Category.EQUIPMENT) return equipment;

        boolean consumable = mat.isEdible() || name.contains("POTION") || name.equals("MILK_BUCKET")
                || name.equals("HONEY_BOTTLE") || name.equals("CAKE") || name.equals("EXPERIENCE_BOTTLE");
        if (cat == Category.CONSUMABLES) return consumable;

        return !mat.isBlock() && !equipment && !consumable;
    }

    private static String formatPrettyName(String raw) {
        String[] words = raw.toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }
}
