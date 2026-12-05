package com.fabian.xcommands.actions;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.DebugLogger;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import org.bukkit.entity.Player;
import java.util.Map;

/**
 * Sends a player to another server (Velocity/Bungee)
 * Format: [VELOCITY] server
 */
public class VelocityAction implements Action {

    @Override
    public void execute(Player player, Map<String, Object> context) {
        String params = (String) context.get("params");
        if (player == null || params == null || params.isEmpty()) return;

        try {
            String server = params.trim();
            ByteArrayDataOutput out = ByteStreams.newDataOutput();
            out.writeUTF("Connect");
            out.writeUTF(server);
            byte[] payload = out.toByteArray();

            XCommands plugin = XCommands.getInstance();
            DebugLogger.debug("Attempting to send player " + player.getName() + " to server (Velocity): " + server);

            if (plugin.getServer().getMessenger().isOutgoingChannelRegistered(plugin, "velocity:main")) {
                try {
                    player.sendPluginMessage(plugin, "velocity:main", payload);
                    return;
                } catch (Exception ex) {
                    DebugLogger.debug("velocity:main send failed, falling back to BungeeCord: " + ex.getMessage());
                }
            }

            if (plugin.getServer().getMessenger().isOutgoingChannelRegistered(plugin, "BungeeCord")) {
                player.sendPluginMessage(plugin, "BungeeCord", payload);
            } else {
                plugin.logWarning("Failed to send player to Velocity server '" + server + "': neither velocity:main nor BungeeCord channel is registered.");
            }
        } catch (Exception e) {
            XCommands.getInstance().logError("Failed to send player to velocity server: " + params);
            e.printStackTrace();
        }
    }

    @Override
    public String getTag() {
        return "VELOCITY";
    }
}
