package com.serverPlugin.listeners;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.UUID;

public class KillListener implements Listener {

    private final ServerPlugin plugin;

    public KillListener(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDeath(EntityDeathEvent event) {
        // Only care about player kills
        if (!(event.getEntity() instanceof Player)) return;

        Player victim = (Player) event.getEntity();
        Player killer = victim.getKiller();

        if (killer == null) return; // Not killed by a player

        UUID killerUUID = killer.getUniqueId();
        UUID victimUUID = victim.getUniqueId();

        // === STRONGEST MAN KILL WORTH 3 ===
        int killValue = 1;
        if (plugin.getTitleManager().isStrongestMan(victimUUID)) {
            killValue = 3;
            killer.sendMessage(ChatColor.RED + "You slew the STRONGEST MAN — worth 3 kills!");
            Bukkit.broadcastMessage(ChatColor.RED + "★ " + killer.getName() + " has defeated the STRONGEST MAN! (+3 kills) ★");
        }

        // Apply kill streak increase
        for (int i = 0; i < killValue; i++) {
            plugin.getTitleManager().onKill(killerUUID, victimUUID);
        }

        // === MONEY STEAL ===
        double stolenAmount;
        if (plugin.getTitleManager().isRichestMan(victimUUID)) {
            // Richest man loses 50%
            stolenAmount = plugin.getEconomyManager().applyRichestKillSteal(killerUUID, victimUUID);
            killer.sendMessage(ChatColor.GOLD + "You stole " + ChatColor.YELLOW
                    + plugin.getEconomyManager().formatMoney(stolenAmount)
                    + ChatColor.GOLD + " (50%) from the Richest Man!");
            Bukkit.broadcastMessage(ChatColor.GOLD + "★ " + killer.getName() + " looted the Richest Man for "
                    + plugin.getEconomyManager().formatMoney(stolenAmount) + "! ★");
        } else {
            // Normal 15% steal
            stolenAmount = plugin.getEconomyManager().applyKillSteal(killerUUID, victimUUID);
            killer.sendMessage(ChatColor.GREEN + "Kill! You stole "
                    + plugin.getEconomyManager().formatMoney(stolenAmount)
                    + " from " + victim.getName());
        }

        // Kill streak notification
        int streak = plugin.getTitleManager().getKillStreak(killerUUID);
        if (streak > 1) {
            String streakMsg = getStreakMessage(streak);
            if (streakMsg != null) {
                Bukkit.broadcastMessage(ChatColor.YELLOW + killer.getName() + ChatColor.WHITE + " " + streakMsg
                        + ChatColor.GRAY + " (Kill Streak: " + streak + ")");
                killer.sendTitle(ChatColor.RED + streakMsg, ChatColor.YELLOW + "Kill Streak: " + streak, 5, 30, 10);
            }
        }

        // Update richest man
        plugin.getTitleManager().updateRichestMan();
    }

    private String getStreakMessage(int streak) {
        switch (streak) {
            case 2: return "DOUBLE KILL!";
            case 3: return "TRIPLE KILL!";
            case 5: return "KILLING SPREE!";
            case 7: return "RAMPAGE!";
            case 10: return "UNSTOPPABLE!";
            case 15: return "GODLIKE!";
            case 20: return "LEGENDARY!";
            default: return streak % 5 == 0 ? "ON FIRE! (" + streak + " kills)" : null;
        }
    }
}
