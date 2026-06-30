package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;

public class ReloadCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public ReloadCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("serverplugin.admin")) { sender.sendMessage(ChatColor.RED + "No permission."); return true; }
        plugin.reloadConfig();
        sender.sendMessage(ChatColor.GREEN + "Plugin config reloaded.");
        return true;
    }
}
