package com.fabian.xcommands.actions;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.DebugLogger;
import org.bukkit.entity.Player;
import java.util.Map;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Applies a potion effect to the player
 * Format: [EFFECT] effect;duration;level
 */
public class EffectAction implements Action {

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        if (params == null) return;

        try {
            String[] parts = params.split(";");

            String effectName = parts[0].toUpperCase().trim();
            int durationInput = parts.length > 1 ? Math.max(1, (int) Math.round(Double.parseDouble(parts[1].trim()))) : 100;
            long durationTicks = XCommands.getInstance().getConfigManager().isEffectDurationSeconds()
                    ? (long) durationInput * 20L
                    : durationInput;
            int duration = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, durationTicks));
            int level = parts.length > 2 ? Math.max(0, Math.min(255, (int) Math.round(Double.parseDouble(parts[2].trim())) - 1)) : 0;

            PotionEffectType effectType = null;
            org.bukkit.NamespacedKey key = org.bukkit.NamespacedKey.minecraft(effectName.toLowerCase());

            // 1. Try modern Registry (1.21.2+)
            try {
                @SuppressWarnings("unchecked")
                org.bukkit.Registry<PotionEffectType> registry = (org.bukkit.Registry<PotionEffectType>) org.bukkit.Registry.class.getField("EFFECT").get(null);
                effectType = registry.get(key);
            } catch (Exception e) { DebugLogger.debug("Effect registry lookup failed: " + e.getMessage()); }

            // 2. Try legacy Registry (1.18.2 - 1.21.1)
            if (effectType == null) {
                try {
                    effectType = org.bukkit.Registry.POTION_EFFECT_TYPE.get(key);
                } catch (Exception e) { DebugLogger.debug("Effect registry lookup failed: " + e.getMessage()); }
            }

            // 3. Last resort fallback (legacy method, may be removed in future versions)
            if (effectType == null) {
                try {
                    effectType = PotionEffectType.getByName(effectName);
                } catch (Exception e) { /* legacy lookup not available */ }
            }

            if (effectType == null) {
                XCommands.getInstance().logWarning("Unknown effect type: " + effectName);
                return;
            }

            player.addPotionEffect(new PotionEffect(effectType, duration, level));
        } catch (Exception e) {
            XCommands.getInstance().logWarning("Invalid parameters for action [EFFECT]: " + params);
        }
    }

    @Override
    public String getTag() {
        return "EFFECT";
    }
}
