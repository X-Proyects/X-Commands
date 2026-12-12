package com.fabian.xcommands.menus;

import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.listeners.InventoryListener;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Paginated potion effect picker powered by X-API {@link com.fabian.xapi.menu.PaginatedMenu},
 * resolving {@link PotionEffectType} cleanly across 1.16.5 through 26.3+.
 */
public class EffectPickerMenu extends XPaginatedMenu {

    private static volatile List<String> cachedEffects;

    private final String commandName;
    private final int actionIndex;
    private String searchQuery;

    public EffectPickerMenu(XCommands plugin, Player viewer, String commandName, int actionIndex) {
        this(plugin, viewer, commandName, actionIndex, "");
    }

    private EffectPickerMenu(XCommands plugin, Player viewer, String commandName, int actionIndex, String searchQuery) {
        super(plugin, viewer);
        this.commandName = commandName;
        this.actionIndex = actionIndex;
        this.searchQuery = searchQuery != null ? searchQuery : "";
    }

    @Override
    public String getTitle() {
        return lang.getMessage("gui-picker-effect-title", getDisplayPage(), getTotalPages());
    }

    @Override
    protected List<MenuItem> getEntries() {
        String[] params = readEffectParams();
        String currentType = params[0].toUpperCase(Locale.ROOT).replace("MINECRAFT:", "").replace(" ", "_");
        String lowerQuery = searchQuery.trim().toLowerCase(Locale.ROOT);
        List<String> all = getAllEffects();
        List<MenuItem> entries = new ArrayList<>();

        for (String effectName : all) {
            if (!lowerQuery.isEmpty() && !effectName.toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                continue;
            }
            boolean selected = effectName.equalsIgnoreCase(currentType);
            String stateLine = selected ? lang.getMessage("gui-gamemode-selected") : lang.getMessage("gui-picker-click-select");

            ItemBuilder builder = ItemBuilder.of(resolveIcon(effectName))
                    .name((selected ? "&a" : "&b") + effectName)
                    .lore(lang.getLore("gui-picker-effect-lore", stateLine))
                    .hideAllFlags();
            if (selected) {
                builder.glow(true);
            }

            entries.add(MenuItem.of(builder.build(), event -> {
                Player clicker = (Player) event.getWhoClicked();
                applySelection(clicker, effectName);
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

        addBackButton(player, () -> new EffectMenu(plugin).open(player, commandName, actionIndex));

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
                listener.requestManualInput(player, commandName, InventoryListener.InputType.EFFECT_TYPE, actionIndex);
            }
        });
    }

    private void reopenFresh(Player player) {
        setSuppressNextClose(true);
        new EffectPickerMenu(plugin, player, commandName, actionIndex, searchQuery).open(player);
    }

    private void applySelection(Player player, String effectName) {
        String[] params = readEffectParams();
        String newAction = "[EFFECT] " + effectName + ";" + params[1] + ";" + params[2];
        plugin.getCommandManager().editAction(commandName, actionIndex, newAction);
        plugin.getCommandManager().markDirty(commandName);
        SoundUtils.playSound(player, "ENTITY_EXPERIENCE_ORB_PICKUP", 1.0f, 1.2f);
        player.sendMessage(lang.getMessageWithPrefix("action-updated"));
        transitionTo(player, () -> new EffectMenu(plugin).open(player, commandName, actionIndex));
    }

    private String[] readEffectParams() {
        String type = "SPEED";
        String duration = "60";
        String amplifier = "1";
        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
        if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
            String action = exec.getActions().get(actionIndex);
            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
            String[] parts = content.isEmpty() ? new String[0] : content.split(";");
            if (parts.length > 0 && !parts[0].trim().isEmpty()) type = parts[0].trim();
            if (parts.length > 1 && !parts[1].trim().isEmpty()) duration = parts[1].trim();
            if (parts.length > 2 && !parts[2].trim().isEmpty()) amplifier = parts[2].trim();
        }
        return new String[]{type, duration, amplifier};
    }

    private static String resolveIcon(String effectName) {
        if (effectName.contains("SPEED")) return "SUGAR";
        if (effectName.contains("STRENGTH") || effectName.contains("INCREASE_DAMAGE")) return "BLAZE_POWDER";
        if (effectName.contains("REGENERATION") || effectName.contains("HEALTH") || effectName.equals("HEAL")) return "GOLDEN_APPLE";
        if (effectName.contains("FIRE_RESISTANCE")) return "MAGMA_CREAM";
        if (effectName.contains("NIGHT_VISION")) return "GOLDEN_CARROT";
        if (effectName.contains("WATER_BREATHING")) return "PUFFERFISH";
        if (effectName.contains("JUMP")) return "RABBIT_FOOT";
        if (effectName.contains("SLOW_FALLING") || effectName.contains("LEVITATION")) return "FEATHER";
        if (effectName.contains("HASTE") || effectName.contains("FAST_DIGGING")) return "GOLDEN_PICKAXE";
        if (effectName.contains("INVISIBILITY")) return "GLASS";
        if (effectName.contains("RESISTANCE")) return "IRON_CHESTPLATE";
        if (effectName.contains("POISON") || effectName.contains("WITHER") || effectName.contains("WEAKNESS") || effectName.contains("HARM")) {
            return "FERMENTED_SPIDER_EYE";
        }
        if (effectName.contains("ABSORPTION")) return "GOLD_INGOT";
        if (effectName.contains("SATURATION")) return "COOKED_BEEF";
        return "POTION";
    }

    @SuppressWarnings("deprecation")
    private static List<String> getAllEffects() {
        List<String> cached = cachedEffects;
        if (cached != null) {
            return cached;
        }
        Set<String> names = new TreeSet<>();

        // 1. Try Registry.EFFECT (1.21.2+) and Registry.POTION_EFFECT_TYPE (1.18 - 1.21.1)
        for (String fieldName : new String[]{"EFFECT", "POTION_EFFECT_TYPE"}) {
            try {
                Field field = Registry.class.getField(fieldName);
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
                                    names.add(key.toUpperCase(Locale.ROOT));
                                }
                            }
                        }
                    }
                }
                if (!names.isEmpty()) {
                    break;
                }
            } catch (Throwable ignored) {
            }
        }

        // 2. Reflective fallback to PotionEffectType.values() (1.16.5 - 1.20.x)
        if (names.isEmpty()) {
            try {
                Class<?> petClass = PotionEffectType.class;
                Object valuesObj = petClass.getMethod("values").invoke(null);
                if (valuesObj instanceof Object[]) {
                    Method getNameMethod = petClass.getMethod("getName");
                    for (Object type : (Object[]) valuesObj) {
                        if (type != null) {
                            Object rawName = getNameMethod.invoke(type);
                            if (rawName != null) {
                                names.add(rawName.toString().toUpperCase(Locale.ROOT));
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        cachedEffects = Collections.unmodifiableList(new ArrayList<>(names));
        return cachedEffects;
    }
}
