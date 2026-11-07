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
            ByteArrayDataOutput out = ByteStreams.newDataOutput();
            out.writeUTF("Connect");
            out.writeUTF(params.trim());
            DebugLogger.debug("Attempting to send player " + player.getName() + " to server (Velocity): " + params.trim());
            // C7 fix: Velocity's native plugin-messaging channel is "velocity:main",
            // not the legacy "BungeeCord" channel (Velocity only understands the
            // BungeeCord channel when its `velocity-bungee-compat` module is
            // installed). The "Connect" sub-channel and payload format are
            // identical to BungeeCord, so only the channel name changes here.
            //
            // TODO: XCommands.onEnable currently only registers the "BungeeCord"
            // outgoing channel (see XCommands.java ~line 94). For this action to
            // actually deliver messages to a Velocity proxy, the
            // "velocity:main" channel must also be registered there via:
            //   getServer().getMessenger().registerOutgoingPluginChannel(this, "velocity:main");
            player.sendPluginMessage(XCommands.getInstance(), "velocity:main", out.toByteArray());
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
