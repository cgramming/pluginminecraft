package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

public class SetSpawnShopCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public SetSpawnShopCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) { sender.sendMessage("Players only."); return true; }
        if (!sender.hasPermission("serverplugin.admin")) { sender.sendMessage(ChatColor.RED + "No permission."); return true; }
        Player player = (Player) sender;
        plugin.getShopManager().setShopLocation(player.getLocation());
        player.sendMessage(ChatColor.GREEN + "Spawn shop location set to your current location.");
        return true;
    }
}
