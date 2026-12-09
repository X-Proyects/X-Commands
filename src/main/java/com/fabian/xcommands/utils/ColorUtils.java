package com.fabian.xcommands.utils;

import com.fabian.xapi.colors.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Facade delegating color translation, MiniMessage, hex, and PlaceholderAPI
 * formatting to X-API's {@link TextUtil}.
 */
public final class ColorUtils {

    private ColorUtils() {
    }

    public static String translateColors(String text) {
        return TextUtil.translateColors(text);
    }

    public static String translate(String input) {
        return TextUtil.translate(input);
    }

    public static List<String> translate(List<String> input) {
        return TextUtil.translate(input);
    }

    public static String stripColor(String input) {
        return TextUtil.stripColor(input);
    }

    public static Component format(Player player, String text) {
        return TextUtil.format(player, text);
    }

    public static String formatLegacy(Player player, String text) {
        return TextUtil.formatLegacy(player, text);
    }

    public static Component component(String input) {
        return TextUtil.component(input);
    }

    public static List<Component> component(List<String> input) {
        return TextUtil.component(input);
    }

    public static Component miniMessage(String input) {
        return TextUtil.component(input);
    }

    public static String convertLegacyAndHex(String text) {
        return TextUtil.convertLegacyAndHex(text);
    }

    public static String applyPapi(Player player, String text) {
        return TextUtil.applyPapi(player, text);
    }

    public static String toLegacyString(Component component) {
        return TextUtil.toLegacyString(component);
    }

    public static void sendComponent(CommandSender sender, Component component) {
        TextUtil.sendComponent(sender, component);
    }

    public static void sendComponent(CommandSender sender, String message) {
        TextUtil.send(sender, message);
    }

    public static void send(CommandSender sender, String message) {
        TextUtil.send(sender, message);
    }

    public static void broadcastLegacy(Player context, String text) {
        if (text == null || text.isEmpty()) return;
        String formatted = TextUtil.translateColors(text);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendMessage(formatted);
        }
        Bukkit.getConsoleSender().sendMessage(ChatColor.stripColor(formatted));
    }

    public static boolean isPAPIAvailable() {
        return TextUtil.isPapiAvailable();
    }

    public static boolean isPaperAdventureAvailable() {
        return TextUtil.isAdventureAvailable();
    }
}
