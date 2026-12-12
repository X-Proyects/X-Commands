package com.fabian.xcommands.utils;

import com.fabian.xapi.XAPI;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

/**
 * Facade delegating X-Commands debug logging to X-API's isolated {@link com.fabian.xapi.utils.DebugLogger.Context}.
 */
public final class DebugLogger {

    private static volatile com.fabian.xapi.utils.DebugLogger.Context context;

    private DebugLogger() {
    }

    public static void init(Plugin owningPlugin, String name) {
        context = XAPI.createDebugLogger(owningPlugin, name);
    }

    public static void unregister(Plugin owningPlugin) {
        context = null;
        if (owningPlugin != null && isXApiEnabled()) {
            try {
                com.fabian.xapi.utils.DebugLogger.unregister(owningPlugin);
            } catch (NoClassDefFoundError | LinkageError ignored) {
                // X-API may already be disabled/unloaded during server shutdown
            }
        }
    }

    private static boolean isXApiEnabled() {
        try {
            Plugin xapi = org.bukkit.Bukkit.getPluginManager().getPlugin("X-API");
            return xapi != null && xapi.isEnabled();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static com.fabian.xapi.utils.DebugLogger.Context ctx() {
        com.fabian.xapi.utils.DebugLogger.Context current = context;
        if (current == null && isXApiEnabled()) {
            try {
                current = com.fabian.xapi.utils.DebugLogger.forPlugin(null, "X-Commands");
                context = current;
            } catch (NoClassDefFoundError | LinkageError ignored) {
                return null;
            }
        }
        return current;
    }

    public static void setDebug(boolean enabled) {
        com.fabian.xapi.utils.DebugLogger.Context c = ctx();
        if (c != null) c.setDebug(enabled);
    }

    public static void setDebugPlayer(UUID playerId) {
        com.fabian.xapi.utils.DebugLogger.Context c = ctx();
        if (c != null) c.setDebugPlayer(playerId);
    }

    public static UUID getDebugPlayer() {
        com.fabian.xapi.utils.DebugLogger.Context c = ctx();
        return c != null ? c.getDebugPlayer() : null;
    }

    public static boolean isDebugEnabled() {
        com.fabian.xapi.utils.DebugLogger.Context c = ctx();
        return c != null && c.isDebugEnabled();
    }

    public static boolean isConfigDebug() {
        com.fabian.xapi.utils.DebugLogger.Context c = ctx();
        return c != null && c.isConfigDebug();
    }

    public static void debug(String message) {
        com.fabian.xapi.utils.DebugLogger.Context c = ctx();
        if (c != null) c.debug(message);
    }

    public static void debug(String category, String message) {
        com.fabian.xapi.utils.DebugLogger.Context c = ctx();
        if (c != null) c.debug(category, message);
    }

    public static void debug(String category, String message, Throwable throwable) {
        com.fabian.xapi.utils.DebugLogger.Context c = ctx();
        if (c != null) c.debug(category, message, throwable);
    }
}
