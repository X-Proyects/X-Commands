package com.fabian.xcommands.menus;

import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.listeners.InventoryListener;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Paginated sound picker with live audio preview (Left Click) and selection (Right Click),
 * compatible across Spigot/Paper/Folia 1.16.5 through 26.3+ (avoiding direct Sound.values() bytecode).
 */
public class SoundPickerMenu extends XPaginatedMenu {

    public enum Category {
        ALL("JUKEBOX", "gui-picker-cat-all"),
        BLOCK("STONE", "gui-picker-sound-block"),
        ENTITY("CREEPER_HEAD", "gui-picker-sound-entity"),
        UI_MUSIC("NOTE_BLOCK", "gui-picker-sound-ui"),
        ITEM_AMBIENT("FLINT_AND_STEEL", "gui-picker-sound-ambient");

        private final String icon;
        private final String langKey;

        Category(String icon, String langKey) {
            this.icon = icon;
            this.langKey = langKey;
        }
    }

    private static volatile List<String> cachedSounds;

    private final String commandName;
    private final int actionIndex;
    private Category category;
    private String searchQuery;

    public SoundPickerMenu(XCommands plugin, Player viewer, String commandName, int actionIndex) {
        this(plugin, viewer, commandName, actionIndex, Category.ALL, "");
    }

    private SoundPickerMenu(XCommands plugin, Player viewer, String commandName, int actionIndex,
                            Category category, String searchQuery) {
        super(plugin, viewer);
        this.commandName = commandName;
        this.actionIndex = actionIndex;
        this.category = category != null ? category : Category.ALL;
        this.searchQuery = searchQuery != null ? searchQuery : "";
    }

    @Override
    public String getTitle() {
        return lang.getMessage("gui-picker-sound-title", getDisplayPage(), getTotalPages());
    }

    @Override
    protected List<MenuItem> getEntries() {
        String[] params = readSoundParams();
        String currentSound = params[0];
        float volume = parseFloatOr(params[1], 1.0f);
        float pitch = parseFloatOr(params[2], 1.0f);

        String normalizedCurrent = currentSound.toUpperCase(Locale.ROOT).replace("MINECRAFT:", "").replace('.', '_');
        String lowerQuery = searchQuery.trim().toLowerCase(Locale.ROOT);
        List<String> all = getAllSounds();
        List<MenuItem> entries = new ArrayList<>();

        for (String soundName : all) {
            if (!matchesCategory(soundName, category)) {
                continue;
            }
            if (!lowerQuery.isEmpty() && !soundName.toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                continue;
            }

            boolean selected = soundName.equalsIgnoreCase(normalizedCurrent);
            String stateLine = selected ? lang.getMessage("gui-gamemode-selected") : lang.getMessage("gui-picker-sound-right");
            String icon = resolveIcon(soundName);

            ItemBuilder builder = ItemBuilder.of(icon)
                    .name((selected ? "&a" : "&b") + soundName)
                    .lore(lang.getLore("gui-picker-sound-lore",
                            lang.getMessage("gui-picker-sound-left"),
                            stateLine))
                    .hideAllFlags();
            if (selected) {
                builder.glow(true);
            }

            entries.add(MenuItem.of(builder.build(), event -> {
                Player clicker = (Player) event.getWhoClicked();
                if (event.isRightClick()) {
                    applySelection(clicker, soundName);
                } else {
                    SoundUtils.playSound(clicker, soundName, Math.max(0.1f, Math.min(10f, volume)),
                            Math.max(0.1f, Math.min(2f, pitch)));
                }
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

        addBackButton(player, () -> new SoundMenu(plugin).open(player, commandName, actionIndex));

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

        ItemStack manualBtn = ItemBuilder.of("NAME_TAG")
                .name(lang.getMessage("gui-picker-manual"))
                .lore(lang.getLore("gui-picker-manual-lore"))
                .build();
        setItem(SLOT_MANUAL, manualBtn, event -> {
            setSuppressNextClose(true);
            InventoryListener listener = plugin.getInventoryListener();
            if (listener != null) {
                listener.requestManualInput(player, commandName, InventoryListener.InputType.SOUND_TYPE, actionIndex);
            }
        });
    }

    private void reopenFresh(Player player) {
        setSuppressNextClose(true);
        new SoundPickerMenu(plugin, player, commandName, actionIndex, category, searchQuery).open(player);
    }

    private void applySelection(Player player, String soundName) {
        String[] params = readSoundParams();
        String newAction = "[SOUND] " + soundName + ";" + params[1] + ";" + params[2];
        plugin.getCommandManager().editAction(commandName, actionIndex, newAction);
        plugin.getCommandManager().markDirty(commandName);
        SoundUtils.playSound(player, "ENTITY_EXPERIENCE_ORB_PICKUP", 1.0f, 1.2f);
        player.sendMessage(lang.getMessageWithPrefix("action-updated"));
        transitionTo(player, () -> new SoundMenu(plugin).open(player, commandName, actionIndex));
    }

    private String[] readSoundParams() {
        String sound = "BLOCK_NOTE_BLOCK_PLING";
        String volume = "1.0";
        String pitch = "1.0";
        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
        if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
            String action = exec.getActions().get(actionIndex);
            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
            String[] parts = content.isEmpty() ? new String[0] : content.split(";");
            if (parts.length > 0 && !parts[0].trim().isEmpty()) sound = parts[0].trim();
            if (parts.length > 1 && !parts[1].trim().isEmpty()) volume = parts[1].trim();
            if (parts.length > 2 && !parts[2].trim().isEmpty()) pitch = parts[2].trim();
        }
        return new String[]{sound, volume, pitch};
    }

    private static float parseFloatOr(String raw, float fallback) {
        try {
            return Float.parseFloat(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean matchesCategory(String soundName, Category cat) {
        if (cat == Category.ALL) return true;
        if (cat == Category.BLOCK) return soundName.startsWith("BLOCK_");
        if (cat == Category.ENTITY) return soundName.startsWith("ENTITY_");
        if (cat == Category.UI_MUSIC) {
            return soundName.startsWith("UI_") || soundName.startsWith("MUSIC_") || soundName.startsWith("RECORD_");
        }
        return !soundName.startsWith("BLOCK_") && !soundName.startsWith("ENTITY_")
                && !soundName.startsWith("UI_") && !soundName.startsWith("MUSIC_") && !soundName.startsWith("RECORD_");
    }

    private static String resolveIcon(String soundName) {
        if (soundName.startsWith("BLOCK_NOTE_BLOCK") || soundName.startsWith("MUSIC_") || soundName.startsWith("RECORD_")) {
            return "NOTE_BLOCK";
        }
        if (soundName.startsWith("BLOCK_")) return "JUKEBOX";
        if (soundName.startsWith("ENTITY_")) return "CREEPER_HEAD";
        if (soundName.startsWith("UI_")) return "BELL";
        if (soundName.startsWith("ITEM_")) return "BLAZE_ROD";
        if (soundName.startsWith("WEATHER_")) return "WATER_BUCKET";
        return "PAPER";
    }

    private static List<String> getAllSounds() {
        List<String> cached = cachedSounds;
        if (cached != null) {
            return cached;
        }
        Set<String> names = new TreeSet<>();

        // 1. Registry lookup (1.14 - 26.3+, interface-safe for 1.21.3+)
        try {
            Field field;
            try {
                field = Registry.class.getField("SOUND_EVENT");
            } catch (NoSuchFieldException ignored) {
                field = Registry.class.getField("SOUNDS");
            }
            Object reg = field.get(null);
            if (reg instanceof Iterable<?>) {
                Class<?> keyedClass = Class.forName("org.bukkit.Keyed");
                Method getKeyMethod = keyedClass.getMethod("getKey");
                for (Object entry : (Iterable<?>) reg) {
                    if (entry != null && keyedClass.isInstance(entry)) {
                        Object keyObj = getKeyMethod.invoke(entry);
                        if (keyObj instanceof NamespacedKey) {
                            String key = ((NamespacedKey) keyObj).getKey();
                            if (key != null && !key.isEmpty()) {
                                names.add(key.toUpperCase(Locale.ROOT).replace('.', '_'));
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        // 2. Enum constants fallback (1.16.5 - 1.21.2)
        Class<?> soundClass = Sound.class;
        if (names.isEmpty() && soundClass.isEnum()) {
            try {
                Object[] constants = soundClass.getEnumConstants();
                if (constants != null) {
                    for (Object s : constants) {
                        if (s instanceof Enum<?>) {
                            names.add(((Enum<?>) s).name());
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        // 3. Static fields fallback
        if (names.isEmpty()) {
            for (Field f : Sound.class.getFields()) {
                if (Modifier.isStatic(f.getModifiers()) && Sound.class.isAssignableFrom(f.getType())) {
                    names.add(f.getName());
                }
            }
        }

        cachedSounds = Collections.unmodifiableList(new ArrayList<>(names));
        return cachedSounds;
    }
}
