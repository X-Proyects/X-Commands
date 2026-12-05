package com.fabian.xcommands.actions;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.DebugLogger;
import com.fabian.xapi.scheduler.SchedulerUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import java.util.Map;

/**
 * Teleports the player to a location
 * Format: [TELEPORT] world;x;y;z;yaw;pitch
 */
public class TeleportAction implements Action {

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        if (params == null) return;

        try {
            String[] parts = params.split(";");
            if (parts.length < 4) return;

            String worldName = parts[0].trim();
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                XCommands.getInstance().logWarning("Unknown world in [TELEPORT] action: " + worldName);
                return;
            }

            double x = Double.parseDouble(parts[1].trim());
            double y = Double.parseDouble(parts[2].trim());
            double z = Double.parseDouble(parts[3].trim());
            float yaw = parts.length > 4 && !parts[4].trim().isEmpty() ? Float.parseFloat(parts[4].trim()) : 0;
            float pitch = parts.length > 5 && !parts[5].trim().isEmpty() ? Float.parseFloat(parts[5].trim()) : 0;

            Location loc = new Location(world, x, y, z, yaw, pitch);
            
            // Safe asynchronous teleport for Folia and better performance
            DebugLogger.debug("[TELEPORT] " + (player != null ? player.getName() : "null") + " -> " + world.getName() + " " + x + "," + y + "," + z);
            SchedulerUtil.teleportAsync(player, loc);
        } catch (Exception e) {
            XCommands.getInstance().logWarning("Invalid parameters for action [TELEPORT]: " + params);
        }
    }

    @Override
    public String getTag() {
        return "TELEPORT";
    }
}
