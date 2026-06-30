package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class TitleManager {

    private final ServerPlugin plugin;
    private File dataFile;
    private FileConfiguration dataConfig;

    // Title holders
    private UUID kingUUID = null;
    private UUID richestManUUID = null;
    private UUID strongestManUUID = null;
    private UUID maceHolderUUID = null;

    // Kill streaks
    private final Map<UUID, Integer> killStreaks = new HashMap<>();
    private final Map<UUID, Integer> totalKills = new HashMap<>();

    private boolean kingAssigned = false;
    private long gameStartTime = System.currentTimeMillis();

    private ScoreboardManager scoreboardManager;
    private Scoreboard scoreboard;
    private Team kingTeam, richestTeam, strongestTeam, maceTeam, defaultTeam;

    public TitleManager(ServerPlugin plugin) {
        this.plugin = plugin;
        loadData();
        setupScoreboard();
    }

    private void loadData() {
        dataFile = new File(plugin.getDataFolder(), "titles.yml");
        if (!dataFile.exists()) {
            dataFile.getParentFile().mkdirs();
            try { dataFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        if (dataConfig.contains("king")) kingUUID = UUID.fromString(dataConfig.getString("king"));
        if (dataConfig.contains("richest")) richestManUUID = UUID.fromString(dataConfig.getString("richest"));
        if (dataConfig.contains("strongest")) strongestManUUID = UUID.fromString(dataConfig.getString("strongest"));
        if (dataConfig.contains("maceHolder")) maceHolderUUID = UUID.fromString(dataConfig.getString("maceHolder"));
        kingAssigned = dataConfig.getBoolean("kingAssigned", false);
        gameStartTime = dataConfig.getLong("gameStartTime", System.currentTimeMillis());

        if (dataConfig.contains("killStreaks")) {
            for (String key : dataConfig.getConfigurationSection("killStreaks").getKeys(false)) {
                killStreaks.put(UUID.fromString(key), dataConfig.getInt("killStreaks." + key));
            }
        }
        if (dataConfig.contains("totalKills")) {
            for (String key : dataConfig.getConfigurationSection("totalKills").getKeys(false)) {
                totalKills.put(UUID.fromString(key), dataConfig.getInt("totalKills." + key));
            }
        }
    }

    public void saveData() {
        if (kingUUID != null) dataConfig.set("king", kingUUID.toString());
        if (richestManUUID != null) dataConfig.set("richest", richestManUUID.toString());
        if (strongestManUUID != null) dataConfig.set("strongest", strongestManUUID.toString());
        if (maceHolderUUID != null) dataConfig.set("maceHolder", maceHolderUUID.toString());
        dataConfig.set("kingAssigned", kingAssigned);
        dataConfig.set("gameStartTime", gameStartTime);
        killStreaks.forEach((k, v) -> dataConfig.set("killStreaks." + k, v));
        totalKills.forEach((k, v) -> dataConfig.set("totalKills." + k, v));
        try { dataConfig.save(dataFile); } catch (IOException e) { e.printStackTrace(); }
    }

    private void setupScoreboard() {
        scoreboardManager = Bukkit.getScoreboardManager();
        scoreboard = scoreboardManager.getMainScoreboard();
        kingTeam    = getOrCreateTeam("king_title");
        richestTeam = getOrCreateTeam("richest_title");
        strongestTeam = getOrCreateTeam("strongest_title");
        maceTeam    = getOrCreateTeam("mace_title");
        defaultTeam = getOrCreateTeam("default_title");
    }

    private Team getOrCreateTeam(String name) {
        Team team = scoreboard.getTeam(name);
        if (team == null) team = scoreboard.registerNewTeam(name);
        return team;
    }

    public void startTasks() {
        // King assignment check every minute
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!kingAssigned) {
                    long elapsed = (System.currentTimeMillis() - gameStartTime) / 1000;
                    long delay = plugin.getConfig().getLong("titles.king-assign-delay", 86400);
                    if (elapsed >= delay) {
                        assignRandomKing();
                        kingAssigned = true;
                    }
                }
            }
        }.runTaskTimer(plugin, 20L * 60, 20L * 60);

        // Richest Man check
        new BukkitRunnable() {
            @Override
            public void run() { updateRichestMan(); }
        }.runTaskTimer(plugin, 20L * 60, 20L * plugin.getConfig().getLong("titles.richest-check-interval", 60));

        // Richest Man 24h reward
        new BukkitRunnable() {
            @Override
            public void run() {
                if (richestManUUID != null) {
                    plugin.getEconomyManager().rewardRichestMan(richestManUUID);
                    Player p = Bukkit.getPlayer(richestManUUID);
                    if (p != null) {
                        p.sendMessage(ChatColor.GOLD + "As Richest Man, you've received your 24-hour reward: "
                                + plugin.getEconomyManager().formatMoney(plugin.getConfig().getDouble("economy.richest-reward")));
                    }
                }
            }
        }.runTaskTimer(plugin, 20L * 86400, 20L * 86400);

        // Apply title effects every 5 seconds
        new BukkitRunnable() {
            @Override
            public void run() { applyTitleEffects(); }
        }.runTaskTimer(plugin, 20L * 5, 20L * 5);

        // Update name colours every 10 seconds
        new BukkitRunnable() {
            @Override
            public void run() { updateNameColors(); }
        }.runTaskTimer(plugin, 20L * 10, 20L * 10);
    }

    private void assignRandomKing() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (players.isEmpty()) return;
        Player newKing = players.get(new Random().nextInt(players.size()));
        crownPlayer(newKing.getUniqueId());
        Bukkit.broadcastMessage(ChatColor.BLACK + "" + ChatColor.BOLD + "★ THE KING HAS BEEN CHOSEN: "
                + ChatColor.YELLOW + newKing.getName() + ChatColor.BLACK + ChatColor.BOLD + " ★");
        Bukkit.broadcastMessage(ChatColor.GRAY + "The King wears the crown and commands zombie soldiers!");
    }

    /** Internal: assign king UUID and give crown */
    private void crownPlayer(UUID uuid) {
        kingUUID = uuid;
        Player king = Bukkit.getPlayer(uuid);
        if (king != null) {
            king.getInventory().setHelmet(createCrown());
            king.sendMessage(ChatColor.GOLD + "You are now the KING! Use /king to spawn your zombie soldiers.");
        }
    }

    private ItemStack createCrown() {
        ItemStack crown = new ItemStack(Material.GOLDEN_HELMET);
        ItemMeta meta = crown.getItemMeta();
        meta.setDisplayName(ChatColor.YELLOW + "" + ChatColor.BOLD + "♔ Royal Crown ♔");
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Worn by the King");
        lore.add(ChatColor.GOLD + "Strength I | Speed I | Resistance I");
        meta.setLore(lore);
        crown.setItemMeta(meta);
        return crown;
    }

    private void applyTitleEffects() {
        if (kingUUID != null) {
            Player king = Bukkit.getPlayer(kingUUID);
            if (king != null) {
                king.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20 * 10, 0, true, false));
                king.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 10, 0, true, false));
                king.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 10, 0, true, false));
                king.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 20 * 10, 0, true, false));
            }
        }
        if (strongestManUUID != null) {
            Player strong = Bukkit.getPlayer(strongestManUUID);
            if (strong != null) {
                strong.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20 * 10, 1, true, false));
                strong.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 10, 0, true, false));
                strong.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 10, 0, true, false));
            }
        }
    }

    public void updateRichestMan() {
        UUID newRichest = plugin.getEconomyManager().getRichestPlayer();
        if (newRichest != null && !newRichest.equals(richestManUUID)) {
            UUID oldRichest = richestManUUID;
            richestManUUID = newRichest;

            Player newPlayer = Bukkit.getPlayer(newRichest);
            if (newPlayer != null) {
                Bukkit.broadcastMessage(ChatColor.GOLD + "★ NEW RICHEST MAN: " + newPlayer.getName() + " ★");
                newPlayer.sendMessage(ChatColor.GOLD + "You are now the Richest Man! Use /richest to summon your Happy Ghast.");
            }
            if (oldRichest != null) {
                Player oldPlayer = Bukkit.getPlayer(oldRichest);
                if (oldPlayer != null) {
                    oldPlayer.sendMessage(ChatColor.RED + "You are no longer the Richest Man.");
                    plugin.getAbilityManager().removeRichestGhast(oldRichest);
                }
            }
        }
    }

    /**
     * FIX: Always re-evaluate strongest man, even when the same UUID keeps the top spot.
     * Separated into a full rescan so it correctly handles first assignment (from null).
     */
    public void updateStrongestMan() {
        int maxStreak = 0;
        UUID newStrongest = null;
        int minStreak = plugin.getConfig().getInt("titles.strongest-min-killstreak", 5);

        for (Map.Entry<UUID, Integer> entry : killStreaks.entrySet()) {
            if (entry.getValue() > maxStreak && entry.getValue() >= minStreak) {
                maxStreak = entry.getValue();
                newStrongest = entry.getKey();
            }
        }

        // FIX: use null-safe comparison so we catch the "first assignment from null" case
        boolean changed = (newStrongest == null) != (strongestManUUID == null)
                || (newStrongest != null && !newStrongest.equals(strongestManUUID));

        if (changed) {
            UUID oldStrongest = strongestManUUID;
            strongestManUUID = newStrongest;

            if (newStrongest != null) {
                Player newPlayer = Bukkit.getPlayer(newStrongest);
                // FIX: broadcast regardless of online status; give items only when online
                String name = Bukkit.getOfflinePlayer(newStrongest).getName();
                Bukkit.broadcastMessage(ChatColor.RED + "★ NEW STRONGEST MAN: " + (name != null ? name : "Unknown")
                        + " (Kill Streak: " + maxStreak + ") ★");
                if (newPlayer != null) {
                    giveStrongestManItems(newPlayer);
                    newPlayer.sendMessage(ChatColor.RED + "You are now the Strongest Man! Crouch + Punch for Warden Blast.");
                    newPlayer.sendTitle(ChatColor.RED + "STRONGEST MAN", ChatColor.GRAY + "Streak: " + maxStreak, 10, 60, 20);
                }
            }

            if (oldStrongest != null) {
                Player oldPlayer = Bukkit.getPlayer(oldStrongest);
                if (oldPlayer != null) {
                    oldPlayer.sendMessage(ChatColor.RED + "You are no longer the Strongest Man.");
                }
            }
        }
    }

    private void giveStrongestManItems(Player player) {
        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta swordMeta = sword.getItemMeta();
        swordMeta.setDisplayName(ChatColor.RED + "" + ChatColor.BOLD + "Champion's Blade");
        sword.addEnchantment(Enchantment.SHARPNESS, 5);
        sword.addEnchantment(Enchantment.UNBREAKING, 3);
        sword.setItemMeta(swordMeta);

        ItemStack axe = new ItemStack(Material.NETHERITE_AXE);
        ItemMeta axeMeta = axe.getItemMeta();
        axeMeta.setDisplayName(ChatColor.RED + "" + ChatColor.BOLD + "Champion's Axe");
        axe.addEnchantment(Enchantment.SHARPNESS, 5);
        axe.addEnchantment(Enchantment.UNBREAKING, 3);
        axe.setItemMeta(axeMeta);

        player.getInventory().addItem(sword, axe);
    }

    private void updateNameColors() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            String prefix = getPlayerPrefix(player.getUniqueId());
            player.setPlayerListName(prefix + player.getName());
            player.setDisplayName(prefix + player.getName() + ChatColor.RESET);
        }
    }

    /** FIX: null-safe equals — uuid.equals(null) throws NPE; use Objects.equals instead */
    public String getPlayerPrefix(UUID uuid) {
        StringBuilder prefix = new StringBuilder();
        if (Objects.equals(uuid, kingUUID))         prefix.append(ChatColor.BLACK).append(ChatColor.BOLD).append("[KING] ");
        if (Objects.equals(uuid, richestManUUID))   prefix.append(ChatColor.GOLD).append("[RICHEST] ");
        if (Objects.equals(uuid, strongestManUUID)) prefix.append(ChatColor.RED).append("[STRONGEST] ");
        if (Objects.equals(uuid, maceHolderUUID))   prefix.append(ChatColor.LIGHT_PURPLE).append("[MACE] ");
        return prefix.length() > 0 ? prefix.toString() : ChatColor.WHITE.toString();
    }

    /**
     * Called from KillListener for each kill (once, or 3× for Strongest Man victim).
     * FIX: king title now transfers to the killer, not just cleared.
     */
    public void onKill(UUID killer, UUID victim) {
        // Increment killer streak and total kills
        killStreaks.put(killer, killStreaks.getOrDefault(killer, 0) + 1);
        totalKills.put(killer, totalKills.getOrDefault(killer, 0) + 1);
        // Reset victim streak
        killStreaks.put(victim, 0);

        // FIX: null-safe king check, and transfer title to killer instead of voiding it
        if (kingUUID != null && victim.equals(kingUUID)) {
            Player killerPlayer = Bukkit.getPlayer(killer);
            String killerName = killerPlayer != null ? killerPlayer.getName()
                    : (Bukkit.getOfflinePlayer(killer).getName() != null ? Bukkit.getOfflinePlayer(killer).getName() : "Unknown");

            Bukkit.broadcastMessage(ChatColor.GOLD + "★ " + killerName + " has slain the KING and takes the Crown! ★");

            // FIX: transfer the King title to the killer
            crownPlayer(killer);

            if (killerPlayer != null) {
                killerPlayer.sendTitle(ChatColor.GOLD + "LONG LIVE THE KING!", ChatColor.YELLOW + "You are now the King!", 10, 70, 20);
                killerPlayer.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 30, 1));
                killerPlayer.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20 * 30, 1));
            }
        }

        // FIX: update strongest man every kill (not just on changes)
        updateStrongestMan();
    }

    public void onDeath(UUID victim) {
        killStreaks.put(victim, 0);
        // If strongest man dies, re-evaluate
        if (Objects.equals(victim, strongestManUUID)) {
            updateStrongestMan();
        }
    }

    // ---- Getters / setters ----
    public UUID getKingUUID()         { return kingUUID; }
    public UUID getRichestManUUID()   { return richestManUUID; }
    public UUID getStrongestManUUID() { return strongestManUUID; }
    public UUID getMaceHolderUUID()   { return maceHolderUUID; }

    public void setKing(UUID uuid) { this.kingUUID = uuid; }

    public void setMaceHolder(UUID uuid) {
        this.maceHolderUUID = uuid;
        if (uuid != null) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                Bukkit.broadcastMessage(ChatColor.LIGHT_PURPLE + "★ " + p.getName() + " now holds the legendary MACE! ★");
            }
        }
    }

    /** FIX: null-safe boolean checks */
    public boolean isKing(UUID uuid)         { return uuid != null && uuid.equals(kingUUID); }
    public boolean isRichestMan(UUID uuid)   { return uuid != null && uuid.equals(richestManUUID); }
    public boolean isStrongestMan(UUID uuid) { return uuid != null && uuid.equals(strongestManUUID); }
    public boolean isMaceHolder(UUID uuid)   { return uuid != null && uuid.equals(maceHolderUUID); }

    public int getKillStreak(UUID uuid) { return killStreaks.getOrDefault(uuid, 0); }
    public int getTotalKills(UUID uuid) { return totalKills.getOrDefault(uuid, 0); }

    public Map<UUID, Integer> getKillStreaks() { return killStreaks; }

    public List<String> getTitleList() {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.GOLD + "===== CURRENT TITLES =====");

        if (kingUUID != null) {
            String name = Bukkit.getOfflinePlayer(kingUUID).getName();
            lines.add(ChatColor.BLACK + "" + ChatColor.BOLD + "♔ KING: " + ChatColor.WHITE + (name != null ? name : "Unknown"));
        } else {
            lines.add(ChatColor.BLACK + "" + ChatColor.BOLD + "♔ KING: " + ChatColor.GRAY + "Not yet assigned");
        }

        if (richestManUUID != null) {
            String name = Bukkit.getOfflinePlayer(richestManUUID).getName();
            double bal = plugin.getEconomyManager().getBalance(richestManUUID);
            lines.add(ChatColor.GOLD + "$ RICHEST: " + ChatColor.WHITE + (name != null ? name : "Unknown")
                    + ChatColor.GRAY + " (" + plugin.getEconomyManager().formatMoney(bal) + ")");
        }

        if (strongestManUUID != null) {
            String name = Bukkit.getOfflinePlayer(strongestManUUID).getName();
            int streak = getKillStreak(strongestManUUID);
            lines.add(ChatColor.RED + "⚔ STRONGEST: " + ChatColor.WHITE + (name != null ? name : "Unknown")
                    + ChatColor.GRAY + " (streak: " + streak + ")");
        }

        if (maceHolderUUID != null) {
            String name = Bukkit.getOfflinePlayer(maceHolderUUID).getName();
            lines.add(ChatColor.LIGHT_PURPLE + "◆ MACE HOLDER: " + ChatColor.WHITE + (name != null ? name : "Unknown"));
        }

        lines.add(ChatColor.GOLD + "==========================");
        return lines;
    }

    public boolean isGameStarted() { return kingAssigned; }
    public long getGameStartTime() { return gameStartTime; }
}
