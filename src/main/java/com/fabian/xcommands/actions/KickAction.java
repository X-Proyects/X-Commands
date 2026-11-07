package com.fabian.xcommands.actions;

import com.fabian.xcommands.utils.PlaceholderUtils;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import java.util.Map;

/**
 * Kicks the player from the server
 * Format: [KICK] reason
 */
public class KickAction implements Action {

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        if (params == null) return;

        // C6 fix: PlaceholderUtils.process already translates color codes to §,
        // so `reason` is ready to be fed into LegacyComponentSerializer. The
        // previous code called ColorUtils.stripColor(reason) AFTER translation,
        // which removes ALL color codes (via PlainTextComponentSerializer) and
        // makes the kick message show as plain text. Drop the stripColor call
        // (and the redundant re-translate, which was a no-op) so the admin's
        // configured &c/&e color codes are preserved on the kick screen.
        String reason = PlaceholderUtils.process(params, player);
        player.kick(LegacyComponentSerializer.legacySection().deserialize(reason));
    }

    @Override
    public String getTag() {
        return "KICK";
    }
}
