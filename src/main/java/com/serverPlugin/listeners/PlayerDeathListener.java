package com.serverPlugin.listeners;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerDeathListener implements Listener {

    private final ServerPlugin plugin;
    private final Map<UUID, Boolean> pendingImprisonment = new HashMap<>();

    public PlayerDeathListener(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        UUID victimUUID = victim.getUniqueId();

        // Keep inventory? No — standard death drops apply, but we could change this
        // Reset kill streak
        plugin.getTitleManager().onDeath(victimUUID);

        // Flag for imprisonment on next respawn
        pendingImprisonment.put(victimUUID, true);

        // Death message with role info
        String roleInfo = "";
        if (plugin.getTitleManager().isKing(victimUUID)) roleInfo = " [KING]";
        if (plugin.getTitleManager().isRichestMan(victimUUID)) roleInfo += " [RICHEST]";
        if (plugin.getTitleManager().isStrongestMan(victimUUID)) roleInfo += " [STRONGEST]";

        event.setDeathMessage(ChatColor.RED + victim.getName() + roleInfo + " has fallen!");

        // Remove mace holder if they die with mace
        if (plugin.getTitleManager().isMaceHolder(victimUUID)) {
            plugin.getTitleManager().setMaceHolder(null);
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (pendingImprisonment.remove(uuid) != null) {
            // Imprison after respawn
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                plugin.getPenaltyManager().imprisonPlayer(player);
            }, 5L);
        }
    }
}
