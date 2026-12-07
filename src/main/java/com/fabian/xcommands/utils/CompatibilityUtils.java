package com.fabian.xcommands.utils;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.lang.reflect.Method;

/**
 * Utility class to handle cross-version compatibility between Spigot and Paper.
 * Handles differences in Inventory creation, Title sending, and ActionBar.
 */
@SuppressWarnings({"unchecked", "deprecation"})
public class CompatibilityUtils {

    private static volatile Boolean isPaper = null;
    private static volatile Method eventGetViewMethod = null;
    private static volatile Method playerGetOpenInventoryMethod = null;
    private static volatile Method viewGetTopInventoryMethod = null;
    private static volatile Method viewGetCursorMethod = null;
    private static volatile Method viewSetCursorMethod = null;
    private static volatile Method playerKickComponentMethod = null;
    private static volatile Method legacySectionMethod = null;
    private static volatile Method legacyDeserializeMethod = null;
    private static volatile Boolean playerKickChecked = false;
    private static volatile Boolean foliaSchedulersChecked = false;
    private static volatile Object globalRegionScheduler = null;
    private static volatile Method globalExecuteMethod = null;
    private static volatile Method globalRunDelayedMethod = null;
    private static volatile Method globalRunAtFixedRateMethod = null;
    private static volatile Method entityGetSchedulerMethod = null;
    private static volatile Method entityRunDelayedMethod = null;

    /**
     * Checks if the server is running Paper (for Adventure API support).
     */
    public static boolean isPaper() {
        if (isPaper == null) {
            DebugLogger.debug("Detecting server platform (Paper/Spigot)...");
            try {
                // Check for a class that is definitely Paper and likely to stay
                Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
                isPaper = true;
                DebugLogger.debug("Detected Paper (Folia RegionizedServer)");
                return true;
            } catch (ClassNotFoundException ignored) {}
            
            try {
                Class.forName("io.papermc.paper.plugin.configuration.PluginMeta");
                isPaper = true;
            } catch (ClassNotFoundException e) {
                isPaper = false;
                DebugLogger.debug("Detected Spigot (not Paper)");
            }
        }
        return isPaper;
    }

    /**
     * Creates an inventory with compatibility for both Spigot (String) and Paper
     * (Component).
     */
    public static Inventory createInventory(InventoryHolder holder, int size, String title) {
        String translatedTitle = ColorUtils.translate(title);

        if (isPaper()) {
            try {
                // net.kyori.adventure.text.Component component =
                // ColorUtils.miniMessage(translatedTitle);
                // We use reflection to call Bukkit.createInventory(InventoryHolder, int,
                // Component)
                Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
                Method deserializeMethod = Class
                        .forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer")
                        .getMethod("legacySection");
                Object serializer = deserializeMethod.invoke(null);
                Object component = serializer.getClass().getMethod("deserialize", String.class).invoke(serializer,
                        translatedTitle);

                Method createInv = Bukkit.class.getMethod("createInventory", InventoryHolder.class, int.class,
                        componentClass);
                return (Inventory) createInv.invoke(null, holder, size, component);
            } catch (Exception e) {
                // Fallback to String version if something fails
            }
        }

        // Default Spigot/Legacy version
        return Bukkit.createInventory(holder, size, translatedTitle);
    }

    /**
     * Sends an ActionBar message with compatibility.
     */
    public static void sendActionBar(Player player, String message) {
        if (player == null)
            return;
        String translated = ColorUtils.translate(message);

        if (isPaper()) {
            try {
                Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
                Method deserializeMethod = Class
                        .forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer")
                        .getMethod("legacySection");
                Object serializer = deserializeMethod.invoke(null);
                Object component = serializer.getClass().getMethod("deserialize", String.class).invoke(serializer,
                        translated);

                Method sendActionBar = player.getClass().getMethod("sendActionBar", componentClass);
                sendActionBar.invoke(player, component);
                return;
            } catch (Exception ignored) {
            }
        }

        // Spigot fallback
        try {
            player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                    net.md_5.bungee.api.chat.TextComponent.fromLegacyText(translated));
        } catch (Exception ignored) {
        }
    }

    /**
     * Sends a Title message with compatibility.
     */
    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        if (player == null)
            return;

        String t = ColorUtils.translate(title);
        String s = ColorUtils.translate(subtitle);

        // Standard Bukkit method (works on almost everything, though deprecated on
        // Paper)
        player.sendTitle(t, s, fadeIn, stay, fadeOut);
    }

    /**
     * Sets the display name of an ItemMeta with compatibility.
     */
    public static void setDisplayName(org.bukkit.inventory.meta.ItemMeta meta, String name) {
        if (meta == null)
            return;
        String translated = ColorUtils.translate(name);

        if (isPaper()) {
            try {
                Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
                Class<?> decorationClass = Class.forName("net.kyori.adventure.text.format.TextDecoration");
                Class<?> stateClass = Class.forName("net.kyori.adventure.text.format.TextDecoration$State");
                
                Object italicDecoration = decorationClass.getField("ITALIC").get(null);
                Object stateFalse = stateClass.getField("FALSE").get(null);

                Method deserializeMethod = Class
                        .forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer")
                        .getMethod("legacySection");
                Object serializer = deserializeMethod.invoke(null);
                Method deserialize = serializer.getClass().getMethod("deserialize", String.class);
                Method decoration = componentClass.getMethod("decoration", decorationClass, stateClass);

                Object component = deserialize.invoke(serializer, translated);
                // Force italics to false
                component = decoration.invoke(component, italicDecoration, stateFalse);

                Method setDisplayName = meta.getClass().getMethod("displayName", componentClass);
                setDisplayName.invoke(meta, component);
                return;
            } catch (Exception ignored) {
            }
        }

        // Spigot fallback
        meta.setDisplayName(translated.startsWith("§") ? translated : "§f" + translated);
    }

    /**
     * Sets the lore of an ItemMeta with compatibility.
     */
    public static void setLore(org.bukkit.inventory.meta.ItemMeta meta, java.util.List<String> lore) {
        if (meta == null || lore == null)
            return;
        java.util.List<String> translatedLore = new java.util.ArrayList<>();
        for (String line : lore) {
            translatedLore.add(ColorUtils.translate(line));
        }

        if (isPaper()) {
            try {
                Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
                Class<?> decorationClass = Class.forName("net.kyori.adventure.text.format.TextDecoration");
                Class<?> stateClass = Class.forName("net.kyori.adventure.text.format.TextDecoration$State");
                
                Object italicDecoration = decorationClass.getField("ITALIC").get(null);
                Object stateFalse = stateClass.getField("FALSE").get(null);

                Method deserializeMethod = Class
                        .forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer")
                        .getMethod("legacySection");
                Object serializer = deserializeMethod.invoke(null);
                Method deserialize = serializer.getClass().getMethod("deserialize", String.class);
                Method decoration = componentClass.getMethod("decoration", decorationClass, stateClass);

                java.util.List<Object> components = new java.util.ArrayList<>();
                for (String line : translatedLore) {
                    // Handle empty or space-only lines to ensure they aren't purple
                    String finalLine = (line == null || line.trim().isEmpty()) ? "§7 " : line;
                    Object comp = deserialize.invoke(serializer, finalLine);
                    // Force italics to false to prevent purple lore effect
                    comp = decoration.invoke(comp, italicDecoration, stateFalse);
                    components.add(comp);
                }

                Method setLore = meta.getClass().getMethod("lore", java.util.List.class);
                setLore.invoke(meta, components);
                return;
            } catch (Exception ignored) {
            }
        }

        // Spigot fallback - prepend reset and gray color if it's likely to be purple
        java.util.List<String> spigotLore = new java.util.ArrayList<>();
        for (String line : translatedLore) {
            if (!line.startsWith("§")) {
                spigotLore.add("§7" + line);
            } else {
                spigotLore.add(line);
            }
        }
        meta.setLore(spigotLore);
    }

    /**
     * Gets the display name of an ItemMeta as a legacy String.
     */
    public static String getDisplayName(org.bukkit.inventory.meta.ItemMeta meta) {
        if (meta == null)
            return "";

        if (isPaper()) {
            try {
                Method getDisplayName = meta.getClass().getMethod("displayName");
                Object component = getDisplayName.invoke(meta);
                if (component == null)
                    return "";

                Method serializeMethod = Class
                        .forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer")
                        .getMethod("legacySection");
                Object serializer = serializeMethod.invoke(null);
                Method serialize = serializer.getClass().getMethod("serialize",
                        Class.forName("net.kyori.adventure.text.Component"));

                return (String) serialize.invoke(serializer, component);
            } catch (Exception ignored) {
            }
        }

        // Spigot fallback
        return meta.hasDisplayName() ? meta.getDisplayName() : "";
    }

    /**
     * Sends a message to a CommandSender with compatibility.
     */
    public static void sendMessage(org.bukkit.command.CommandSender sender, String message) {
        if (sender == null || message == null || message.isEmpty()) return;
        String translated = ColorUtils.translate(message);
        if (translated.isEmpty()) return;

        if (isPaper()) {
            try {
                Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
                Method deserializeMethod = Class.forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer")
                        .getMethod("legacySection");
                Object serializer = deserializeMethod.invoke(null);
                Object component = serializer.getClass().getMethod("deserialize", String.class).invoke(serializer, translated);
                if (component == null) return;

                Method sendMessage = sender.getClass().getMethod("sendMessage", componentClass);
                sendMessage.invoke(sender, component);
                return;
            } catch (Exception ignored) {}
        }

        // Spigot fallback - Using Spigot API if possible for better formatting support
        if (sender instanceof Player) {
            try {
                ((Player) sender).spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(translated));
                return;
            } catch (NoSuchMethodError | Exception ignored) {}
        }

        // Console or fallback — strip § codes to avoid garbled output on Windows CP437/CP850
        sender.sendMessage(org.bukkit.ChatColor.stripColor(translated));
    }

    /**
     * Broadcasts a message to all players with compatibility.
     */
    public static void broadcast(String message) {
        if (message == null) return;
        String translated = ColorUtils.translate(message);

        if (isPaper()) {
            try {
                Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
                Method deserializeMethod = Class.forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer")
                        .getMethod("legacySection");
                Object serializer = deserializeMethod.invoke(null);
                Object component = serializer.getClass().getMethod("deserialize", String.class).invoke(serializer, translated);

                Method broadcast = Bukkit.class.getMethod("broadcast", componentClass);
                broadcast.invoke(null, component);
                return;
            } catch (Exception ignored) {}
        }

        // Spigot fallback
        Bukkit.broadcastMessage(translated);
    }

    /**
     * Gets the display name of a player with compatibility.
     */
    public static String getPlayerDisplayName(Player player) {
        if (player == null) return "";

        if (isPaper()) {
            try {
                Method displayName = player.getClass().getMethod("displayName");
                Object component = displayName.invoke(player);
                if (component == null) return player.getName();

                Method serializeMethod = Class
                        .forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer")
                        .getMethod("legacySection");
                Object serializer = serializeMethod.invoke(null);
                Method serialize = serializer.getClass().getMethod("serialize",
                        Class.forName("net.kyori.adventure.text.Component"));

                return (String) serialize.invoke(serializer, component);
            } catch (Exception ignored) {
            }
        }

        // Spigot fallback
        return player.getDisplayName();
    }

    /**
     * Gets the plugin version with compatibility.
     */
    @SuppressWarnings("deprecation")
    public static String getVersion(org.bukkit.plugin.Plugin plugin) {
        if (isPaper()) {
            try {
                Method getPluginMeta = plugin.getClass().getMethod("getPluginMeta");
                Object meta = getPluginMeta.invoke(plugin);
                return (String) meta.getClass().getMethod("getVersion").invoke(meta);
            } catch (Exception ignored) {}
        }
        return plugin.getDescription().getVersion();
    }

    /**
     * Kicks a player with Adventure Component on Paper or legacy String on Spigot (1.16.5 - 26.3).
     */
    public static void kickPlayer(Player player, String reason) {
        if (player == null) return;
        String translated = ColorUtils.translate(reason == null ? "" : reason);

        if (!playerKickChecked) {
            synchronized (CompatibilityUtils.class) {
                if (!playerKickChecked) {
                    try {
                        Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
                        playerKickComponentMethod = Player.class.getMethod("kick", componentClass);
                        Class<?> lcsClass = Class.forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer");
                        legacySectionMethod = lcsClass.getMethod("legacySection");
                        Object serializer = legacySectionMethod.invoke(null);
                        legacyDeserializeMethod = serializer.getClass().getMethod("deserialize", String.class);
                    } catch (Throwable ignored) {
                        playerKickComponentMethod = null;
                    }
                    playerKickChecked = true;
                }
            }
        }

        if (playerKickComponentMethod != null && legacySectionMethod != null && legacyDeserializeMethod != null) {
            try {
                Object serializer = legacySectionMethod.invoke(null);
                Object component = legacyDeserializeMethod.invoke(serializer, translated);
                playerKickComponentMethod.invoke(player, component);
                return;
            } catch (Throwable ignored) {
            }
        }

        player.kickPlayer(translated);
    }

    /**
     * Safely obtains the InventoryView object without linking to InventoryView as class vs interface (1.16.5 - 26.3).
     */
    public static Object getView(org.bukkit.event.inventory.InventoryEvent event) {
        if (event == null) return null;
        try {
            if (eventGetViewMethod == null) {
                eventGetViewMethod = org.bukkit.event.inventory.InventoryEvent.class.getMethod("getView");
            }
            return eventGetViewMethod.invoke(event);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Safely gets the top inventory of an InventoryEvent (avoids IncompatibleClassChangeError on 1.21 - 26.3).
     */
    public static Inventory getTopInventory(org.bukkit.event.inventory.InventoryEvent event) {
        if (event == null) return null;
        Object view = getView(event);
        Inventory top = getTopInventory(view);
        return top != null ? top : event.getInventory();
    }

    /**
     * Safely gets the top inventory from an InventoryView instance via reflection.
     */
    public static Inventory getTopInventory(Object view) {
        if (view == null) return null;
        try {
            if (viewGetTopInventoryMethod == null) {
                viewGetTopInventoryMethod = Class.forName("org.bukkit.inventory.InventoryView").getMethod("getTopInventory");
            }
            return (Inventory) viewGetTopInventoryMethod.invoke(view);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Safely gets the top inventory currently open for a player (1.16.5 - 26.3).
     */
    public static Inventory getOpenTopInventory(Player player) {
        if (player == null) return null;
        try {
            if (playerGetOpenInventoryMethod == null) {
                playerGetOpenInventoryMethod = org.bukkit.entity.HumanEntity.class.getMethod("getOpenInventory");
            }
            Object view = playerGetOpenInventoryMethod.invoke(player);
            return getTopInventory(view);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Safely gets the cursor item from an InventoryView or event (1.16.5 - 26.3).
     */
    public static org.bukkit.inventory.ItemStack getViewCursor(Object view) {
        if (view == null) return null;
        try {
            if (viewGetCursorMethod == null) {
                viewGetCursorMethod = Class.forName("org.bukkit.inventory.InventoryView").getMethod("getCursor");
            }
            return (org.bukkit.inventory.ItemStack) viewGetCursorMethod.invoke(view);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Safely sets the cursor item on an InventoryView or event (1.16.5 - 26.3).
     */
    public static void setViewCursor(org.bukkit.event.inventory.InventoryEvent event, org.bukkit.inventory.ItemStack item) {
        setViewCursor(getView(event), item);
    }

    public static void setViewCursor(Object view, org.bukkit.inventory.ItemStack item) {
        if (view == null) return;
        try {
            if (viewSetCursorMethod == null) {
                viewSetCursorMethod = Class.forName("org.bukkit.inventory.InventoryView").getMethod("setCursor", org.bukkit.inventory.ItemStack.class);
            }
            viewSetCursorMethod.invoke(view, item);
        } catch (Throwable ignored) {
        }
    }

    private static void ensureFoliaSchedulers() {
        if (foliaSchedulersChecked) return;
        synchronized (CompatibilityUtils.class) {
            if (foliaSchedulersChecked) return;
            try {
                if (com.fabian.xapi.scheduler.SchedulerUtil.isFolia()) {
                    Object server = Bukkit.getServer();
                    globalRegionScheduler = server.getClass().getMethod("getGlobalRegionScheduler").invoke(server);
                    if (globalRegionScheduler != null) {
                        Class<?> grsClass = globalRegionScheduler.getClass();
                        globalExecuteMethod = grsClass.getMethod("execute", org.bukkit.plugin.Plugin.class, Runnable.class);
                        globalRunDelayedMethod = grsClass.getMethod("runDelayed", org.bukkit.plugin.Plugin.class, java.util.function.Consumer.class, long.class);
                        globalRunAtFixedRateMethod = grsClass.getMethod("runAtFixedRate", org.bukkit.plugin.Plugin.class, java.util.function.Consumer.class, long.class, long.class);
                    }
                    entityGetSchedulerMethod = org.bukkit.entity.Entity.class.getMethod("getScheduler");
                    Class<?> entitySchedClass = Class.forName("io.papermc.paper.threadedregions.scheduler.EntityScheduler");
                    entityRunDelayedMethod = entitySchedClass.getMethod("runDelayed", org.bukkit.plugin.Plugin.class, java.util.function.Consumer.class, Runnable.class, long.class);
                }
            } catch (Throwable ignored) {
            }
            foliaSchedulersChecked = true;
        }
    }

    /**
     * Runs a task on the main thread (Bukkit/Paper) or GlobalRegionScheduler (Folia).
     */
    public static void runGlobalTask(org.bukkit.plugin.Plugin plugin, Runnable task) {
        if (plugin == null || task == null) return;
        if (com.fabian.xapi.scheduler.SchedulerUtil.isFolia()) {
            ensureFoliaSchedulers();
            if (globalRegionScheduler != null && globalExecuteMethod != null) {
                try {
                    globalExecuteMethod.invoke(globalRegionScheduler, plugin, task);
                    return;
                } catch (Throwable ignored) {
                }
            }
        }
        com.fabian.xapi.scheduler.SchedulerUtil.runTask(plugin, task);
    }

    /**
     * Runs a delayed global task safely on Bukkit/Paper and Folia (GlobalRegionScheduler).
     */
    public static Object runGlobalTaskLater(org.bukkit.plugin.Plugin plugin, Runnable task, long delayTicks) {
        if (plugin == null || task == null) return null;
        long safeDelay = Math.max(1L, delayTicks);
        if (com.fabian.xapi.scheduler.SchedulerUtil.isFolia()) {
            ensureFoliaSchedulers();
            if (globalRegionScheduler != null && globalRunDelayedMethod != null) {
                try {
                    java.util.function.Consumer<Object> consumer = scheduled -> task.run();
                    return globalRunDelayedMethod.invoke(globalRegionScheduler, plugin, consumer, safeDelay);
                } catch (Throwable ignored) {
                }
            }
        }
        return com.fabian.xapi.scheduler.SchedulerUtil.runTaskLater(plugin, task, safeDelay);
    }

    /**
     * Runs a repeating global timer task safely on Bukkit/Paper and Folia (GlobalRegionScheduler).
     */
    public static Object runGlobalTaskTimer(org.bukkit.plugin.Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        if (plugin == null || task == null) return null;
        long safeDelay = Math.max(1L, delayTicks);
        long safePeriod = Math.max(1L, periodTicks);
        if (com.fabian.xapi.scheduler.SchedulerUtil.isFolia()) {
            ensureFoliaSchedulers();
            if (globalRegionScheduler != null && globalRunAtFixedRateMethod != null) {
                try {
                    java.util.function.Consumer<Object> consumer = scheduled -> task.run();
                    return globalRunAtFixedRateMethod.invoke(globalRegionScheduler, plugin, consumer, safeDelay, safePeriod);
                } catch (Throwable ignored) {
                }
            }
        }
        return com.fabian.xapi.scheduler.SchedulerUtil.runTaskTimer(plugin, task, safeDelay, safePeriod);
    }

    /**
     * Runs a delayed task bound to a player's region/entity on Folia, or global/main scheduler if player is null.
     */
    public static Object runPlayerTaskLater(org.bukkit.plugin.Plugin plugin, Player player, Runnable task, long delayTicks) {
        if (plugin == null || task == null) return null;
        if (player == null) {
            return runGlobalTaskLater(plugin, task, delayTicks);
        }
        long safeDelay = Math.max(1L, delayTicks);
        if (com.fabian.xapi.scheduler.SchedulerUtil.isFolia()) {
            ensureFoliaSchedulers();
            if (entityGetSchedulerMethod != null && entityRunDelayedMethod != null) {
                try {
                    Object entityScheduler = entityGetSchedulerMethod.invoke(player);
                    java.util.function.Consumer<Object> consumer = scheduled -> task.run();
                    return entityRunDelayedMethod.invoke(entityScheduler, plugin, consumer, null, safeDelay);
                } catch (Throwable ignored) {
                }
            }
            return runGlobalTaskLater(plugin, task, safeDelay);
        }
        return com.fabian.xapi.scheduler.SchedulerUtil.runTaskLater(plugin, task, safeDelay);
    }

    /**
     * Cancels a task handle returned by SchedulerUtil or CompatibilityUtils.
     */
    public static void cancelTask(Object task) {
        if (task == null) return;
        try {
            com.fabian.xapi.scheduler.SchedulerUtil.cancelTask(task);
        } catch (Throwable ignored) {
        }
    }
}
