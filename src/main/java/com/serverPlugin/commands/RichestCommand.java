package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.UUID;

public class RichestCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public RichestCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) { sender.sendMessage("Players only."); return true; }
        Player player = (Player) sender;
        UUID uuid = player.getUniqueId();

        if (!plugin.getTitleManager().isRichestMan(uuid)) {
            player.sendMessage(ChatColor.RED + "Only the Richest Man can use this command!");
            return true;
        }

        plugin.getAbilityManager().summonRichestGhast(player);
        return true;
    }
}
