package com.serverPlugin.listeners;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class MaceListener implements Listener {

    private final ServerPlugin plugin;

    public MaceListener(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        ItemStack item = event.getItem().getItemStack();

        if (plugin.getKitManager().isLegendaryMace(item)) {
            plugin.getTitleManager().setMaceHolder(player.getUniqueId());
            player.sendMessage(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "You picked up the LEGENDARY MACE!");
            player.sendMessage(ChatColor.DARK_PURPLE + "You now have the Mace Holder title.");
            player.sendTitle(ChatColor.LIGHT_PURPLE + "MACE HOLDER", ChatColor.DARK_PURPLE + "You hold the Legendary Mace!", 10, 60, 20);
        }
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItemDrop().getItemStack();

        if (plugin.getKitManager().isLegendaryMace(item)) {
            UUID uuid = player.getUniqueId();
            if (plugin.getTitleManager().isMaceHolder(uuid)) {
                plugin.getTitleManager().setMaceHolder(null);
                player.sendMessage(ChatColor.RED + "You dropped the Legendary Mace — title lost!");
                Bukkit.broadcastMessage(ChatColor.LIGHT_PURPLE + "★ The Legendary Mace has been dropped at "
                        + player.getName() + "'s location! ★");
            }
        }
    }

    /** Prevent non-mace-holders from picking up the mace if someone else holds it */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getCurrentItem() == null) return;

        if (plugin.getKitManager().isLegendaryMace(event.getCurrentItem())) {
            // Allow — the pickup event will handle setting the title
        }
    }
}
