package com.fabian.xcommands.utils;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * X-Proyects Unified Color System (canonical implementation).
 * <p>
 * Identical across every X-Proyects plugin — only the package changes.
 * Supports: legacy & codes, &#RRGGBB hex, Spigot &x hex, MiniMessage tags,
 * PlaceholderAPI (via reflection), and Paper Adventure detection.
 */
public final class ColorUtils {

    private static Object miniMessageInstance = null;
    private static Method miniDeserializeMethod = null;
    private static Object legacySerializerInstance = null;
    private static Method legacySerializeMethod = null;
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern SPIGOT_HEX_PATTERN = Pattern.compile("(?i)&x(&[A-Fa-f0-9]){6}");

    // PlaceholderAPI reflection
    private static boolean papiAvailable = false;
    private static Method setPlaceholdersMethod;

    // Paper Adventure detection
    private static boolean paperAdventureAvailable = false;

    static {
        try {
            Class<?> mmClass = Class.forName("net.kyori.adventure.text.minimessage.MiniMessage");
            Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
            Class<?> lcsClass = Class.forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer");

            miniMessageInstance = mmClass.getMethod("miniMessage").invoke(null);
            miniDeserializeMethod = mmClass.getMethod("deserialize", String.class);
            legacySerializerInstance = lcsClass.getMethod("legacySection").invoke(null);
            legacySerializeMethod = lcsClass.getMethod("serialize", componentClass);
        } catch (Throwable ignored) {
            miniMessageInstance = null;
            miniDeserializeMethod = null;
            legacySerializerInstance = null;
            legacySerializeMethod = null;
        }
        try {
            Class<?> papiClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            setPlaceholdersMethod = papiClass.getMethod("setPlaceholders", org.bukkit.OfflinePlayer.class, String.class);
            papiAvailable = true;
        } catch (Exception ignored) {
            papiAvailable = false;
        }
        try {
            Class.forName("io.papermc.paper.adventure.PaperAudiences");
            paperAdventureAvailable = true;
        } catch (Throwable e) {
            paperAdventureAvailable = false;
        }
    }

    private ColorUtils() {
        // Static utility class — no instances
    }

    // ──────────────────────────────────────────────────────
    //  CORE TRANSLATION
    // ──────────────────────────────────────────────────────

    /**
     * Translates color codes in text: legacy & codes, hex and MiniMessage tags.
     * Returns a legacy §-formatted string for maximum compatibility.
     */
    public static String translateColors(String text) {
        if (text == null || text.isEmpty()) return text;
        if (miniMessageInstance != null && miniDeserializeMethod != null
                && legacySerializerInstance != null && legacySerializeMethod != null) {
            String mini = convertLegacyAndHex(text);
            try {
                Object component = miniDeserializeMethod.invoke(miniMessageInstance, mini);
                if (component != null) {
                    return (String) legacySerializeMethod.invoke(legacySerializerInstance, component);
                }
            } catch (Throwable ignored) {
            }
        }
        return translateLegacyAndHexOnly(text);
    }

    private static String translateLegacyAndHexOnly(String text) {
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("&x");
            for (int i = 0; i < hex.length(); i++) {
                replacement.append('&').append(hex.charAt(i));
            }
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    /**
     * Alias of {@link #translateColors(String)} (kept for command-side call sites).
     */
    public static String translate(String input) {
        return translateColors(input);
    }

    /**
     * Translates every string in a list (lore, help lines, etc.).
     */
    public static List<String> translate(List<String> input) {
        if (input == null) return new ArrayList<>();
        List<String> out = new ArrayList<>(input.size());
        for (String s : input) out.add(translateColors(s));
        return out;
    }

    /**
     * Strips all § color codes from a string.
     */
    public static String stripColor(String input) {
        if (input == null) return null;
        return ChatColor.stripColor(input);
    }

    // ──────────────────────────────────────────────────────
    //  COMPONENT-BASED FORMATTING
    // ──────────────────────────────────────────────────────

    /**
     * Lazy holder so Adventure Component bytecode is only linked if Component APIs are invoked directly.
     */
    private static final class AdventureBridge {
        private static net.kyori.adventure.text.Component format(Player player, String text) {
            if (text == null || text.isEmpty()) return net.kyori.adventure.text.Component.empty();
            text = applyPapi(player, text);
            try {
                return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                        .deserialize(convertLegacyAndHex(text));
            } catch (Throwable ignored) {
                return net.kyori.adventure.text.Component.text(translateLegacyAndHexOnly(text));
            }
        }

        private static net.kyori.adventure.text.Component component(String input) {
            if (input == null || input.isEmpty()) return net.kyori.adventure.text.Component.empty();
            try {
                return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                        .deserialize(convertLegacyAndHex(input));
            } catch (Throwable ignored) {
                return net.kyori.adventure.text.Component.text(translateLegacyAndHexOnly(input));
            }
        }

        private static List<net.kyori.adventure.text.Component> componentList(List<String> input) {
            if (input == null) return new ArrayList<>();
            List<net.kyori.adventure.text.Component> out = new ArrayList<>(input.size());
            for (String s : input) out.add(component(s));
            return out;
        }

        private static String toLegacyString(net.kyori.adventure.text.Component component) {
            if (component == null) return "";
            try {
                return net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                        .legacySection().serialize(component);
            } catch (Throwable ignored) {
                return component.toString();
            }
        }

        private static void sendComponent(CommandSender sender, net.kyori.adventure.text.Component component) {
            if (sender == null || component == null) return;
            if (paperAdventureAvailable) {
                try {
                    Method sendMessageMethod = sender.getClass().getMethod("sendMessage", net.kyori.adventure.text.Component.class);
                    sendMessageMethod.invoke(sender, component);
                    return;
                } catch (Exception ignored) {
                }
            }
            if (sender instanceof Player) {
                sender.sendMessage(toLegacyString(component));
            } else {
                sender.sendMessage(ChatColor.stripColor(toLegacyString(component)));
            }
        }
    }

    /**
     * Formats text with PAPI placeholders and MiniMessage colors, returns Component.
     */
    public static net.kyori.adventure.text.Component format(Player player, String text) {
        return AdventureBridge.format(player, text);
    }

    /**
     * Legacy-friendly variant of {@link #format(Player, String)} returning a §-string.
     */
    public static String formatLegacy(Player player, String text) {
        if (text == null || text.isEmpty()) return "";
        return translateColors(applyPapi(player, text));
    }

    /**
     * Parses a MiniMessage string into a Component (without PAPI application).
     */
    public static net.kyori.adventure.text.Component component(String input) {
        return AdventureBridge.component(input);
    }

    /**
     * Parses a list of MiniMessage strings into Components.
     */
    public static List<net.kyori.adventure.text.Component> component(List<String> input) {
        return AdventureBridge.componentList(input);
    }

    /**
     * Alias of {@link #component(String)}.
     */
    public static net.kyori.adventure.text.Component miniMessage(String input) {
        return AdventureBridge.component(input);
    }

    // ──────────────────────────────────────────────────────
    //  CONVERSION HELPERS
    // ──────────────────────────────────────────────────────

    /**
     * Converts legacy &-codes and hex formats to MiniMessage tags.
     */
    public static String convertLegacyAndHex(String text) {
        if (text == null || text.isEmpty()) return text;

        // 1. Convert § to &
        text = text.replace('\u00a7', '&');

        // 2. Fix MiniMessage mixed with legacy: <color:&#hex> → <#hex>
        text = text.replaceAll("(?i)<color:&#([A-Fa-f0-9]{6})>", "<#$1>");

        // 3. Convert Spigot Hex (&x&R&R&G&G&B&B) to MiniMessage
        Matcher spigotMatcher = SPIGOT_HEX_PATTERN.matcher(text);
        StringBuffer spigotBuilder = new StringBuffer();
        while (spigotMatcher.find()) {
            String hex = spigotMatcher.group().replaceAll("[&xX]", "");
            spigotMatcher.appendReplacement(spigotBuilder, Matcher.quoteReplacement("<#" + hex + ">"));
        }
        spigotMatcher.appendTail(spigotBuilder);
        text = spigotBuilder.toString();

        // 4. Convert legacy hex (&#FF0000) to MiniMessage
        Matcher hexMatcher = HEX_PATTERN.matcher(text);
        StringBuffer builder = new StringBuffer();
        while (hexMatcher.find()) {
            hexMatcher.appendReplacement(builder, Matcher.quoteReplacement("<#" + hexMatcher.group(1) + ">"));
        }
        hexMatcher.appendTail(builder);
        text = builder.toString();

        // 5. Convert legacy & codes (including uppercase and &k) to MiniMessage tags
        Matcher legacyMatcher = Pattern.compile("(?i)&([0-9a-fk-or])").matcher(text);
        StringBuffer legacyBuilder = new StringBuffer();
        while (legacyMatcher.find()) {
            String tag = legacyCodeToMiniMessage(Character.toLowerCase(legacyMatcher.group(1).charAt(0)));
            legacyMatcher.appendReplacement(legacyBuilder, Matcher.quoteReplacement(tag));
        }
        legacyMatcher.appendTail(legacyBuilder);
        text = legacyBuilder.toString();

        // 6. HTML shorthands (case-insensitive)
        text = text.replaceAll("(?i)<(/?)b>", "<$1bold>")
                   .replaceAll("(?i)<(/?)i>", "<$1italic>")
                   .replaceAll("(?i)<(/?)u>", "<$1underlined>")
                   .replaceAll("(?i)<(/?)s>", "<$1strikethrough>");

        return text;
    }

    private static String legacyCodeToMiniMessage(char code) {
        switch (code) {
            case '0': return "<black>";
            case '1': return "<dark_blue>";
            case '2': return "<dark_green>";
            case '3': return "<dark_aqua>";
            case '4': return "<dark_red>";
            case '5': return "<dark_purple>";
            case '6': return "<gold>";
            case '7': return "<gray>";
            case '8': return "<dark_gray>";
            case '9': return "<blue>";
            case 'a': return "<green>";
            case 'b': return "<aqua>";
            case 'c': return "<red>";
            case 'd': return "<light_purple>";
            case 'e': return "<yellow>";
            case 'f': return "<white>";
            case 'k': return "<obfuscated>";
            case 'l': return "<bold>";
            case 'm': return "<strikethrough>";
            case 'n': return "<underlined>";
            case 'o': return "<italic>";
            case 'r': return "<reset>";
            default: return "&" + code;
        }
    }

    /**
     * Applies PlaceholderAPI if available.
     */
    public static String applyPapi(Player player, String text) {
        if (text == null || text.isEmpty()) return text;
        if (player != null && papiAvailable && setPlaceholdersMethod != null) {
            try {
                text = (String) setPlaceholdersMethod.invoke(null, player, text);
            } catch (Exception ignored) {}
        }
        return text;
    }

    /**
     * Converts a Component to a legacy §-formatted string.
     */
    public static String toLegacyString(net.kyori.adventure.text.Component component) {
        return AdventureBridge.toLegacyString(component);
    }

    // ──────────────────────────────────────────────────────
    //  SENDING
    // ──────────────────────────────────────────────────────

    /**
     * Sends a Component to a CommandSender.
     * On Paper: native Adventure. On Spigot: fallback to legacy string.
     */
    public static void sendComponent(CommandSender sender, net.kyori.adventure.text.Component component) {
        AdventureBridge.sendComponent(sender, component);
    }

    /**
     * Overload accepting a pre-formatted legacy string.
     */
    public static void sendComponent(CommandSender sender, String message) {
        if (sender == null || message == null || message.isEmpty()) return;
        if (sender instanceof Player) {
            sender.sendMessage(message);
        } else {
            sender.sendMessage(ChatColor.stripColor(message));
        }
    }

    /**
     * Sends a pre-formatted string to a CommandSender.
     * Strips § color codes for non-Player senders (console) to avoid
     * garbled characters on Windows CP437/CP850.
     */
    public static void send(CommandSender sender, String message) {
        if (sender == null || message == null || message.isEmpty()) return;
        if (sender instanceof Player) {
            sender.sendMessage(message);
        } else {
            sender.sendMessage(ChatColor.stripColor(message));
        }
    }

    /**
     * Broadcasts a legacy-formatted message to all online players + console.
     * The context player (may be null) receives it as-is as well.
     */
    public static void broadcastLegacy(Player context, String text) {
        if (text == null || text.isEmpty()) return;
        String formatted = translateColors(text);
        for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
            p.sendMessage(formatted);
        }
        org.bukkit.Bukkit.getConsoleSender().sendMessage(ChatColor.stripColor(formatted));
    }

    // ──────────────────────────────────────────────────────
    //  FEATURE DETECTION
    // ──────────────────────────────────────────────────────

    public static boolean isPAPIAvailable() { return papiAvailable; }
    public static boolean isPaperAdventureAvailable() { return paperAdventureAvailable; }
}
