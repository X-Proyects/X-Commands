package com.fabian.xcommands.utils;

import com.fabian.xapi.utils.SoundUtil;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * Facade delegating cross-version sound resolution and playback to X-API's {@link SoundUtil}.
 */
public class SoundUtils {

    public static void playSound(Player player, String soundName, float volume, float pitch) {
        SoundUtil.play(player, soundName, volume, pitch);
    }

    public static void playSound(Location location, String soundName, float volume, float pitch) {
        SoundUtil.play(location, soundName, volume, pitch);
    }

    public static Sound resolveSound(String soundName) {
        return SoundUtil.resolve(soundName);
    }
}