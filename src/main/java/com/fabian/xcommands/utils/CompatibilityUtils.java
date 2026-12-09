package com.fabian.xcommands.utils;

import com.fabian.xapi.colors.TextUtil;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.InventoryUtil;
import com.fabian.xapi.utils.PlayerUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Facade delegating cross-version Spigot/Paper/Folia compatibility
 * (inventories, ItemMeta, messaging, titles, action bars, kicks, and schedulers)
 * to X-API's {@link InventoryUtil}, {@link PlayerUtil}, {@link TextUtil}, and {@link SchedulerUtil}.
 */
@SuppressWarnings({"deprecation"})
public class CompatibilityUtils {

    private static volatile Boolean isPaper = null;
    private static volatile Method eventGetViewMethod = null;
    private static volatile Method viewGetTopInventoryMethod = null;
    private static volatile Method viewGetCursorMethod = null;
    private static volatile Method viewSetCursorMethod = null;

    public static boolean isPaper() {
        if (isPaper == null) {
            try {
                Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
                isPaper = true;
                return true;
            } catch (ClassNotFoundException ignored) {
            }
            try {
                Class.forName("io.papermc.paper.plugin.configuration.PluginMeta");
                isPaper = true;
            } catch (ClassNotFoundException e) {
                isPaper = false;
            }
        }
        return isPaper;
    }

    public static Inventory createInventory(InventoryHolder holder, int size, String title) {
        return InventoryUtil.createInventory(holder, size, title);
    }

    public static void sendActionBar(Player player, String message) {
        PlayerUtil.sendActionBar(player, message);
    }

    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        PlayerUtil.sendTitle(player, title, subtitle, fadeIn, stay, fadeOut);
    }

    public static void setDisplayName(ItemMeta meta, String name) {
        InventoryUtil.setDisplayName(meta, name);
    }

    public static void setLore(ItemMeta meta, List<String> lore) {
        InventoryUtil.setLore(meta, lore);
    }

    public static String getDisplayName(ItemMeta meta) {
        return InventoryUtil.getDisplayName(meta);
    }

    public static void sendMessage(CommandSender sender, String message) {
        TextUtil.sendMessage(sender, message);
    }

    public static void broadcast(String message) {
        TextUtil.broadcast(message);
    }

    public static String getPlayerDisplayName(Player player) {
        return PlayerUtil.getDisplayName(player);
    }

    public static String getVersion(Plugin plugin) {
        if (isPaper()) {
            try {
                Method getPluginMeta = plugin.getClass().getMethod("getPluginMeta");
                Object meta = getPluginMeta.invoke(plugin);
                return (String) meta.getClass().getMethod("getVersion").invoke(meta);
            } catch (Exception ignored) {
            }
        }
        return plugin.getDescription().getVersion();
    }

    public static void kickPlayer(Player player, String reason) {
        PlayerUtil.kickPlayer(player, reason);
    }

    public static Object getView(InventoryEvent event) {
        if (event == null) return null;
        try {
            if (eventGetViewMethod == null) {
                eventGetViewMethod = InventoryEvent.class.getMethod("getView");
            }
            return eventGetViewMethod.invoke(event);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Inventory getTopInventory(InventoryEvent event) {
        return InventoryUtil.getTopInventory(event);
    }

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

    public static Inventory getOpenTopInventory(Player player) {
        return InventoryUtil.getOpenTopInventory(player);
    }

    public static ItemStack getViewCursor(Object view) {
        if (view == null) return null;
        try {
            if (viewGetCursorMethod == null) {
                viewGetCursorMethod = Class.forName("org.bukkit.inventory.InventoryView").getMethod("getCursor");
            }
            return (ItemStack) viewGetCursorMethod.invoke(view);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void setViewCursor(InventoryEvent event, ItemStack item) {
        InventoryUtil.setViewCursor(event, item);
    }

    public static void setViewCursor(Object view, ItemStack item) {
        if (view == null) return;
        try {
            if (viewSetCursorMethod == null) {
                viewSetCursorMethod = Class.forName("org.bukkit.inventory.InventoryView").getMethod("setCursor", ItemStack.class);
            }
            viewSetCursorMethod.invoke(view, item);
        } catch (Throwable ignored) {
        }
    }

    public static void runGlobalTask(Plugin plugin, Runnable task) {
        if (plugin == null || task == null) return;
        SchedulerUtil.runTask(plugin, task);
    }

    public static Object runGlobalTaskLater(Plugin plugin, Runnable task, long delayTicks) {
        if (plugin == null || task == null) return null;
        return SchedulerUtil.runTaskLater(plugin, task, Math.max(1L, delayTicks));
    }

    public static Object runGlobalTaskTimer(Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        if (plugin == null || task == null) return null;
        return SchedulerUtil.runTaskTimer(plugin, task, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    public static Object runPlayerTaskLater(Plugin plugin, Player player, Runnable task, long delayTicks) {
        if (plugin == null || task == null) return null;
        return SchedulerUtil.runEntityDelayed(plugin, player, task, Math.max(1L, delayTicks));
    }

    public static void cancelTask(Object task) {
        if (task == null) return;
        try {
            SchedulerUtil.cancelTask(task);
        } catch (Throwable ignored) {
        }
    }
}
