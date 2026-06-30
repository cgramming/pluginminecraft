package com.serverPlugin.commands;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BalanceCommand implements CommandExecutor {
    private final ServerPlugin plugin;
    public BalanceCommand(ServerPlugin p) { this.plugin = p; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        // /bal top  →  leaderboard
        if (args.length > 0 && args[0].equalsIgnoreCase("top")) {
            showLeaderboard(sender);
            return true;
        }

        // /bal <player>  →  check someone else
        if (args.length > 0) {
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
            double bal = plugin.getEconomyManager().getBalance(target.getUniqueId());
            String name = target.getName() != null ? target.getName() : args[0];
            sender.sendMessage(ChatColor.YELLOW + name + "'s balance: "
                    + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(bal));
            return true;
        }

        // /bal  →  own balance + quick tip
        if (!(sender instanceof Player)) {
            showLeaderboard(sender);
            return true;
        }
        Player player = (Player) sender;
        double bal = plugin.getEconomyManager().getBalance(player.getUniqueId());

        // Rank of this player
        List<Map.Entry<UUID, Double>> lb = plugin.getEconomyManager().getLeaderboard();
        int rank = -1;
        for (int i = 0; i < lb.size(); i++) {
            if (lb.get(i).getKey().equals(player.getUniqueId())) { rank = i + 1; break; }
        }

        player.sendMessage(ChatColor.GOLD + "━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        player.sendMessage(ChatColor.YELLOW + "Balance: " + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(bal));
        if (rank > 0) player.sendMessage(ChatColor.GRAY + "Leaderboard rank: #" + rank + " of " + lb.size());
        player.sendMessage(ChatColor.GRAY + "  /bal top — view rich list   /bal <name> — check other");
        player.sendMessage(ChatColor.GOLD + "━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        return true;
    }

    private void showLeaderboard(CommandSender sender) {
        List<Map.Entry<UUID, Double>> lb = plugin.getEconomyManager().getLeaderboard();
        int show = Math.min(10, lb.size());

        sender.sendMessage(ChatColor.GOLD + "━━━━━━━━ 💰 BAL LEADERBOARD ━━━━━━━━");
        for (int i = 0; i < show; i++) {
            Map.Entry<UUID, Double> entry = lb.get(i);
            String name = Bukkit.getOfflinePlayer(entry.getKey()).getName();
            if (name == null) name = entry.getKey().toString().substring(0, 8);

            // Medal for top 3
            String medal;
            switch (i) {
                case 0: medal = ChatColor.GOLD + "🥇"; break;
                case 1: medal = ChatColor.GRAY + "🥈"; break;
                case 2: medal = ChatColor.RED  + "🥉"; break;
                default: medal = ChatColor.WHITE + "#" + (i + 1);
            }

            // Mark title holders
            String tag = "";
            UUID uuid = entry.getKey();
            if (plugin.getTitleManager().isKing(uuid))         tag += ChatColor.BLACK  + "[K]";
            if (plugin.getTitleManager().isRichestMan(uuid))   tag += ChatColor.GOLD   + "[R]";
            if (plugin.getTitleManager().isStrongestMan(uuid)) tag += ChatColor.RED    + "[S]";
            if (plugin.getTitleManager().isMaceHolder(uuid))   tag += ChatColor.LIGHT_PURPLE + "[M]";

            sender.sendMessage(" " + medal + ChatColor.WHITE + " " + name + " " + tag
                    + ChatColor.GRAY + " — " + ChatColor.GOLD + plugin.getEconomyManager().formatMoney(entry.getValue()));
        }
        sender.sendMessage(ChatColor.GOLD + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }
}
