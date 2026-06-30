package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class EconomyManager {

    private final ServerPlugin plugin;
    private final Map<UUID, Double> balances = new HashMap<>();
    private File dataFile;
    private FileConfiguration dataConfig;

    public EconomyManager(ServerPlugin plugin) {
        this.plugin = plugin;
        loadData();
    }

    private void loadData() {
        dataFile = new File(plugin.getDataFolder(), "economy.yml");
        if (!dataFile.exists()) {
            dataFile.getParentFile().mkdirs();
            try { dataFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        if (dataConfig.contains("balances")) {
            for (String key : dataConfig.getConfigurationSection("balances").getKeys(false)) {
                balances.put(UUID.fromString(key), dataConfig.getDouble("balances." + key));
            }
        }
    }

    public void saveData() {
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) {
            dataConfig.set("balances." + entry.getKey().toString(), entry.getValue());
        }
        try { dataConfig.save(dataFile); } catch (IOException e) { e.printStackTrace(); }
    }

    public double getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, 500.0); // Starting balance
    }

    public double getBalance(Player player) {
        return getBalance(player.getUniqueId());
    }

    public void setBalance(UUID uuid, double amount) {
        balances.put(uuid, Math.max(0, amount));
    }

    public boolean deposit(UUID uuid, double amount) {
        if (amount <= 0) return false;
        balances.put(uuid, getBalance(uuid) + amount);
        return true;
    }

    public boolean withdraw(UUID uuid, double amount) {
        if (amount <= 0) return false;
        double current = getBalance(uuid);
        if (current < amount) return false;
        balances.put(uuid, current - amount);
        return true;
    }

    public boolean has(UUID uuid, double amount) {
        return getBalance(uuid) >= amount;
    }

    /** Steal kill-steal percentage from victim, give to killer */
    public double applyKillSteal(UUID killer, UUID victim) {
        double victimBal = getBalance(victim);
        double percent = plugin.getConfig().getDouble("economy.kill-steal-percent", 15) / 100.0;
        double stolen = Math.round(victimBal * percent * 100.0) / 100.0;
        withdraw(victim, stolen);
        deposit(killer, stolen);
        return stolen;
    }

    /** Called when Richest Man is killed - steal 50% of their money */
    public double applyRichestKillSteal(UUID killer, UUID richest) {
        double richestBal = getBalance(richest);
        double percent = plugin.getConfig().getDouble("economy.richest-kill-steal", 50) / 100.0;
        double stolen = Math.round(richestBal * percent * 100.0) / 100.0;
        withdraw(richest, stolen);
        deposit(killer, stolen);
        return stolen;
    }

    /** Give richest man their reward */
    public void rewardRichestMan(UUID uuid) {
        double reward = plugin.getConfig().getDouble("economy.richest-reward", 1000);
        deposit(uuid, reward);
    }

    /** Get the player with the most money */
    public UUID getRichestPlayer() {
        return balances.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    /** Get sorted leaderboard */
    public List<Map.Entry<UUID, Double>> getLeaderboard() {
        List<Map.Entry<UUID, Double>> list = new ArrayList<>(balances.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        return list;
    }

    public void initPlayer(UUID uuid) {
        if (!balances.containsKey(uuid)) {
            balances.put(uuid, 500.0);
        }
    }

    public String formatMoney(double amount) {
        return String.format("$%.2f", amount);
    }
}
