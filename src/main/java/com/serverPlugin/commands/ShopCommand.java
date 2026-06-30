package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

public class ShopCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public ShopCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) { sender.sendMessage("Players only."); return true; }
        plugin.getShopManager().openSellMenu((Player) sender);
        return true;
    }
}
