package com.fabian.xcommands.menus;

import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xapi.utils.ParticleUtil;
import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.commands.CustomCommandExecutor;
import com.fabian.xcommands.listeners.InventoryListener;
import com.fabian.xcommands.utils.SoundUtils;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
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
 * Paginated particle picker with live in-world preview (Left Click) and selection (Right Click).
 */
public class ParticlePickerMenu extends XPaginatedMenu {

    private static volatile List<String> cachedParticles;

    private final String commandName;
    private final int actionIndex;
    private String searchQuery;

    public ParticlePickerMenu(XCommands plugin, Player viewer, String commandName, int actionIndex) {
        this(plugin, viewer, commandName, actionIndex, "");
    }

    private ParticlePickerMenu(XCommands plugin, Player viewer, String commandName, int actionIndex, String searchQuery) {
        super(plugin, viewer);
        this.commandName = commandName;
        this.actionIndex = actionIndex;
        this.searchQuery = searchQuery != null ? searchQuery : "";
    }

    @Override
    public String getTitle() {
        return lang.getMessage("gui-picker-particle-title", getDisplayPage(), getTotalPages());
    }

    @Override
    protected List<MenuItem> getEntries() {
        String[] params = readParticleParams();
        String currentType = params[0].toUpperCase(Locale.ROOT).replace("MINECRAFT:", "").replace('.', '_');
        String lowerQuery = searchQuery.trim().toLowerCase(Locale.ROOT);
        List<String> all = getAllParticles();
        List<MenuItem> entries = new ArrayList<>();

        for (String particleName : all) {
            if (!lowerQuery.isEmpty() && !particleName.toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                continue;
            }
            boolean selected = particleName.equalsIgnoreCase(currentType);
            String stateLine = selected ? lang.getMessage("gui-gamemode-selected") : lang.getMessage("gui-picker-particle-right");

            ItemBuilder builder = ItemBuilder.of(resolveIcon(particleName))
                    .name((selected ? "&a" : "&e") + particleName)
                    .lore(lang.getLore("gui-picker-particle-lore",
                            lang.getMessage("gui-picker-particle-left"),
                            stateLine))
                    .hideAllFlags();
            if (selected) {
                builder.glow(true);
            }

            entries.add(MenuItem.of(builder.build(), event -> {
                Player clicker = (Player) event.getWhoClicked();
                if (event.isRightClick()) {
                    applySelection(clicker, particleName);
                } else {
                    Location eye = clicker.getEyeLocation();
                    Location previewLoc = eye.clone().add(eye.getDirection().normalize().multiply(2.0));
                    ParticleUtil.spawn(clicker, particleName, previewLoc, 15, 0.25, 0.25, 0.25, 0.02);
                    SoundUtils.playSound(clicker, "UI_BUTTON_CLICK", 0.8f, 1.3f);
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

        addBackButton(player, () -> new ParticleMenu(plugin).open(player, commandName, actionIndex));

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
                listener.requestManualInput(player, commandName, InventoryListener.InputType.PARTICLE_TYPE, actionIndex);
            }
        });
    }

    private void reopenFresh(Player player) {
        setSuppressNextClose(true);
        new ParticlePickerMenu(plugin, player, commandName, actionIndex, searchQuery).open(player);
    }

    private void applySelection(Player player, String particleName) {
        String[] params = readParticleParams();
        String newAction = "[PARTICLE] " + particleName + ";" + params[1] + params[2];
        plugin.getCommandManager().editAction(commandName, actionIndex, newAction);
        plugin.getCommandManager().markDirty(commandName);
        SoundUtils.playSound(player, "ENTITY_EXPERIENCE_ORB_PICKUP", 1.0f, 1.2f);
        player.sendMessage(lang.getMessageWithPrefix("action-updated"));
        transitionTo(player, () -> new ParticleMenu(plugin).open(player, commandName, actionIndex));
    }

    private String[] readParticleParams() {
        String type = "FLAME";
        String amount = "10";
        String extraOffsets = "";
        CustomCommandExecutor exec = plugin.getCommandManager().getCustomCommands().get(commandName.toLowerCase(Locale.ROOT));
        if (exec != null && actionIndex >= 0 && actionIndex < exec.getActions().size()) {
            String action = exec.getActions().get(actionIndex);
            String content = action.contains("]") ? action.substring(action.indexOf("]") + 1).trim() : "";
            if (!content.isEmpty()) {
                if (content.contains(";")) {
                    String[] parts = content.split(";", 3);
                    if (parts.length > 0 && !parts[0].trim().isEmpty()) type = parts[0].trim();
                    if (parts.length > 1 && !parts[1].trim().isEmpty()) amount = parts[1].trim();
                    if (parts.length > 2 && !parts[2].trim().isEmpty()) extraOffsets = ";" + parts[2].trim();
                } else {
                    String[] parts = content.split("\\s+");
                    if (parts.length > 0 && !parts[0].trim().isEmpty()) type = parts[0].trim();
                    if (parts.length == 2) {
                        amount = parts[1].trim();
                    } else if (parts.length >= 4) {
                        if (parts.length >= 5) amount = parts[4].trim();
                        extraOffsets = ";" + parts[1].trim() + ";" + parts[2].trim() + ";" + parts[3].trim();
                    }
                }
            }
        }
        return new String[]{type, amount, extraOffsets};
    }

    private static String resolveIcon(String particleName) {
        if (particleName.contains("FLAME") || particleName.contains("FIRE") || particleName.contains("LAVA")) return "BLAZE_POWDER";
        if (particleName.contains("HEART") || particleName.contains("LOVE")) return "POPPY";
        if (particleName.contains("REDSTONE") || particleName.contains("DUST")) return "REDSTONE";
        if (particleName.contains("WATER") || particleName.contains("BUBBLE") || particleName.contains("SPLASH") || particleName.contains("RAIN")) {
            return "WATER_BUCKET";
        }
        if (particleName.contains("SMOKE") || particleName.contains("POOF") || particleName.contains("CLOUD")) return "GUNPOWDER";
        if (particleName.contains("ENCHANT")) return "ENCHANTING_TABLE";
        if (particleName.contains("HAPPY") || particleName.contains("EMERALD")) return "EMERALD";
        if (particleName.contains("ANGRY") || particleName.contains("DAMAGE")) return "IRON_SWORD";
        if (particleName.contains("NOTE")) return "NOTE_BLOCK";
        if (particleName.contains("PORTAL") || particleName.contains("DRAGON") || particleName.contains("END")) return "ENDER_PEARL";
        if (particleName.contains("SNOW")) return "SNOWBALL";
        return "FIREWORK_STAR";
    }

    private static List<String> getAllParticles() {
        List<String> cached = cachedParticles;
        if (cached != null) {
            return cached;
        }
        Set<String> names = new TreeSet<>();

        // 1. Registry.PARTICLE_TYPE (1.14 - 26.3+)
        try {
            Field field = Registry.class.getField("PARTICLE_TYPE");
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
        } catch (Throwable ignored) {
        }

        // 2. Enum constants fallback
        Class<?> particleClass = Particle.class;
        if (names.isEmpty() && particleClass.isEnum()) {
            try {
                Object[] constants = particleClass.getEnumConstants();
                if (constants != null) {
                    for (Object p : constants) {
                        if (p instanceof Enum<?>) {
                            names.add(((Enum<?>) p).name());
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        // 3. Static fields fallback
        if (names.isEmpty()) {
            for (Field f : Particle.class.getFields()) {
                if (Modifier.isStatic(f.getModifiers()) && Particle.class.isAssignableFrom(f.getType())) {
                    names.add(f.getName());
                }
            }
        }

        cachedParticles = Collections.unmodifiableList(new ArrayList<>(names));
        return cachedParticles;
    }
}
