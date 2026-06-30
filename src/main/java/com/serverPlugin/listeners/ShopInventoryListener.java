package com.serverPlugin.listeners;

import com.serverPlugin.ServerPlugin;
import com.serverPlugin.managers.KitManager;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class ShopInventoryListener implements Listener {

    private final ServerPlugin plugin;

    public ShopInventoryListener(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        String title = event.getView().getTitle();

        // Kit Shop
        if (title.contains("Kit Shop")) {
            event.setCancelled(true);
            if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

            ItemStack clicked = event.getCurrentItem();
            ItemMeta meta = clicked.getItemMeta();
            if (meta == null || !meta.hasLore()) return;

            // Extract kit ID from lore
            List<String> lore = meta.getLore();
            String kitId = null;
            for (String line : lore) {
                if (line.contains("Kit ID: ")) {
                    kitId = ChatColor.stripColor(line).replace("Kit ID: ", "").trim();
                    break;
                }
            }

            if (kitId != null) {
                plugin.getKitManager().purchaseAndGiveKit(player, kitId);
                player.closeInventory();
            }
            return;
        }

        // Sell Shop
        if (title.contains("Sell Shop")) {
            event.setCancelled(true);
            if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

            ItemStack clicked = event.getCurrentItem();
            int slot = event.getSlot();

            // Sell All button (slot 49)
            if (slot == 49 || (clicked.getItemMeta() != null && clicked.getItemMeta().getDisplayName().contains("SELL ALL"))) {
                double earned = plugin.getShopManager().sellAll(player);
                if (earned > 0) {
                    player.closeInventory();
                }
                return;
            }

            // Navigation arrows
            if (clicked.getType() == Material.ARROW) {
                ItemMeta meta = clicked.getItemMeta();
                if (meta != null) {
                    String name = ChatColor.stripColor(meta.getDisplayName());
                    int currentPage = getCurrentPage(title);
                    int totalPages = (int) Math.ceil(plugin.getShopManager().getSellPrices().size() / 45.0);

                    if (name.contains("Next")) {
                        player.closeInventory();
                        plugin.getShopManager().openSellMenuPage(player, currentPage + 1, totalPages);
                    } else if (name.contains("Previous")) {
                        player.closeInventory();
                        plugin.getShopManager().openSellMenuPage(player, currentPage - 1, totalPages);
                    }
                }
                return;
            }

            // Item sell
            Material mat = clicked.getType();
            if (event.isLeftClick()) {
                plugin.getShopManager().sellItem(player, mat, 1);
            } else if (event.isRightClick()) {
                // Sell all of this type
                plugin.getShopManager().sellItem(player, mat, Integer.MAX_VALUE);
            }
        }
    }

    private int getCurrentPage(String title) {
        try {
            String[] parts = title.split("Page ");
            if (parts.length > 1) {
                String[] pages = parts[1].split("/");
                return Integer.parseInt(pages[0].trim());
            }
        } catch (Exception ignored) {}
        return 1;
    }
}
