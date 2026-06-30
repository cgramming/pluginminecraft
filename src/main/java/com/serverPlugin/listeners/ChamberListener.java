package com.serverPlugin.listeners;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.UUID;

public class ChamberListener implements Listener {

    private final ServerPlugin plugin;

    public ChamberListener(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (!plugin.getPenaltyManager().isInChamber(uuid)) return;

        // Remind player they need to pay
        // The bedrock walls already block movement, but we can add periodic reminders
        // This event fires constantly so we only send message occasionally
        if (Math.random() < 0.001) { // Very low chance per move = rare reminder
            double cost = plugin.getPenaltyManager().getEscapeCost();
            player.sendMessage(ChatColor.RED + "You are imprisoned! Type /escape to pay "
                    + plugin.getEconomyManager().formatMoney(cost) + " and leave.");
        }
    }
}
