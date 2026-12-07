package com.fabian.xcommands.actions;

import com.fabian.xcommands.XCommands;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Spawns particles around the player
 * Format: [PARTICLE] type;count;offsetX;offsetY;offsetZ
 * Also supports space format: [PARTICLE] type offsetX offsetY offsetZ count
 */
public class ParticleAction implements Action {

    private static final int MAX_PARTICLE_COUNT = 1000;
    private static final Map<String, String> LEGACY_PARTICLE_MAP = new HashMap<>();
    private static final Map<String, String> MODERN_TO_LEGACY_MAP = new HashMap<>();

    static {
        // Legacy pre-1.20.5 -> modern 1.20.5+ Particle enum names
        LEGACY_PARTICLE_MAP.put("EXPLOSION_NORMAL", "POOF");
        LEGACY_PARTICLE_MAP.put("EXPLOSION_LARGE", "EXPLOSION");
        LEGACY_PARTICLE_MAP.put("EXPLOSION_HUGE", "EXPLOSION_EMITTER");
        LEGACY_PARTICLE_MAP.put("FIREWORKS_SPARK", "FIREWORK");
        LEGACY_PARTICLE_MAP.put("WATER_BUBBLE", "BUBBLE");
        LEGACY_PARTICLE_MAP.put("WATER_SPLASH", "SPLASH");
        LEGACY_PARTICLE_MAP.put("WATER_WAKE", "FISHING");
        LEGACY_PARTICLE_MAP.put("SUSPENDED", "UNDERWATER");
        LEGACY_PARTICLE_MAP.put("SUSPENDED_DEPTH", "UNDERWATER");
        LEGACY_PARTICLE_MAP.put("CRIT_MAGIC", "ENCHANTED_HIT");
        LEGACY_PARTICLE_MAP.put("SMOKE_NORMAL", "SMOKE");
        LEGACY_PARTICLE_MAP.put("SMOKE_LARGE", "LARGE_SMOKE");
        LEGACY_PARTICLE_MAP.put("SPELL", "EFFECT");
        LEGACY_PARTICLE_MAP.put("SPELL_INSTANT", "INSTANT_EFFECT");
        LEGACY_PARTICLE_MAP.put("SPELL_MOB", "ENTITY_EFFECT");
        LEGACY_PARTICLE_MAP.put("SPELL_MOB_AMBIENT", "ENTITY_EFFECT");
        LEGACY_PARTICLE_MAP.put("SPELL_WITCH", "WITCH");
        LEGACY_PARTICLE_MAP.put("DRIP_WATER", "DRIPPING_WATER");
        LEGACY_PARTICLE_MAP.put("DRIP_LAVA", "DRIPPING_LAVA");
        LEGACY_PARTICLE_MAP.put("VILLAGER_ANGRY", "ANGRY_VILLAGER");
        LEGACY_PARTICLE_MAP.put("VILLAGER_HAPPY", "HAPPY_VILLAGER");
        LEGACY_PARTICLE_MAP.put("TOWN_AURA", "MYCELIUM");
        LEGACY_PARTICLE_MAP.put("ENCHANTMENT_TABLE", "ENCHANT");
        LEGACY_PARTICLE_MAP.put("REDSTONE", "DUST");
        LEGACY_PARTICLE_MAP.put("SNOWBALL", "ITEM_SNOWBALL");
        LEGACY_PARTICLE_MAP.put("SNOW_SHOVEL", "ITEM_SNOWBALL");
        LEGACY_PARTICLE_MAP.put("SLIME", "ITEM_SLIME");
        LEGACY_PARTICLE_MAP.put("ITEM_CRACK", "ITEM");
        LEGACY_PARTICLE_MAP.put("BLOCK_CRACK", "BLOCK");
        LEGACY_PARTICLE_MAP.put("BLOCK_DUST", "BLOCK");
        LEGACY_PARTICLE_MAP.put("WATER_DROP", "RAIN");
        LEGACY_PARTICLE_MAP.put("MOB_APPEARANCE", "ELDER_GUARDIAN");
        LEGACY_PARTICLE_MAP.put("TOTEM", "TOTEM_OF_UNDYING");

        for (Map.Entry<String, String> entry : LEGACY_PARTICLE_MAP.entrySet()) {
            if (!MODERN_TO_LEGACY_MAP.containsKey(entry.getValue())) {
                MODERN_TO_LEGACY_MAP.put(entry.getValue(), entry.getKey());
            }
        }
    }

    private static volatile java.lang.reflect.Method particleValueOfMethod;
    private static volatile boolean particleValueOfChecked = false;

    public static Particle resolveParticle(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        String key = name.trim().toUpperCase(Locale.ROOT).replace(" ", "_").replace(".", "_");
        if (key.contains(":")) {
            key = key.substring(key.indexOf(':') + 1);
        }

        Particle direct = resolveSingleParticle(key);
        if (direct != null) {
            return direct;
        }

        String mapped = LEGACY_PARTICLE_MAP.get(key);
        if (mapped != null) {
            Particle mappedParticle = resolveSingleParticle(mapped);
            if (mappedParticle != null) {
                return mappedParticle;
            }
        }

        String reverseMapped = MODERN_TO_LEGACY_MAP.get(key);
        if (reverseMapped != null) {
            Particle legacyParticle = resolveSingleParticle(reverseMapped);
            if (legacyParticle != null) {
                return legacyParticle;
            }
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    private static Particle resolveSingleParticle(String enumName) {
        // 1. Registry.PARTICLE_TYPE (1.20.5 - 26.3+)
        try {
            org.bukkit.Registry<Particle> registry = (org.bukkit.Registry<Particle>) org.bukkit.Registry.class.getField("PARTICLE_TYPE").get(null);
            org.bukkit.NamespacedKey nsKey = org.bukkit.NamespacedKey.minecraft(enumName.toLowerCase(Locale.ROOT));
            Particle p = registry.get(nsKey);
            if (p != null) {
                return p;
            }
        } catch (Throwable ignored) {
        }

        // 2. Static constant field on org.bukkit.Particle
        try {
            java.lang.reflect.Field field = Particle.class.getField(enumName);
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) && Particle.class.isAssignableFrom(field.getType())) {
                Object val = field.get(null);
                if (val instanceof Particle) {
                    return (Particle) val;
                }
            }
        } catch (Throwable ignored) {
        }

        // 3. Reflective Enum.valueOf fallback (safe on enum & interface builds)
        if (!particleValueOfChecked) {
            particleValueOfChecked = true;
            if (Particle.class.isEnum()) {
                try {
                    particleValueOfMethod = Particle.class.getMethod("valueOf", String.class);
                } catch (Throwable ignored) {
                    particleValueOfMethod = null;
                }
            }
        }
        if (particleValueOfMethod != null) {
            try {
                Object val = particleValueOfMethod.invoke(null, enumName);
                if (val instanceof Particle) {
                    return (Particle) val;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        if (params == null || params.trim().isEmpty()) return;

        String trimmed = params.trim();
        try {
            Particle particle;
            int count = 10;
            double offsetX = 0;
            double offsetY = 0;
            double offsetZ = 0;

            if (trimmed.contains(";")) {
                String[] args = trimmed.split(";");
                particle = resolveParticle(args[0]);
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
                particle = resolveParticle(args[0]);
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

            if (particle == null) {
                XCommands.getInstance().logWarning("Unknown particle type in [PARTICLE]: " + params);
                return;
            }

            count = Math.max(1, Math.min(count, MAX_PARTICLE_COUNT));

            if (Double.isNaN(offsetX) || Double.isInfinite(offsetX)) offsetX = 0;
            if (Double.isNaN(offsetY) || Double.isInfinite(offsetY)) offsetY = 0;
            if (Double.isNaN(offsetZ) || Double.isInfinite(offsetZ)) offsetZ = 0;

            // Spawn around torso height so particles are clearly visible above ground blocks
            Location spawnLoc = player.getLocation().add(0, 1.0, 0);
            Class<?> dataType = particle.getDataType();

            if (dataType == Void.class) {
                player.getWorld().spawnParticle(particle, spawnLoc, count, offsetX, offsetY, offsetZ, 0.02);
            } else {
                Object defaultData = getDefaultData(dataType);
                if (defaultData != null) {
                    player.getWorld().spawnParticle(particle, spawnLoc, count, offsetX, offsetY, offsetZ, 0.02, defaultData);
                } else {
                    player.getWorld().spawnParticle(particle, spawnLoc, count, offsetX, offsetY, offsetZ, 0.02);
                }
            }
        } catch (Exception e) {
            XCommands.getInstance().logWarning("Invalid parameters for action [PARTICLE]: " + params);
        }
    }

    private Object getDefaultData(Class<?> dataType) {
        if (dataType == Particle.DustOptions.class) {
            return new Particle.DustOptions(Color.RED, 1.0f);
        }
        if (dataType == Color.class) {
            return Color.WHITE;
        }
        if (dataType == BlockData.class) {
            return Material.STONE.createBlockData();
        }
        if (dataType == ItemStack.class) {
            return new ItemStack(Material.STONE);
        }
        if (dataType == Float.class) {
            return 0.0f;
        }
        if (dataType == Integer.class) {
            return 0;
        }
        if ("org.bukkit.Particle$DustTransition".equals(dataType.getName())) {
            try {
                return dataType.getConstructor(Color.class, Color.class, float.class)
                        .newInstance(Color.RED, Color.BLUE, 1.0f);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private int parseFlexibleInt(String raw) {
        return (int) Math.round(Double.parseDouble(raw.replace(",", ".")));
    }

    @Override
    public String getTag() {
        return "PARTICLE";
    }
}
