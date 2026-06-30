package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

public class StreaksCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public StreaksCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        Map<UUID, Integer> streaks = plugin.getTitleManager().getKillStreaks();

        // Sort by streak descending
        List<Map.Entry<UUID, Integer>> sorted = new ArrayList<>(streaks.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        int show = Math.min(10, sorted.size());

        sender.sendMessage(ChatColor.RED + "━━━━━━━━ ⚔ KILL STREAK LEADERBOARD ━━━━━━━━");
        if (show == 0) {
            sender.sendMessage(ChatColor.GRAY + "  No kill streaks recorded yet.");
        }
        for (int i = 0; i < show; i++) {
            Map.Entry<UUID, Integer> entry = sorted.get(i);
            if (entry.getValue() <= 0) continue; // skip 0-streak entries

            String name = Bukkit.getOfflinePlayer(entry.getKey()).getName();
            if (name == null) name = entry.getKey().toString().substring(0, 8);

            String medal;
            switch (i) {
                case 0: medal = ChatColor.GOLD   + "🥇"; break;
                case 1: medal = ChatColor.GRAY   + "🥈"; break;
                case 2: medal = ChatColor.RED    + "🥉"; break;
                default: medal = ChatColor.WHITE + "#" + (i + 1);
            }

            // Title tags
            String tag = "";
            UUID uuid = entry.getKey();
            if (plugin.getTitleManager().isStrongestMan(uuid)) tag += ChatColor.RED  + " [STRONGEST]";
            if (plugin.getTitleManager().isKing(uuid))         tag += ChatColor.BLACK + " [KING]";

            // Flame suffix for high streaks
            String flame = "";
            if (entry.getValue() >= 20)      flame = ChatColor.GOLD   + " 🔥🔥🔥";
            else if (entry.getValue() >= 10) flame = ChatColor.YELLOW + " 🔥🔥";
            else if (entry.getValue() >= 5)  flame = ChatColor.GRAY   + " 🔥";

            sender.sendMessage(" " + medal + ChatColor.WHITE + " " + name + tag
                    + ChatColor.GRAY + " — " + ChatColor.RED + entry.getValue() + " kills" + flame);
        }

        // Show the caller their own streak if not in top 10
        if (sender instanceof Player) {
            Player player = (Player) sender;
            int myStreak = plugin.getTitleManager().getKillStreak(player.getUniqueId());
            boolean inTop = sorted.subList(0, show).stream()
                    .anyMatch(e -> e.getKey().equals(player.getUniqueId()));
            if (!inTop) {
                sender.sendMessage(ChatColor.GRAY + "  Your streak: " + ChatColor.RED + myStreak);
            }
        }
        sender.sendMessage(ChatColor.RED + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        return true;
    }
}
