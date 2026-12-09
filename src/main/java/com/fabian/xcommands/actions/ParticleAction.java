package com.fabian.xcommands.actions;

import com.fabian.xapi.utils.ParticleUtil;
import com.fabian.xcommands.XCommands;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.Map;

/**
 * Spawns particles around the player using X-API's {@link ParticleUtil}.
 * Format: [PARTICLE] type;count;offsetX;offsetY;offsetZ
 * Also supports space format: [PARTICLE] type offsetX offsetY offsetZ count
 */
public class ParticleAction implements Action {

    private static final int MAX_PARTICLE_COUNT = 1000;

    public static Particle resolveParticle(String name) {
        return ParticleUtil.resolve(name);
    }

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        if (params == null || params.trim().isEmpty()) return;

        String trimmed = params.trim();
        try {
            String particleName;
            int count = 10;
            double offsetX = 0;
            double offsetY = 0;
            double offsetZ = 0;

            if (trimmed.contains(";")) {
                String[] args = trimmed.split(";");
                particleName = args[0];
                if (args.length > 1 && !args[1].trim().isEmpty()) {
                    count = parseFlexibleInt(args[1].trim());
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
                String[] args = trimmed.split("\\s+");
                particleName = args[0];
                if (args.length == 2) {
                    count = parseFlexibleInt(args[1].trim());
                } else if (args.length >= 4) {
                    offsetX = Double.parseDouble(args[1].trim());
                    offsetY = Double.parseDouble(args[2].trim());
                    offsetZ = Double.parseDouble(args[3].trim());
                    if (args.length > 4) {
                        count = parseFlexibleInt(args[4].trim());
                    }
                }
            }

            if (resolveParticle(particleName) == null) {
                XCommands.getInstance().logWarning("Unknown particle type in [PARTICLE]: " + params);
                return;
            }

            count = Math.max(1, Math.min(count, MAX_PARTICLE_COUNT));

            if (Double.isNaN(offsetX) || Double.isInfinite(offsetX)) offsetX = 0;
            if (Double.isNaN(offsetY) || Double.isInfinite(offsetY)) offsetY = 0;
            if (Double.isNaN(offsetZ) || Double.isInfinite(offsetZ)) offsetZ = 0;

            // Spawn around torso height so particles are clearly visible above ground blocks
            Location spawnLoc = player.getLocation().add(0, 1.0, 0);
            ParticleUtil.spawn(spawnLoc, particleName, count, offsetX, offsetY, offsetZ, 0.02);
        } catch (Exception e) {
            XCommands.getInstance().logWarning("Invalid parameters for action [PARTICLE]: " + params);
        }
    }

    private int parseFlexibleInt(String raw) {
        return (int) Math.round(Double.parseDouble(raw.replace(",", ".")));
    }

    @Override
    public String getTag() {
        return "PARTICLE";
    }
}
