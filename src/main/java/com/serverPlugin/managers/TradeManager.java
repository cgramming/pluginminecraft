package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class TradeManager {

    private final ServerPlugin plugin;

    // Pending trade requests: target UUID -> (sender UUID, amount)
    private final Map<UUID, TradeRequest> pendingRequests = new HashMap<>();

    public TradeManager(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean sendTradeRequest(Player sender, Player target, double amount) {
        if (sender.getUniqueId().equals(target.getUniqueId())) {
            sender.sendMessage(ChatColor.RED + "You can't trade with yourself.");
            return false;
        }

        if (amount <= 0) {
            sender.sendMessage(ChatColor.RED + "Amount must be positive.");
            return false;
        }

        if (!plugin.getEconomyManager().has(sender.getUniqueId(), amount)) {
            sender.sendMessage(ChatColor.RED + "You don't have " + plugin.getEconomyManager().formatMoney(amount));
            return false;
        }

        // Cancel existing request if there is one
        pendingRequests.put(target.getUniqueId(),
                new TradeRequest(sender.getUniqueId(), target.getUniqueId(), amount));

        sender.sendMessage(ChatColor.GREEN + "Trade request sent to " + ChatColor.YELLOW + target.getName()
                + ChatColor.GREEN + " for " + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(amount));

        target.sendMessage(ChatColor.YELLOW + "" + ChatColor.BOLD + "★ TRADE REQUEST ★");
        target.sendMessage(ChatColor.YELLOW + sender.getName() + ChatColor.WHITE + " wants to give you "
                + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(amount));
        target.sendMessage(ChatColor.GREEN + "Type /trade accept to accept");
        target.sendMessage(ChatColor.RED + "Type /trade deny to decline");
        target.sendTitle(ChatColor.GOLD + "Trade Request!", ChatColor.YELLOW + "From " + sender.getName(), 5, 40, 10);

        // Auto-expire after 60 seconds
        UUID targetUUID = target.getUniqueId();
        new BukkitRunnable() {
            @Override
            public void run() {
                TradeRequest req = pendingRequests.get(targetUUID);
                if (req != null && req.getSenderUUID().equals(sender.getUniqueId())) {
                    pendingRequests.remove(targetUUID);
                    sender.sendMessage(ChatColor.GRAY + "Your trade request to " + target.getName() + " expired.");
                    if (target.isOnline()) {
                        target.sendMessage(ChatColor.GRAY + "Trade request from " + sender.getName() + " expired.");
                    }
                }
            }
        }.runTaskLater(plugin, 20L * 60);

        return true;
    }

    public boolean acceptTrade(Player target) {
        UUID targetUUID = target.getUniqueId();
        TradeRequest req = pendingRequests.remove(targetUUID);

        if (req == null) {
            target.sendMessage(ChatColor.RED + "You have no pending trade request.");
            return false;
        }

        Player sender = Bukkit.getPlayer(req.getSenderUUID());
        if (sender == null || !sender.isOnline()) {
            target.sendMessage(ChatColor.RED + "The trade sender is no longer online.");
            return false;
        }

        double amount = req.getAmount();
        if (!plugin.getEconomyManager().has(req.getSenderUUID(), amount)) {
            target.sendMessage(ChatColor.RED + sender.getName() + " no longer has enough money.");
            sender.sendMessage(ChatColor.RED + "Trade failed — insufficient funds.");
            return false;
        }

        plugin.getEconomyManager().withdraw(req.getSenderUUID(), amount);
        plugin.getEconomyManager().deposit(targetUUID, amount);

        sender.sendMessage(ChatColor.GREEN + "Trade accepted! You sent "
                + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(amount)
                + ChatColor.GREEN + " to " + ChatColor.YELLOW + target.getName());
        target.sendMessage(ChatColor.GREEN + "Trade accepted! You received "
                + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(amount)
                + ChatColor.GREEN + " from " + ChatColor.YELLOW + sender.getName());

        sender.sendTitle(ChatColor.GREEN + "Trade Complete!", "-" + plugin.getEconomyManager().formatMoney(amount), 5, 30, 10);
        target.sendTitle(ChatColor.GREEN + "Trade Complete!", "+" + plugin.getEconomyManager().formatMoney(amount), 5, 30, 10);

        return true;
    }

    public boolean denyTrade(Player target) {
        TradeRequest req = pendingRequests.remove(target.getUniqueId());
        if (req == null) {
            target.sendMessage(ChatColor.RED + "You have no pending trade request.");
            return false;
        }

        Player sender = Bukkit.getPlayer(req.getSenderUUID());
        target.sendMessage(ChatColor.YELLOW + "Trade request declined.");
        if (sender != null && sender.isOnline()) {
            sender.sendMessage(ChatColor.YELLOW + target.getName() + " declined your trade request.");
        }
        return true;
    }

    public boolean hasPendingRequest(UUID uuid) {
        return pendingRequests.containsKey(uuid);
    }

    // ---- Inner class ----
    public static class TradeRequest {
        private final UUID senderUUID;
        private final UUID targetUUID;
        private final double amount;

        public TradeRequest(UUID senderUUID, UUID targetUUID, double amount) {
            this.senderUUID = senderUUID;
            this.targetUUID = targetUUID;
            this.amount = amount;
        }

        public UUID getSenderUUID() { return senderUUID; }
        public UUID getTargetUUID() { return targetUUID; }
        public double getAmount() { return amount; }
    }
}
