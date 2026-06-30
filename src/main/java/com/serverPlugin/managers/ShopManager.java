package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ShopManager {

    private final ServerPlugin plugin;
    private final Map<Material, Double> sellPrices = new LinkedHashMap<>();
    private Location shopLocation;
    private File shopFile;
    private FileConfiguration shopConfig;

    public ShopManager(ServerPlugin plugin) {
        this.plugin = plugin;
        loadShopData();
        setupDefaultPrices();
    }

    private void loadShopData() {
        shopFile = new File(plugin.getDataFolder(), "shop.yml");
        if (!shopFile.exists()) {
            shopFile.getParentFile().mkdirs();
            try { shopFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        shopConfig = YamlConfiguration.loadConfiguration(shopFile);

        if (shopConfig.contains("location")) {
            World w = Bukkit.getWorld(shopConfig.getString("location.world", "world"));
            if (w != null) {
                shopLocation = new Location(w,
                        shopConfig.getDouble("location.x"),
                        shopConfig.getDouble("location.y"),
                        shopConfig.getDouble("location.z"));
            }
        }

        if (shopConfig.contains("prices")) {
            for (String key : shopConfig.getConfigurationSection("prices").getKeys(false)) {
                try {
                    Material mat = Material.valueOf(key);
                    double price = shopConfig.getDouble("prices." + key);
                    sellPrices.put(mat, price);
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    private void setupDefaultPrices() {
        // Only set defaults if not loaded from file
        if (!sellPrices.isEmpty()) return;

        // Ores & Mining
        putIfAbsent(Material.DIAMOND, 150.0);
        putIfAbsent(Material.DIAMOND_ORE, 100.0);
        putIfAbsent(Material.DEEPSLATE_DIAMOND_ORE, 120.0);
        putIfAbsent(Material.EMERALD, 200.0);
        putIfAbsent(Material.EMERALD_ORE, 130.0);
        putIfAbsent(Material.GOLD_INGOT, 30.0);
        putIfAbsent(Material.IRON_INGOT, 10.0);
        putIfAbsent(Material.COAL, 5.0);
        putIfAbsent(Material.NETHERITE_INGOT, 500.0);
        putIfAbsent(Material.LAPIS_LAZULI, 8.0);
        putIfAbsent(Material.REDSTONE, 4.0);
        putIfAbsent(Material.QUARTZ, 6.0);
        putIfAbsent(Material.ANCIENT_DEBRIS, 300.0);

        // Food
        putIfAbsent(Material.BREAD, 3.0);
        putIfAbsent(Material.APPLE, 5.0);
        putIfAbsent(Material.GOLDEN_APPLE, 50.0);
        putIfAbsent(Material.COOKED_BEEF, 8.0);
        putIfAbsent(Material.COOKED_CHICKEN, 6.0);
        putIfAbsent(Material.CARROT, 2.0);
        putIfAbsent(Material.POTATO, 2.0);
        putIfAbsent(Material.WHEAT, 2.0);

        // Wood & Building
        putIfAbsent(Material.OAK_LOG, 3.0);
        putIfAbsent(Material.SPRUCE_LOG, 3.0);
        putIfAbsent(Material.BIRCH_LOG, 3.0);
        putIfAbsent(Material.JUNGLE_LOG, 4.0);
        putIfAbsent(Material.ACACIA_LOG, 3.0);
        putIfAbsent(Material.DARK_OAK_LOG, 4.0);
        putIfAbsent(Material.COBBLESTONE, 1.0);
        putIfAbsent(Material.STONE, 1.5);
        putIfAbsent(Material.OBSIDIAN, 15.0);

        // Mob drops
        putIfAbsent(Material.BONE, 4.0);
        putIfAbsent(Material.SPIDER_EYE, 5.0);
        putIfAbsent(Material.GUNPOWDER, 6.0);
        putIfAbsent(Material.ROTTEN_FLESH, 1.0);
        putIfAbsent(Material.BLAZE_ROD, 20.0);
        putIfAbsent(Material.ENDER_PEARL, 15.0);
        putIfAbsent(Material.GHAST_TEAR, 30.0);
        putIfAbsent(Material.WITHER_SKELETON_SKULL, 100.0);
        putIfAbsent(Material.SHULKER_SHELL, 80.0);

        // Nether
        putIfAbsent(Material.NETHERRACK, 0.5);
        putIfAbsent(Material.NETHER_WART, 10.0);
        putIfAbsent(Material.MAGMA_CREAM, 12.0);
        putIfAbsent(Material.SOUL_SAND, 3.0);

        savePrices();
    }

    private void putIfAbsent(Material mat, double price) {
        sellPrices.putIfAbsent(mat, price);
    }

    private void savePrices() {
        sellPrices.forEach((mat, price) -> shopConfig.set("prices." + mat.name(), price));
        try { shopConfig.save(shopFile); } catch (IOException e) { e.printStackTrace(); }
    }

    public void setShopLocation(Location loc) {
        this.shopLocation = loc;
        shopConfig.set("location.world", loc.getWorld().getName());
        shopConfig.set("location.x", loc.getX());
        shopConfig.set("location.y", loc.getY());
        shopConfig.set("location.z", loc.getZ());
        try { shopConfig.save(shopFile); } catch (IOException e) { e.printStackTrace(); }
    }

    public Location getShopLocation() { return shopLocation; }

    /** Open the sell GUI */
    public void openSellMenu(Player player) {
        int pages = (int) Math.ceil(sellPrices.size() / 45.0);
        openSellMenuPage(player, 1, pages);
    }

    public void openSellMenuPage(Player player, int page, int totalPages) {
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.GREEN + "✦ Sell Shop ✦ Page " + page + "/" + totalPages);

        List<Map.Entry<Material, Double>> entries = new ArrayList<>(sellPrices.entrySet());
        int start = (page - 1) * 45;
        int end = Math.min(start + 45, entries.size());

        for (int i = start; i < end; i++) {
            Map.Entry<Material, Double> entry = entries.get(i);
            ItemStack display = new ItemStack(entry.getKey());
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.YELLOW + entry.getKey().name().replace("_", " "));
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GREEN + "Sell price: " + ChatColor.GOLD + "$" + entry.getValue() + " each");
                lore.add(ChatColor.GRAY + "Left-click: Sell 1");
                lore.add(ChatColor.GRAY + "Right-click: Sell all in inventory");
                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            inv.setItem(i - start, display);
        }

        // Navigation
        if (page > 1) {
            ItemStack prev = new ItemStack(Material.ARROW);
            ItemMeta meta = prev.getItemMeta();
            meta.setDisplayName(ChatColor.YELLOW + "◀ Previous Page");
            prev.setItemMeta(meta);
            inv.setItem(45, prev);
        }

        if (page < totalPages) {
            ItemStack next = new ItemStack(Material.ARROW);
            ItemMeta meta = next.getItemMeta();
            meta.setDisplayName(ChatColor.YELLOW + "Next Page ▶");
            next.setItemMeta(meta);
            inv.setItem(53, next);
        }

        // Sell All button
        ItemStack sellAll = new ItemStack(Material.GOLD_INGOT);
        ItemMeta meta = sellAll.getItemMeta();
        meta.setDisplayName(ChatColor.GREEN + "" + ChatColor.BOLD + "SELL ALL");
        meta.setLore(Collections.singletonList(ChatColor.GRAY + "Sell all sellable items in your inventory"));
        sellAll.setItemMeta(meta);
        inv.setItem(49, sellAll);

        player.openInventory(inv);
    }

    /** Sell one of a specific item */
    public double sellItem(Player player, Material mat, int amount) {
        Double price = sellPrices.get(mat);
        if (price == null) {
            player.sendMessage(ChatColor.RED + "This item cannot be sold.");
            return 0;
        }

        PlayerInventory inv = player.getInventory();
        int available = 0;
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() == mat) available += item.getAmount();
        }

        int toSell = Math.min(amount, available);
        if (toSell <= 0) {
            player.sendMessage(ChatColor.RED + "You don't have any " + mat.name().replace("_", " ") + " to sell.");
            return 0;
        }

        // Remove items
        int remaining = toSell;
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() == mat && remaining > 0) {
                int take = Math.min(item.getAmount(), remaining);
                item.setAmount(item.getAmount() - take);
                remaining -= take;
            }
        }

        double earned = price * toSell;
        plugin.getEconomyManager().deposit(player.getUniqueId(), earned);
        player.sendMessage(ChatColor.GREEN + "Sold " + toSell + "x " + mat.name().replace("_", " ")
                + " for " + plugin.getEconomyManager().formatMoney(earned));
        return earned;
    }

    /** Sell all sellable items in inventory */
    public double sellAll(Player player) {
        double total = 0;
        PlayerInventory inv = player.getInventory();
        Map<Material, Integer> toSell = new HashMap<>();

        for (ItemStack item : inv.getContents()) {
            if (item != null && sellPrices.containsKey(item.getType())) {
                toSell.merge(item.getType(), item.getAmount(), Integer::sum);
            }
        }

        for (Map.Entry<Material, Integer> entry : toSell.entrySet()) {
            Double price = sellPrices.get(entry.getKey());
            if (price != null) {
                int count = entry.getValue();
                // Remove from inventory
                for (ItemStack item : inv.getContents()) {
                    if (item != null && item.getType() == entry.getKey()) {
                        item.setAmount(0);
                    }
                }
                double earned = price * count;
                total += earned;
            }
        }

        if (total > 0) {
            plugin.getEconomyManager().deposit(player.getUniqueId(), total);
            player.sendMessage(ChatColor.GREEN + "Sold all items for " + plugin.getEconomyManager().formatMoney(total) + "!");
        } else {
            player.sendMessage(ChatColor.YELLOW + "You have no sellable items.");
        }
        return total;
    }

    public Map<Material, Double> getSellPrices() { return sellPrices; }
    public Double getSellPrice(Material mat) { return sellPrices.get(mat); }
}
