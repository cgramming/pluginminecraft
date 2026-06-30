package com.serverPlugin.listeners;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.UUID;

public class ChatFormatListener implements Listener {

    private final ServerPlugin plugin;

    public ChatFormatListener(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        String prefix = plugin.getTitleManager().getPlayerPrefix(uuid);

        // Format: [TITLE] PlayerName: message
        event.setFormat(prefix + player.getName() + ChatColor.WHITE + ": " + ChatColor.GRAY + "%2$s");
    }
}
