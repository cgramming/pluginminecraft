package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;

import java.util.*;

/**
 * Hypixel-style sidebar scoreboard shown to every player.
 *
 * Layout (top → bottom, Minecraft shows scores in DESCENDING order so
 * we assign score values from high to low):
 *
 *   ┌──────────────────────────┐
 *   │     ★ SERVER NAME ★      │  ← title (objective display name, animated)
 *   │                          │
 *   │  ONLINE  7               │
 *   │                          │
 *   │  YOUR BALANCE            │
 *   │  $1,234.56               │
 *   │                          │
 *   │  KILL STREAK             │
 *   │  ⚔  3                    │
 *   │                          │
 *   │  TITLES                  │
 *   │  ♔ King: Steve           │
 *   │  💰 Rich: Alex           │
 *   │  ⚔ Strong: Bob          │
 *   │                          │
 *   │  play.server.net         │
 *   └──────────────────────────┘
 *
 * Each player gets their OWN scoreboard object so lines can be
 * personalised (their balance, their streak).
 *
 * Minecraft sidebar can only show 15 unique lines. We use blank lines
 * made unique with §r, §r§r, §r§r§r … (colour code padding trick).
 */
public class SidebarManager {

    private final ServerPlugin plugin;

    // Per-player scoreboard & objective
    private final Map<UUID, Scoreboard> boards   = new HashMap<>();
    private final Map<UUID, Objective> objectives = new HashMap<>();

    // Animated title frames
    private static final String[] TITLE_FRAMES = {
        ChatColor.GOLD + "" + ChatColor.BOLD + "✦ " + ChatColor.YELLOW + "SERVER" + ChatColor.GOLD + "" + ChatColor.BOLD + " ✦",
        ChatColor.YELLOW + "" + ChatColor.BOLD + "✦ " + ChatColor.GOLD + "SERVER" + ChatColor.YELLOW + "" + ChatColor.BOLD + " ✦",
        ChatColor.WHITE + "" + ChatColor.BOLD + "✦ " + ChatColor.GOLD + "SERVER" + ChatColor.WHITE + "" + ChatColor.BOLD + " ✦",
        ChatColor.GOLD + "" + ChatColor.BOLD + "✦ " + ChatColor.WHITE + "SERVER" + ChatColor.GOLD + "" + ChatColor.BOLD + " ✦",
    };
    private int titleFrame = 0;

    // Unique blank-line spacers (uses hidden colour codes so MC treats them as different)
    private static final String[] BLANKS = {
        "§r", "§r§r", "§r§r§r", "§r§r§r§r", "§r§r§r§r§r",
        "§r§r§r§r§r§r", "§r§r§r§r§r§r§r"
    };

    public SidebarManager(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    public void startTask() {
        // Full refresh every 2 seconds
        new BukkitRunnable() {
            @Override
            public void run() {
                titleFrame = (titleFrame + 1) % TITLE_FRAMES.length;
                for (Player p : Bukkit.getOnlinePlayers()) {
                    updateSidebar(p);
                }
            }
        }.runTaskTimer(plugin, 20L, 40L); // start after 1s, repeat every 2s
    }

    /** Create or refresh this player's sidebar. */
    public void updateSidebar(Player player) {
        UUID uuid = player.getUniqueId();

        Scoreboard board = boards.get(uuid);
        Objective  obj   = objectives.get(uuid);

        if (board == null) {
            board = Bukkit.getScoreboardManager().getNewScoreboard();
            boards.put(uuid, board);
        }

        // Remove old objective if it exists
        if (obj != null) {
            obj.unregister();
        }

        obj = board.registerNewObjective("sidebar", "dummy", TITLE_FRAMES[titleFrame]);
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        objectives.put(uuid, obj);

        // ── Build lines bottom-up (score 1 = bottom, score N = top) ──
        int score = 1;

        // Bottom: server IP / footer
        obj.getScore(ChatColor.GRAY + "play.yourserver.net").setScore(score++);

        // Blank
        obj.getScore(BLANKS[0]).setScore(score++);

        // ── TITLE HOLDERS ──
        String kingLine    = buildKingLine();
        String richestLine = buildRichestLine();
        String strongLine  = buildStrongLine();

        if (strongLine  != null) obj.getScore(strongLine).setScore(score++);
        if (richestLine != null) obj.getScore(richestLine).setScore(score++);
        if (kingLine    != null) obj.getScore(kingLine).setScore(score++);

        // Section header for titles (only if at least one exists)
        if (kingLine != null || richestLine != null || strongLine != null) {
            obj.getScore(ChatColor.WHITE + "" + ChatColor.BOLD + "TITLES").setScore(score++);
            obj.getScore(BLANKS[1]).setScore(score++);
        }

        // ── KILL STREAK ──
        int streak = plugin.getTitleManager().getKillStreak(uuid);
        String streakBar = buildStreakBar(streak);
        obj.getScore(streakBar).setScore(score++);
        obj.getScore(ChatColor.RED + "" + ChatColor.BOLD + "KILL STREAK").setScore(score++);
        obj.getScore(BLANKS[2]).setScore(score++);

        // ── BALANCE ──
        double bal = plugin.getEconomyManager().getBalance(uuid);
        obj.getScore(ChatColor.GOLD + formatMoneySidebar(bal)).setScore(score++);
        obj.getScore(ChatColor.YELLOW + "" + ChatColor.BOLD + "BALANCE").setScore(score++);
        obj.getScore(BLANKS[3]).setScore(score++);

        // ── ONLINE COUNT ──
        int online = Bukkit.getOnlinePlayers().size();
        obj.getScore(ChatColor.GREEN + "" + online + ChatColor.GRAY + " players online").setScore(score++);
        obj.getScore(BLANKS[4]).setScore(score);

        // Assign this scoreboard to the player
        player.setScoreboard(board);
    }

    /** Remove the sidebar when a player leaves. */
    public void removeSidebar(Player player) {
        UUID uuid = player.getUniqueId();
        Objective obj = objectives.remove(uuid);
        if (obj != null) obj.unregister();
        boards.remove(uuid);
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private String buildKingLine() {
        UUID kingUUID = plugin.getTitleManager().getKingUUID();
        if (kingUUID == null) return null;
        String name = Bukkit.getOfflinePlayer(kingUUID).getName();
        if (name == null) return null;
        // Truncate to keep line under 40 chars
        if (name.length() > 10) name = name.substring(0, 10) + "…";
        return ChatColor.DARK_GRAY + "♔ " + ChatColor.WHITE + name;
    }

    private String buildRichestLine() {
        UUID richUUID = plugin.getTitleManager().getRichestManUUID();
        if (richUUID == null) return null;
        String name = Bukkit.getOfflinePlayer(richUUID).getName();
        if (name == null) return null;
        if (name.length() > 10) name = name.substring(0, 10) + "…";
        double bal = plugin.getEconomyManager().getBalance(richUUID);
        return ChatColor.DARK_GRAY + "$ " + ChatColor.WHITE + name
                + ChatColor.GRAY + " " + formatMoneySidebar(bal);
    }

    private String buildStrongLine() {
        UUID strongUUID = plugin.getTitleManager().getStrongestManUUID();
        if (strongUUID == null) return null;
        String name = Bukkit.getOfflinePlayer(strongUUID).getName();
        if (name == null) return null;
        if (name.length() > 10) name = name.substring(0, 10) + "…";
        int streak = plugin.getTitleManager().getKillStreak(strongUUID);
        return ChatColor.DARK_GRAY + "⚔ " + ChatColor.WHITE + name
                + ChatColor.GRAY + " x" + streak;
    }

    /**
     * Visual bar: ▌▌▌▌▌▌▌▌▌▌  — filled blocks coloured by streak tier.
     * Max display = 10 blocks. 1 block per kill up to 10, then full bar.
     */
    private String buildStreakBar(int streak) {
        if (streak == 0) {
            return ChatColor.DARK_GRAY + "⚔ " + ChatColor.GRAY + "0  " + ChatColor.DARK_GRAY + "▏▏▏▏▏▏▏▏▏▏";
        }

        ChatColor barColor;
        String flame = "";
        if (streak >= 20)      { barColor = ChatColor.GOLD;   flame = " §6✦"; }
        else if (streak >= 10) { barColor = ChatColor.RED;    flame = " §c🔥"; }
        else if (streak >= 5)  { barColor = ChatColor.YELLOW; flame = ""; }
        else                   { barColor = ChatColor.GREEN;  flame = ""; }

        int filled  = Math.min(streak, 10);
        int empty   = 10 - filled;
        String bar  = barColor + "▌".repeat(filled) + ChatColor.DARK_GRAY + "▏".repeat(empty);

        return ChatColor.DARK_GRAY + "⚔ " + ChatColor.WHITE + streak + "  " + bar + flame;
    }

    /** Compact money format for sidebar: $1.2k, $34.5k, $1.2M */
    private String formatMoneySidebar(double amount) {
        if (amount >= 1_000_000) return String.format("$%.1fM", amount / 1_000_000);
        if (amount >= 1_000)     return String.format("$%.1fk", amount / 1_000);
        return String.format("$%.0f", amount);
    }
}
