package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.UUID;

public class WardenCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public WardenCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) { sender.sendMessage("Players only."); return true; }
        Player player = (Player) sender;
        UUID uuid = player.getUniqueId();

        if (!plugin.getTitleManager().isStrongestMan(uuid)) {
            player.sendMessage(ChatColor.RED + "Only the Strongest Man can use Warden Blast!");
            player.sendMessage(ChatColor.GRAY + "(Sneak + attack to trigger it automatically)");
            return true;
        }

        long remaining = plugin.getAbilityManager().getWardenCooldownRemaining(uuid);
        if (remaining > 0) {
            player.sendMessage(ChatColor.RED + "Warden Blast on cooldown: " + remaining + "s");
            return true;
        }

        plugin.getAbilityManager().useWardenBlast(player);
        return true;
    }
}
