package com.fabian.xcommands.menus;

import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Paginated language selector powered by X-API {@link com.fabian.xapi.menu.PaginatedMenu}.
 */
public class LanguageMenu extends XPaginatedMenu {

    public LanguageMenu(XCommands plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override
    public String getTitle() {
        return lang.getMessage("gui-picker-lang-title", getDisplayPage(), getTotalPages());
    }

    @Override
    protected List<MenuItem> getEntries() {
        String current = plugin.getConfigManager().getLanguage();
        List<String> available = lang.getAvailableLanguages();
        List<MenuItem> entries = new ArrayList<>();

        for (String code : available) {
            boolean active = code.equalsIgnoreCase(current);
            String stateLine = active ? lang.getMessage("gui-gamemode-selected") : lang.getMessage("gui-picker-click-select");
            String friendlyName = resolveLanguageDisplayName(code);

            ItemBuilder builder = ItemBuilder.of(active ? "ENCHANTED_BOOK" : "BOOK")
                    .name((active ? "&a" : "&e") + friendlyName + " &7(" + code.toUpperCase(Locale.ROOT) + ")")
                    .lore(lang.getLore("gui-picker-lang-lore", code, stateLine))
                    .hideAllFlags();
            if (active) {
                builder.glow(true);
            }

            entries.add(MenuItem.of(builder.build(), event -> {
                Player clicker = (Player) event.getWhoClicked();
                plugin.getConfigManager().setLanguage(code);
                SoundUtils.playSound(clicker, "ENTITY_EXPERIENCE_ORB_PICKUP", 1.0f, 1.2f);
                clicker.sendMessage(plugin.getLanguageManager().getMessageWithPrefix("language-changed", code.toUpperCase(Locale.ROOT)));
                transitionTo(clicker, () -> new SettingsMenu(plugin, clicker).open(clicker));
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

        addBackButton(player, () -> new SettingsMenu(plugin, player).open(player));
        addPageIndicator(getDisplayPage(), getTotalPages());
    }

    private static String resolveLanguageDisplayName(String code) {
        if (code == null) return "Unknown";
        switch (code.toLowerCase(Locale.ROOT)) {
            case "en":
                return "English";
            case "es":
                return "Español";
            case "pt":
                return "Português";
            case "ja":
                return "日本語";
            case "ru":
                return "Русский";
            case "custom":
                return "Custom";
            default:
                return code.toUpperCase(Locale.ROOT);
        }
    }
}
