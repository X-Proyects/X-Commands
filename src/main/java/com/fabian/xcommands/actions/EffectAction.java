package com.fabian.xcommands.actions;

import com.fabian.xcommands.XCommands;
import com.fabian.xcommands.utils.DebugLogger;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Applies a potion effect to the player
 * Format: [EFFECT] effect;duration;level
 */
public class EffectAction implements Action {

    private static final Map<String, String> LEGACY_TO_MODERN = new HashMap<>();
    private static final Map<String, String> MODERN_TO_LEGACY = new HashMap<>();

    static {
        registerAlias("SLOW", "SLOWNESS");
        registerAlias("FAST_DIGGING", "HASTE");
        registerAlias("SLOW_DIGGING", "MINING_FATIGUE");
        registerAlias("INCREASE_DAMAGE", "STRENGTH");
        registerAlias("HEAL", "INSTANT_HEALTH");
        registerAlias("HARM", "INSTANT_DAMAGE");
        registerAlias("JUMP", "JUMP_BOOST");
        registerAlias("CONFUSION", "NAUSEA");
        registerAlias("DAMAGE_RESISTANCE", "RESISTANCE");
    }

    private static void registerAlias(String legacy, String modern) {
        LEGACY_TO_MODERN.put(legacy, modern);
        MODERN_TO_LEGACY.put(modern, legacy);
    }

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        if (params == null) return;

        try {
            String[] parts = params.split(";");

            String effectName = parts[0].toUpperCase(Locale.ROOT).trim().replace(" ", "_");
            if (effectName.contains(":")) {
                effectName = effectName.substring(effectName.indexOf(':') + 1);
            }
            int durationInput = parts.length > 1 ? Math.max(1, (int) Math.round(Double.parseDouble(parts[1].trim()))) : 100;
            long durationTicks = XCommands.getInstance().getConfigManager().isEffectDurationSeconds()
                    ? (long) durationInput * 20L
                    : durationInput;
            int duration = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, durationTicks));
            int level = parts.length > 2 ? Math.max(0, Math.min(255, (int) Math.round(Double.parseDouble(parts[2].trim())) - 1)) : 0;

            PotionEffectType effectType = resolveEffectType(effectName);
            if (effectType == null) {
                String mappedModern = LEGACY_TO_MODERN.get(effectName);
                if (mappedModern != null) {
                    effectType = resolveEffectType(mappedModern);
                }
            }
            if (effectType == null) {
                String mappedLegacy = MODERN_TO_LEGACY.get(effectName);
                if (mappedLegacy != null) {
                    effectType = resolveEffectType(mappedLegacy);
                }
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

    @SuppressWarnings({"unchecked", "deprecation"})
    private PotionEffectType resolveEffectType(String effectName) {
        NamespacedKey key = NamespacedKey.minecraft(effectName.toLowerCase(Locale.ROOT));

        // 1. Try modern Registry (1.21.2 - 26.3)
        try {
            Registry<PotionEffectType> registry = (Registry<PotionEffectType>) Registry.class.getField("EFFECT").get(null);
            PotionEffectType type = registry.get(key);
            if (type != null) return type;
        } catch (Throwable e) {
            DebugLogger.debug("Registry.EFFECT lookup skipped: " + e.getMessage());
        }

        // 2. Try Registry.POTION_EFFECT_TYPE (1.18 - 1.21.1) via reflection so 1.16.5/1.17.1 won't throw NoSuchFieldError
        try {
            Registry<PotionEffectType> registry = (Registry<PotionEffectType>) Registry.class.getField("POTION_EFFECT_TYPE").get(null);
            PotionEffectType type = registry.get(key);
            if (type != null) return type;
        } catch (Throwable e) {
            DebugLogger.debug("Registry.POTION_EFFECT_TYPE lookup skipped: " + e.getMessage());
        }

        // 3. Fallback for 1.16.5 - 1.17.1 and Bukkit names
        try {
            return PotionEffectType.getByName(effectName);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Override
    public String getTag() {
        return "EFFECT";
    }
}
