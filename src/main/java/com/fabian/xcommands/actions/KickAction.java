package com.fabian.xcommands.actions;

import com.fabian.xcommands.utils.CompatibilityUtils;
import com.fabian.xcommands.utils.PlaceholderUtils;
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

        String reason = PlaceholderUtils.process(params, player);
        CompatibilityUtils.kickPlayer(player, reason);
    }

    @Override
    public String getTag() {
        return "KICK";
    }
}
