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
        com.fabian.xapi.utils.DebugLogger.unregister(owningPlugin);
        context = null;
    }

    private static com.fabian.xapi.utils.DebugLogger.Context ctx() {
        com.fabian.xapi.utils.DebugLogger.Context current = context;
        if (current == null) {
            current = com.fabian.xapi.utils.DebugLogger.forPlugin(null, "X-Commands");
            context = current;
        }
        return current;
    }

    public static void setDebug(boolean enabled) {
        ctx().setDebug(enabled);
    }

    public static void setDebugPlayer(UUID playerId) {
        ctx().setDebugPlayer(playerId);
    }

    public static UUID getDebugPlayer() {
        return ctx().getDebugPlayer();
    }

    public static boolean isDebugEnabled() {
        return ctx().isDebugEnabled();
    }

    public static boolean isConfigDebug() {
        return ctx().isConfigDebug();
    }

    public static void debug(String message) {
        ctx().debug(message);
    }

    public static void debug(String category, String message) {
        ctx().debug(category, message);
    }

    public static void debug(String category, String message, Throwable throwable) {
        ctx().debug(category, message, throwable);
    }
}
