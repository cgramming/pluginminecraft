package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

// ===== /kit =====
public class KitCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public KitCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) { sender.sendMessage("Players only."); return true; }
        Player player = (Player) sender;

        if (args.length == 0) {
            plugin.getKitManager().openKitShopMenu(player);
        } else {
            plugin.getKitManager().purchaseAndGiveKit(player, args[0]);
        }
        return true;
    }
}
