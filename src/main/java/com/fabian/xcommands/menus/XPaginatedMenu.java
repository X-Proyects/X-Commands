package com.fabian.xcommands.menus;

import com.fabian.xapi.input.ChatInputManager;
import com.fabian.xapi.menu.PaginatedMenu;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.managers.LanguageManager;
import com.fabian.xcommands.utils.ColorUtils;
import com.fabian.xcommands.utils.CompatibilityUtils;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;

/**
 * Shared X-Commands base for {@link PaginatedMenu} screens powered by X-API.
 * Uses a 54-slot layout with a top action/filter bar (slots 0-8), 36 content slots (9-44),
 * and a bottom navigation bar (slots 45-53).
 */
public abstract class XPaginatedMenu extends PaginatedMenu {

    protected static final int[] DEFAULT_36_SLOTS = createRange(9, 44);
    protected static final int SLOT_BACK = 45;
    protected static final int SLOT_PREV = 47;
    protected static final int SLOT_SEARCH = 48;
    protected static final int SLOT_CENTER = 49;
    protected static final int SLOT_NEXT = 51;
    protected static final int SLOT_MANUAL = 53;

    protected final XCommands plugin;
    protected final LanguageManager lang;

    protected XPaginatedMenu(XCommands plugin, Player viewer) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.lang = plugin.getLanguageManager();
        setContentSlots(DEFAULT_36_SLOTS);
        setPreviousButtonSlot(SLOT_PREV);
        setNextButtonSlot(SLOT_NEXT);
    }

    @Override
    public int getSize() {
        return 54;
    }

    @Override
    protected boolean reopenOnPageChange() {
        return true;
    }

    @Override
    protected void setDecorations() {
        if (inventory == null) return;
        ItemStack topGlass = ItemBuilder.of("BLACK_STAINED_GLASS_PANE").name(" ").build();
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, topGlass);
        }
        ItemStack bottomGlass = ItemBuilder.of("GRAY_STAINED_GLASS_PANE").name(" ").build();
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, bottomGlass);
        }
    }

    @Override
    protected ItemStack createPreviousButton(int currentPage, int totalPages) {
        int prevPage = Math.max(1, currentPage - 1);
        return ItemBuilder.of("ARROW")
                .name(lang.getMessage("gui-main-prev"))
                .lore(lang.getLore("gui-main-page", prevPage))
                .build();
    }

    @Override
    protected ItemStack createNextButton(int currentPage, int totalPages) {
        int nextPage = Math.min(totalPages, currentPage + 1);
        return ItemBuilder.of("ARROW")
                .name(lang.getMessage("gui-main-next"))
                .lore(lang.getLore("gui-main-page", nextPage))
                .build();
    }

    protected void addBackButton(Player player, Runnable onBack) {
        ItemStack back = ItemBuilder.of("ARROW")
                .name(lang.getMessage("gui-edit-back"))
                .lore(lang.getLore("gui-back-lore"))
                .build();
        setItem(SLOT_BACK, back, event -> {
            SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
            transitionTo(player, onBack);
        });
    }

    protected void addPageIndicator(int currentPage, int totalPages) {
        ItemStack indicator = ItemBuilder.of("PAPER")
                .name(lang.getMessage("gui-picker-page", currentPage, totalPages))
                .build();
        setItem(SLOT_CENTER, indicator);
    }

    protected void addSearchControls(Player player, String currentQuery, Consumer<String> onQueryChanged, Runnable onReopen) {
        boolean hasQuery = currentQuery != null && !currentQuery.trim().isEmpty();
        String queryLabel = hasQuery ? currentQuery : lang.getMessage("gui-none");
        String searchLoreKey = hasQuery ? "gui-picker-search-active-lore" : "gui-picker-search-lore";

        ItemBuilder searchBuilder = ItemBuilder.of("COMPASS")
                .name(lang.getMessage("gui-picker-search"))
                .lore(lang.getLore(searchLoreKey, queryLabel));
        if (hasQuery) {
            searchBuilder.glow(true);
        }

        setItem(SLOT_SEARCH, searchBuilder.build(), (InventoryClickEvent event) -> {
            if (hasQuery && event.isRightClick()) {
                SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
                onQueryChanged.accept("");
                return;
            }
            promptSearch(player, onQueryChanged, onReopen);
        });

        if (hasQuery) {
            ItemStack clearBtn = ItemBuilder.of("BARRIER")
                    .name(lang.getMessage("gui-picker-clear-search"))
                    .lore(lang.getLore("gui-picker-clear-search-lore", currentQuery))
                    .build();
            setItem(SLOT_CENTER, clearBtn, event -> {
                SoundUtils.playSound(player, "UI_BUTTON_CLICK", 1.0f, 1.0f);
                onQueryChanged.accept("");
            });
        } else {
            addPageIndicator(getDisplayPage(), getTotalPages());
        }
    }

    protected void promptSearch(Player player, Consumer<String> onQuery, Runnable onReopen) {
        ChatInputManager chatManager = plugin.getChatInputManager();
        if (chatManager == null) {
            return;
        }
        String cancelWord = ColorUtils.stripColor(lang.getMessage("chat-input-cancel")).trim();
        if (cancelWord.isEmpty()) {
            cancelWord = "cancel";
        }
        final String resolvedCancel = cancelWord;

        setSuppressNextClose(true);
        player.closeInventory();

        String promptMsg = lang.getMessageWithPrefix("gui-picker-search-prompt", resolvedCancel);
        chatManager.prompt(
                player,
                promptMsg,
                resolvedCancel,
                600L,
                input -> {
                    String trimmed = input != null ? input.trim() : "";
                    if (trimmed.equalsIgnoreCase("cancel") || trimmed.equalsIgnoreCase(resolvedCancel)) {
                        player.sendMessage(lang.getMessageWithPrefix("input-cancelled"));
                        onReopen.run();
                        return;
                    }
                    onQuery.accept(trimmed);
                },
                () -> {
                    player.sendMessage(lang.getMessageWithPrefix("input-cancelled"));
                    onReopen.run();
                },
                () -> player.sendMessage(lang.getMessageWithPrefix("chat-input-timeout"))
        );
    }

    protected void transitionTo(Player player, Runnable nextScreen) {
        setSuppressNextClose(true);
        CompatibilityUtils.runPlayerTaskLater(plugin, player, nextScreen, 1L);
    }

    protected static int[] createRange(int fromInclusive, int toInclusive) {
        int[] slots = new int[toInclusive - fromInclusive + 1];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = fromInclusive + i;
        }
        return slots;
    }
}
