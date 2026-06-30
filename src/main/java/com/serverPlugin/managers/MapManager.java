package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.map.*;
import org.bukkit.scheduler.BukkitRunnable;

import java.awt.*;
import java.awt.Color;
import java.util.List;
import java.util.UUID;

public class MapManager {

    private final ServerPlugin plugin;
    private MapView serverMap;

    public MapManager(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    public void startMapTask() {
        // Create or find the server map
        createServerMap();

        // Update map render every 2 seconds
        new BukkitRunnable() {
            @Override
            public void run() {
                if (serverMap != null) {
                    serverMap.getRenderers().clear();
                    serverMap.addRenderer(new PlayerTrackingRenderer());
                }
            }
        }.runTaskTimer(plugin, 20L * 2, 20L * 2);
    }

    private void createServerMap() {
        World world = Bukkit.getWorlds().get(0);
        serverMap = Bukkit.createMap(world);
        serverMap.setScale(MapView.Scale.FARTHEST); // Largest scale to show the whole world
        serverMap.setUnlimitedTracking(true);
        serverMap.setTrackingPosition(false);
        serverMap.setCenterX(0);
        serverMap.setCenterZ(0);
        serverMap.getRenderers().clear();
        serverMap.addRenderer(new PlayerTrackingRenderer());
    }

    /** Give the tracking map to a player */
    public void giveMapToPlayer(Player player) {
        if (serverMap == null) createServerMap();

        org.bukkit.inventory.ItemStack map = new org.bukkit.inventory.ItemStack(Material.FILLED_MAP);
        org.bukkit.inventory.meta.MapMeta meta = (org.bukkit.inventory.meta.MapMeta) map.getItemMeta();
        meta.setMapView(serverMap);
        meta.setDisplayName(ChatColor.AQUA + "" + ChatColor.BOLD + "★ Server Tracker Map ★");
        java.util.List<String> lore = new java.util.ArrayList<>();
        lore.add(ChatColor.GRAY + "Shows all players on the server");
        lore.add(ChatColor.YELLOW + "Color indicates their title:");
        lore.add(ChatColor.BLACK + "■" + ChatColor.WHITE + " King");
        lore.add(ChatColor.GOLD + "■" + ChatColor.WHITE + " Richest Man");
        lore.add(ChatColor.RED + "■" + ChatColor.WHITE + " Strongest Man");
        lore.add(ChatColor.LIGHT_PURPLE + "■" + ChatColor.WHITE + " Mace Holder");
        meta.setLore(lore);
        map.setItemMeta(meta);

        player.getInventory().addItem(map);
        player.sendMessage(ChatColor.AQUA + "You received a Server Tracker Map!");
    }

    // ---- Custom renderer that shows all players ----
    public class PlayerTrackingRenderer extends MapRenderer {

        public PlayerTrackingRenderer() {
            super(false); // Not context-sensitive
        }

        @Override
        public void render(MapView map, MapCanvas canvas, Player player) {
            World world = Bukkit.getWorlds().get(0);
            int worldSize = plugin.getConfig().getInt("world.size", 15000);

            // Black background
            for (int x = 0; x < 128; x++) {
                for (int y = 0; y < 128; y++) {
                    canvas.setPixel(x, y, MapPalette.matchColor(Color.BLACK));
                }
            }

            // Draw grid lines
            for (int i = 0; i < 128; i += 16) {
                for (int j = 0; j < 128; j++) {
                    canvas.setPixel(i, j, MapPalette.matchColor(new Color(30, 30, 30)));
                    canvas.setPixel(j, i, MapPalette.matchColor(new Color(30, 30, 30)));
                }
            }

            // Center cross
            for (int i = 60; i < 68; i++) {
                canvas.setPixel(64, i, MapPalette.matchColor(Color.WHITE));
                canvas.setPixel(i, 64, MapPalette.matchColor(Color.WHITE));
            }

            // Draw each player as a colored dot
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getWorld() != world) continue;

                double px = p.getLocation().getX();
                double pz = p.getLocation().getZ();

                // Map world coords to 0-128 canvas coords
                int mx = (int) ((px / worldSize + 0.5) * 127);
                int mz = (int) ((pz / worldSize + 0.5) * 127);

                mx = Math.max(0, Math.min(127, mx));
                mz = Math.max(0, Math.min(127, mz));

                Color dotColor = getPlayerColor(p);
                byte colorCode = MapPalette.matchColor(dotColor);

                // Draw 3x3 dot for better visibility
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int fx = mx + dx;
                        int fz = mz + dz;
                        if (fx >= 0 && fx < 128 && fz >= 0 && fz < 128) {
                            canvas.setPixel(fx, fz, colorCode);
                        }
                    }
                }

                // Draw player name (first 3 chars) near the dot
                String label = p.getName().substring(0, Math.min(3, p.getName().length()));
                canvas.drawText(mx + 3, mz - 4, MinecraftFont.Font, label);
            }

            // Draw border
            for (int i = 0; i < 128; i++) {
                canvas.setPixel(0, i, MapPalette.matchColor(Color.RED));
                canvas.setPixel(127, i, MapPalette.matchColor(Color.RED));
                canvas.setPixel(i, 0, MapPalette.matchColor(Color.RED));
                canvas.setPixel(i, 127, MapPalette.matchColor(Color.RED));
            }
        }

        private Color getPlayerColor(Player p) {
            TitleManager titles = plugin.getTitleManager();
            UUID uuid = p.getUniqueId();

            if (titles.isKing(uuid)) return Color.WHITE;
            if (titles.isRichestMan(uuid)) return Color.YELLOW;
            if (titles.isStrongestMan(uuid)) return Color.RED;
            if (titles.isMaceHolder(uuid)) return new Color(150, 0, 255);
            return Color.CYAN;
        }
    }

    public MapView getServerMap() { return serverMap; }
}
