package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

public class TradeCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public TradeCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) { sender.sendMessage("Players only."); return true; }
        Player player = (Player) sender;

        if (args.length == 0) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /trade <player> <amount>");
            player.sendMessage(ChatColor.YELLOW + "       /trade accept");
            player.sendMessage(ChatColor.YELLOW + "       /trade deny");
            return true;
        }

        if (args[0].equalsIgnoreCase("accept")) {
            plugin.getTradeManager().acceptTrade(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("deny")) {
            plugin.getTradeManager().denyTrade(player);
            return true;
        }

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /trade <player> <amount>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Player not found: " + args[0]);
            return true;
        }

        double amount;
        try { amount = Double.parseDouble(args[1]); }
        catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "Invalid amount.");
            return true;
        }

        plugin.getTradeManager().sendTradeRequest(player, target, amount);
        return true;
    }
}
