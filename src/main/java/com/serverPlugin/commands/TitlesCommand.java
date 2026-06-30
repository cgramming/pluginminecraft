package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.command.*;

public class TitlesCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public TitlesCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        for (String line : plugin.getTitleManager().getTitleList()) {
            sender.sendMessage(line);
        }
        return true;
    }
}
