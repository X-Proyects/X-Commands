package com.fabian.xcommands.actions;

import org.bukkit.entity.Player;
import java.util.Map;

/**
 * Feeds the player to full food level
 * Format: [FEED]
 */
public class FeedAction implements Action {

    private static final int MAX_FOOD_LEVEL = 20;

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        Double amount = null;

        if (params != null && !params.trim().isEmpty()) {
            try {
                amount = Double.parseDouble(params.trim());
                if (Double.isNaN(amount) || Double.isInfinite(amount)) {
                    amount = null;
                }
            } catch (NumberFormatException ignored) {
            }
        }

        if (amount != null && amount > 0) {
            int addFood = Math.max(1, (int) Math.round(amount));
            player.setFoodLevel(Math.min(MAX_FOOD_LEVEL, player.getFoodLevel() + addFood));
        } else {
            player.setFoodLevel(MAX_FOOD_LEVEL);
            player.setSaturation(20.0f);
        }
    }

    @Override
    public String getTag() {
        return "FEED";
    }
}
