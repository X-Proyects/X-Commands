package com.fabian.xcommands.actions;

import com.fabian.xcommands.XCommands;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import java.util.Map;
import org.bukkit.inventory.ItemStack;

/**
 * Gives an item to the player
 * Format: [GIVE] material;amount
 */
public class GiveAction implements Action {

    @Override
    public void execute(Player player, Map<String, Object> context) {
        if (player == null) return;

        String params = (String) context.get("params");
        if (params == null) return;

        try {
            String[] parts = params.split(";");

            String materialName = parts[0].trim();
            int amount = parts.length > 1 ? (int) Math.round(Double.parseDouble(parts[1].trim())) : 1;
            if (amount <= 0) amount = 1;

            Material material = com.fabian.xapi.utils.InventoryUtil.matchMaterial(materialName);
            if (material == null) {
                XCommands.getInstance().logWarning("Invalid material in [GIVE] action: " + materialName);
                return;
            }

            com.fabian.xapi.utils.ItemBuilder builder = com.fabian.xapi.utils.InventoryUtil.builder(material).amount(amount);

            if (parts.length > 2) {
                String customName = parts[2].trim();
                if (!customName.isEmpty()) {
                    customName = com.fabian.xcommands.utils.PlaceholderUtils.replacePlaceholders(customName, player);
                    builder.name(customName);
                }
            }

            ItemStack item = builder.build();

            // Add to inventory and drop if full
            java.util.Map<Integer, ItemStack> remaining = player.getInventory().addItem(item);
            if (!remaining.isEmpty()) {
                remaining.values().forEach(remainingItem -> 
                    player.getWorld().dropItemNaturally(player.getLocation(), remainingItem)
                );
            }
        } catch (Exception e) {
            XCommands.getInstance().logError("Error executing [GIVE] action with params: " + params);
            e.printStackTrace();
        }
    }

    @Override
    public String getTag() {
        return "GIVE";
    }
}
