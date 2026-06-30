package com.serverPlugin.listeners;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public class PlayerJoinListener implements Listener {

    private final ServerPlugin plugin;

    public PlayerJoinListener(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        // Init economy
        plugin.getEconomyManager().initPlayer(uuid);

        // Show sidebar immediately (delay 1 tick so the player fully loads first)
        new BukkitRunnable() {
            @Override
            public void run() {
                plugin.getSidebarManager().updateSidebar(player);
            }
        }.runTaskLater(plugin, 2L);

        // Give basic kit on first join
        if (!player.hasPlayedBefore()) {
            plugin.getKitManager().giveBasicKit(player);
            plugin.getMapManager().giveMapToPlayer(player);

            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "=========================================");
            player.sendMessage(ChatColor.YELLOW + "Welcome to the server!");
            player.sendMessage(ChatColor.WHITE + "You have received the Basic Kit.");
            player.sendMessage(ChatColor.WHITE + "You have been given a Tracker Map — all player locations are shown.");
            player.sendMessage(ChatColor.WHITE + "Starting balance: " + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(plugin.getEconomyManager().getBalance(uuid)));
            player.sendMessage("");
            player.sendMessage(ChatColor.YELLOW + "Key commands:");
            player.sendMessage(ChatColor.AQUA + "/kit"    + ChatColor.WHITE + " - Buy and equip kits");
            player.sendMessage(ChatColor.AQUA + "/sell"   + ChatColor.WHITE + " - Sell items for money");
            player.sendMessage(ChatColor.AQUA + "/bal"    + ChatColor.WHITE + " - Check your balance  (/bal top for leaderboard)");
            player.sendMessage(ChatColor.AQUA + "/streaks"+ ChatColor.WHITE + " - View kill streak leaderboard");
            player.sendMessage(ChatColor.AQUA + "/trade <player> <amount>" + ChatColor.WHITE + " - Send money");
            player.sendMessage(ChatColor.AQUA + "/titles" + ChatColor.WHITE + " - See who holds each title");
            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "=========================================");

            player.sendTitle(ChatColor.GOLD + "Welcome!", ChatColor.YELLOW + "May the strongest survive!", 10, 80, 20);
        } else {
            // Returning player
            player.sendMessage(ChatColor.YELLOW + "Welcome back! Your balance: "
                    + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(plugin.getEconomyManager().getBalance(uuid)));

            if (plugin.getPenaltyManager().isInChamber(uuid)) {
                double cost = plugin.getPenaltyManager().getEscapeCost();
                player.sendMessage(ChatColor.RED + "You are still imprisoned! Pay "
                        + plugin.getEconomyManager().formatMoney(cost) + " to escape.");
                player.sendMessage(ChatColor.RED + "Type /escape to pay and leave the chamber.");
            }
        }

        // Update richest man
        plugin.getTitleManager().updateRichestMan();

        // Broadcast join with title prefix
        String prefix = plugin.getTitleManager().getPlayerPrefix(uuid);
        event.setJoinMessage(prefix + player.getName() + ChatColor.GRAY + " joined the server.");
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        String prefix = plugin.getTitleManager().getPlayerPrefix(player.getUniqueId());
        event.setQuitMessage(prefix + player.getName() + ChatColor.GRAY + " left the server.");
        // Clean up their personal scoreboard
        plugin.getSidebarManager().removeSidebar(player);
    }
}
