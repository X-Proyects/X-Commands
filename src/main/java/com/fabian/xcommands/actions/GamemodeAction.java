package com.fabian.xcommands.actions;

import com.fabian.xcommands.XCommands;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.Map;

/**
 * Changes a player's gamemode.
 * Format: [GAMEMODE] <survival|creative|adventure|spectator|0|1|2|3|s|c|a|sp> [player]
 */
public class GamemodeAction implements Action {

    @Override
    public void execute(Player player, Map<String, Object> context) {
        String params = (String) context.get("params");
        if (params == null || params.trim().isEmpty()) {
            XCommands.getInstance().logWarning("[GAMEMODE] Missing gamemode parameter.");
            return;
        }

        String[] parts = params.trim().split("[;\\s]+");
        GameMode mode = parseGameMode(parts[0]);
        if (mode == null) {
            XCommands.getInstance().logWarning("[GAMEMODE] Invalid gamemode: " + parts[0]);
            return;
        }

        Player target = player;
        if (parts.length >= 2 && !parts[1].equalsIgnoreCase("self") && !parts[1].equalsIgnoreCase("none")) {
            target = Bukkit.getPlayerExact(parts[1]);
            if (target == null) {
                target = Bukkit.getPlayer(parts[1]);
            }
        }

        if (target == null) {
            return;
        }

        target.setGameMode(mode);
    }

    private GameMode parseGameMode(String raw) {
        String val = raw.trim().toLowerCase();
        switch (val) {
            case "0":
            case "s":
            case "survival":
                return GameMode.SURVIVAL;
            case "1":
            case "c":
            case "creative":
                return GameMode.CREATIVE;
            case "2":
            case "a":
            case "adventure":
                return GameMode.ADVENTURE;
            case "3":
            case "sp":
            case "spectator":
                return GameMode.SPECTATOR;
            default:
                return null;
        }
    }

    @Override
    public String getTag() {
        return "GAMEMODE";
    }
}
