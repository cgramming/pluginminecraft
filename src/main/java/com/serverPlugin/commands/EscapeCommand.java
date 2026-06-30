package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

public class EscapeCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public EscapeCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) { sender.sendMessage("Players only."); return true; }
        plugin.getPenaltyManager().tryEscape((Player) sender);
        return true;
    }
}
