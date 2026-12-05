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
        if (params == null || params.trim().isEmpty()) return;

        String trimmed = params.trim();
        try {
            Particle particle;
            int count = 1;
            double offsetX = 0;
            double offsetY = 0;
            double offsetZ = 0;

            if (trimmed.contains(";")) {
                // GUI / semicolon format: type;count;offsetX;offsetY;offsetZ
                String[] args = trimmed.split(";");
                particle = Particle.valueOf(args[0].trim().toUpperCase());
                if (args.length > 1 && !args[1].trim().isEmpty()) {
                    count = Integer.parseInt(args[1].trim());
                }
                if (args.length > 2 && !args[2].trim().isEmpty()) {
                    offsetX = Double.parseDouble(args[2].trim());
                }
                if (args.length > 3 && !args[3].trim().isEmpty()) {
                    offsetY = Double.parseDouble(args[3].trim());
                }
                if (args.length > 4 && !args[4].trim().isEmpty()) {
                    offsetZ = Double.parseDouble(args[4].trim());
                }
            } else {
                // Guide / space format: type offsetX offsetY offsetZ count (or: type count / type)
                String[] args = trimmed.split("\\s+");
                particle = Particle.valueOf(args[0].trim().toUpperCase());
                if (args.length == 2) {
                    count = Integer.parseInt(args[1].trim());
                } else if (args.length >= 4) {
                    offsetX = Double.parseDouble(args[1].trim());
                    offsetY = Double.parseDouble(args[2].trim());
                    offsetZ = Double.parseDouble(args[3].trim());
                    if (args.length > 4) {
                        count = Integer.parseInt(args[4].trim());
                    }
                }
            }

            count = Math.max(1, Math.min(count, MAX_PARTICLE_COUNT));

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
