package com.fabian.xcommands.menus;

import com.fabian.xapi.menu.Menu;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.managers.ConfigManager;
import com.fabian.xcommands.managers.LanguageManager;
import com.fabian.xcommands.utils.CompatibilityUtils;
import com.fabian.xcommands.utils.DebugLogger;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Global plugin configuration GUI powered by X-API {@link Menu}.
 * Persists changes cleanly via {@link ConfigManager#setValuePreservingComments(String, Object)}.
 */
public class SettingsMenu extends Menu {

    private final XCommands plugin;
    private final Map<Integer, Consumer<InventoryClickEvent>> clickActions = new HashMap<>();

    public SettingsMenu(XCommands plugin, Player viewer) {
        super(plugin, viewer);
        this.plugin = plugin;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-settings-title");
    }

    @Override
    public int getSize() {
        return 36;
    }

    @Override
    public void setMenuItems() {
        clickActions.clear();
        if (inventory == null) return;

        Player player = getViewer();
        if (player == null) return;

        ConfigManager config = plugin.getConfigManager();
        LanguageManager lang = plugin.getLanguageManager();

        fillBorder(ItemBuilder.of("GRAY_STAINED_GLASS_PANE").name(" ").build());
        fillEmpty(ItemBuilder.of("BLACK_STAINED_GLASS_PANE").name(" ").build());

        // Slot 10: Language Selector
        String currentLang = config.getLanguage().toUpperCase(Locale.ROOT);
        setActionItem(10, ItemBuilder.of("WRITABLE_BOOK")
                .name(lang.getMessage("gui-settings-lang"))
                .lore(lang.getLore("gui-settings-lang-lore", currentLang))
                .hideAllFlags()
                .build(), event -> {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            setSuppressNextClose(true);
            CompatibilityUtils.runPlayerTaskLater(plugin, player,
                    () -> new LanguageMenu(plugin, player).open(player), 1L);
        });

        // Slot 12: Effect Duration Unit (ticks <-> seconds)
        boolean secondsUnit = config.isEffectDurationSeconds();
        String unitLabel = lang.getMessage(secondsUnit ? "gui-settings-unit-seconds" : "gui-settings-unit-ticks");
        setActionItem(12, ItemBuilder.of("CLOCK")
                .name(lang.getMessage("gui-settings-effect-unit"))
                .lore(lang.getLore("gui-settings-effect-unit-lore", unitLabel))
                .glow(secondsUnit)
                .hideAllFlags()
                .build(), event -> {
            String next = secondsUnit ? "ticks" : "seconds";
            config.setValuePreservingComments("effect-duration-unit", next);
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.1f);
            refresh();
        });

        // Slot 14: Hide minecraft: namespaced commands
        boolean hideMc = config.isHideMinecraftCommands();
        setActionItem(14, buildToggleItem(
                "COMMAND_BLOCK",
                lang.getMessage("gui-settings-hide-mc"),
                lang.getLore("gui-settings-hide-mc-lore", stateText(lang, hideMc)),
                hideMc
        ), event -> {
            config.setValuePreservingComments("hide-namespaced-commands.hide-minecraft", !hideMc);
            plugin.syncCommandFilter();
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.1f);
            refresh();
        });

        // Slot 16: Hide plugin: namespaced commands
        boolean hidePlugins = config.isHidePluginCommands();
        setActionItem(16, buildToggleItem(
                "REPEATER",
                lang.getMessage("gui-settings-hide-plugins"),
                lang.getLore("gui-settings-hide-plugins-lore", stateText(lang, hidePlugins)),
                hidePlugins
        ), event -> {
            config.setValuePreservingComments("hide-namespaced-commands.hide-plugins", !hidePlugins);
            plugin.syncCommandFilter();
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.1f);
            refresh();
        });

        // Slot 20: Update Checker
        boolean checkUpdates = config.isCheckUpdates();
        setActionItem(20, buildToggleItem(
                "MAP",
                lang.getMessage("gui-settings-updates"),
                lang.getLore("gui-settings-updates-lore", stateText(lang, checkUpdates)),
                checkUpdates
        ), event -> {
            config.setValuePreservingComments("updates.check", !checkUpdates);
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.1f);
            refresh();
        });

        // Slot 22: Notify Updates on Join
        boolean notifyJoin = config.getConfig().getBoolean("updates.notify-on-join", true);
        setActionItem(22, buildToggleItem(
                "OAK_SIGN",
                lang.getMessage("gui-settings-notify"),
                lang.getLore("gui-settings-notify-lore", stateText(lang, notifyJoin)),
                notifyJoin
        ), event -> {
            config.setValuePreservingComments("updates.notify-on-join", !notifyJoin);
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.1f);
            refresh();
        });

        // Slot 24: Debug Mode
        boolean debugEnabled = config.getConfig().getBoolean("debug", false);
        setActionItem(24, buildToggleItem(
                "REDSTONE_TORCH",
                lang.getMessage("gui-settings-debug"),
                lang.getLore("gui-settings-debug-lore", stateText(lang, debugEnabled)),
                debugEnabled
        ), event -> {
            boolean next = !debugEnabled;
            config.setValuePreservingComments("debug", next);
            DebugLogger.setDebug(next);
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.1f);
            refresh();
        });

        // Slot 27: Back to MainMenu
        setActionItem(27, ItemBuilder.of("ARROW")
                .name(lang.getMessage("gui-edit-back"))
                .lore(lang.getLore("gui-back-lore"))
                .build(), event -> {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            setSuppressNextClose(true);
            CompatibilityUtils.runPlayerTaskLater(plugin, player,
                    () -> plugin.getGUIManager().openMainMenu(player), 1L);
        });

        // Slot 31: Reload Plugin
        setActionItem(31, ItemBuilder.of("EMERALD")
                .name(lang.getMessage("gui-settings-reload"))
                .lore(lang.getLore("gui-settings-reload-lore"))
                .hideAllFlags()
                .build(), event -> {
            try {
                config.reload();
                DebugLogger.setDebug(config.getConfig().getBoolean("debug", false));
                plugin.getLanguageManager().reload();
                plugin.getCommandManager().reload();
                if (plugin.getCommandInterceptorListener() != null) {
                    plugin.getCommandInterceptorListener().rebuildAliasLookup();
                }
                plugin.getGUIManager().reload();
                SoundUtils.playSound(player, "ENTITY_PLAYER_LEVELUP", 0.8f, 1.4f);
                player.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("reload-success"));
                setSuppressNextClose(true);
                CompatibilityUtils.runPlayerTaskLater(plugin, player,
                        () -> new SettingsMenu(plugin, player).open(player), 1L);
            } catch (Exception e) {
                SoundUtils.playSound(player, "ENTITY_VILLAGER_NO", 1.0f, 1.0f);
                player.sendMessage(lang.getMessageWithPrefix("reload-error"));
            }
        });
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        Consumer<InventoryClickEvent> action = clickActions.get(event.getRawSlot());
        if (action != null) {
            action.accept(event);
        }
    }

    private void setActionItem(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        setItem(slot, item);
        if (action != null) {
            clickActions.put(slot, action);
        }
    }

    private static String stateText(LanguageManager lang, boolean enabled) {
        return lang.getMessage(enabled ? "gui-edit-reg-on" : "gui-edit-reg-off");
    }

    private static ItemStack buildToggleItem(String material, String name, String[] loreLines, boolean enabled) {
        ItemBuilder builder = ItemBuilder.of(material)
                .name(name)
                .lore(loreLines)
                .hideAllFlags();
        if (enabled) {
            builder.glow(true);
        }
        return builder.build();
    }
}
