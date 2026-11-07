package com.fabian.xcommands.actions;

import com.fabian.xcommands.XCommands;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import java.util.Map;

/**
 * Spawns particles around the player
 * Format: [PARTICLE] type;count;offsetX;offsetY;offsetZ
 * The count, offsetX, offsetY, offsetZ segments are optional (default count=1, offsets=0).
 * The ;-delimited form matches what ParticleMenu writes ("[PARTICLE] FLAME;10").
 */
public class ParticleAction implements Action {

    private static final int MAX_PARTICLE_COUNT = 1000;

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        if (params == null) return;

        // C3 fix: ParticleMenu (and the InventoryListener chat-input path) write
        // the action as "[PARTICLE] type;amount" using the standard ';'
        // delimiter used across the rest of the action system. Parse on ';'
        // (not ' ') so the GUI-built action string no longer throws
        // IllegalArgumentException inside Particle.valueOf("FLAME;10").
        String[] args = params.split(";");
        if (args.length < 1) return;

        try {
            Particle particle = Particle.valueOf(args[0].trim().toUpperCase());
            int count = args.length > 1 ? Integer.parseInt(args[1].trim()) : 1;
            count = Math.min(count, MAX_PARTICLE_COUNT);
            double offsetX = args.length > 2 ? Double.parseDouble(args[2].trim()) : 0;
            double offsetY = args.length > 3 ? Double.parseDouble(args[3].trim()) : 0;
            double offsetZ = args.length > 4 ? Double.parseDouble(args[4].trim()) : 0;

            // Validate offsets against NaN and Infinity
            if (Double.isNaN(offsetX) || Double.isInfinite(offsetX)) offsetX = 0;
            if (Double.isNaN(offsetY) || Double.isInfinite(offsetY)) offsetY = 0;
            if (Double.isNaN(offsetZ) || Double.isInfinite(offsetZ)) offsetZ = 0;

            player.getWorld().spawnParticle(particle, player.getLocation(), count, offsetX, offsetY, offsetZ, 0.1);
        } catch (Exception e) {
            XCommands.getInstance().logWarning("Invalid parameters for action [PARTICLE]: " + params);
        }
    }

    @Override
    public String getTag() {
        return "PARTICLE";
    }
}
