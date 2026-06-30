package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class PenaltyManager {

    private final ServerPlugin plugin;
    private final Map<UUID, Location> chamberLocations = new HashMap<>();
    private final Set<UUID> playersInChamber = new HashSet<>();

    // Master chamber area — bedrock boxes built here, one per player slot
    private Location chamberBase;

    public PenaltyManager(ServerPlugin plugin) {
        this.plugin = plugin;
        // Default chamber base - below spawn
        World w = Bukkit.getWorlds().get(0);
        chamberBase = new Location(w, 1000, 5, 1000);
    }

    public void setChamberBase(Location loc) {
        this.chamberBase = loc;
    }

    /** Called when a player dies — places them in a bedrock chamber */
    public void imprisonPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        int index = chamberLocations.size();

        // Calculate individual chamber location (spaced 10 blocks apart)
        Location chamberLoc = chamberBase.clone().add(index * 10, 0, 0);
        chamberLocations.put(uuid, chamberLoc);
        playersInChamber.add(uuid);

        buildChamber(chamberLoc);

        // Teleport player to chamber after respawn (next tick)
        new BukkitRunnable() {
            @Override
            public void run() {
                Location inside = chamberLoc.clone().add(1, 1, 1);
                inside.setWorld(chamberLoc.getWorld());
                player.teleport(inside);
                double cost = plugin.getConfig().getDouble("economy.death-penalty", 500);
                player.sendMessage(ChatColor.RED + "" + ChatColor.BOLD + "You have died and been imprisoned!");
                player.sendMessage(ChatColor.YELLOW + "Pay " + plugin.getEconomyManager().formatMoney(cost)
                        + " to escape the chamber.");
                player.sendMessage(ChatColor.YELLOW + "Use /pay <server> " + (int) cost + " to escape (or run /escape)");
                player.sendTitle(ChatColor.RED + "IMPRISONED", ChatColor.YELLOW + "Pay to escape!", 10, 60, 20);
            }
        }.runTaskLater(plugin, 5L);
    }

    /** Try to free player from chamber if they can pay */
    public boolean tryEscape(Player player) {
        UUID uuid = player.getUniqueId();
        if (!playersInChamber.contains(uuid)) {
            player.sendMessage(ChatColor.RED + "You are not in a prison chamber.");
            return false;
        }

        double cost = plugin.getConfig().getDouble("economy.death-penalty", 500);
        if (!plugin.getEconomyManager().has(uuid, cost)) {
            player.sendMessage(ChatColor.RED + "You need " + plugin.getEconomyManager().formatMoney(cost)
                    + " to escape. You have " + plugin.getEconomyManager().formatMoney(plugin.getEconomyManager().getBalance(uuid)));
            return false;
        }

        plugin.getEconomyManager().withdraw(uuid, cost);
        freePlayer(player);
        return true;
    }

    public void freePlayer(Player player) {
        UUID uuid = player.getUniqueId();
        playersInChamber.remove(uuid);

        Location chamberLoc = chamberLocations.remove(uuid);
        if (chamberLoc != null) {
            removeChamber(chamberLoc);
        }

        // Teleport to world spawn
        player.teleport(player.getWorld().getSpawnLocation());
        player.sendMessage(ChatColor.GREEN + "You have been freed from the chamber!");
        player.sendTitle(ChatColor.GREEN + "FREED!", "", 5, 30, 10);
    }

    private void buildChamber(Location base) {
        World w = base.getWorld();
        int size = plugin.getConfig().getInt("chamber.size", 5);

        // Build a 5x5x5 bedrock box
        for (int x = 0; x <= size; x++) {
            for (int y = 0; y <= size; y++) {
                for (int z = 0; z <= size; z++) {
                    boolean isWall = (x == 0 || x == size || y == 0 || y == size || z == 0 || z == size);
                    if (isWall) {
                        Block block = w.getBlockAt(base.getBlockX() + x, base.getBlockY() + y, base.getBlockZ() + z);
                        block.setType(Material.BEDROCK);
                    }
                }
            }
        }

        // Add some lighting inside
        Block light = w.getBlockAt(base.getBlockX() + 2, base.getBlockY() + 3, base.getBlockZ() + 2);
        light.setType(Material.SEA_LANTERN);

        // Add a sign
        Location signLoc = base.clone().add(2, 1, 0);
        Block sign = w.getBlockAt(signLoc);
        sign.setType(Material.OAK_SIGN);
    }

    private void removeChamber(Location base) {
        World w = base.getWorld();
        int size = plugin.getConfig().getInt("chamber.size", 5);

        for (int x = 0; x <= size; x++) {
            for (int y = 0; y <= size; y++) {
                for (int z = 0; z <= size; z++) {
                    Block block = w.getBlockAt(base.getBlockX() + x, base.getBlockY() + y, base.getBlockZ() + z);
                    if (block.getType() == Material.BEDROCK || block.getType() == Material.SEA_LANTERN) {
                        block.setType(Material.AIR);
                    }
                }
            }
        }
    }

    public boolean isInChamber(UUID uuid) { return playersInChamber.contains(uuid); }
    public double getEscapeCost() { return plugin.getConfig().getDouble("economy.death-penalty", 500); }
    public Set<UUID> getPlayersInChamber() { return playersInChamber; }
}
