package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class KitManager {

    private final ServerPlugin plugin;
    private final Map<String, Kit> kits = new LinkedHashMap<>();
    private final Map<UUID, Set<String>> purchasedKits = new HashMap<>();
    private final Map<UUID, Long> kitCooldowns = new HashMap<>();
    private File dataFile;
    private FileConfiguration dataConfig;
    private NamespacedKey maceKey;
    private static final long KIT_COOLDOWN_MS = 5 * 60 * 1000; // 5 minutes

    public KitManager(ServerPlugin plugin) {
        this.plugin = plugin;
        this.maceKey = new NamespacedKey(plugin, "legendary_mace");
        defineKits();
        loadData();
    }

    private void defineKits() {
        // Basic Kit - Free
        Kit basic = new Kit("basic", "Basic Starter Kit", 0);
        basic.addArmor(Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE,
                       Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS);
        basic.addWeapon(Material.DIAMOND_SWORD, "Starter Sword");
        basic.addTool(Material.DIAMOND_PICKAXE);
        basic.addEnchant(Enchantment.PROTECTION, 2);
        basic.addEnchant(Enchantment.SHARPNESS, 2);
        kits.put("basic", basic);

        // Warrior Kit - $500
        Kit warrior = new Kit("warrior", "Warrior Kit", 500);
        warrior.addArmor(Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE,
                         Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS);
        warrior.addWeapon(Material.NETHERITE_SWORD, "Warrior Blade");
        warrior.addEnchant(Enchantment.PROTECTION, 4);
        warrior.addEnchant(Enchantment.SHARPNESS, 4);
        warrior.addEnchant(Enchantment.FIRE_ASPECT, 2);
        kits.put("warrior", warrior);

        // Archer Kit - $400
        Kit archer = new Kit("archer", "Archer Kit", 400);
        archer.addArmor(Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE,
                        Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS);
        archer.addWeapon(Material.BOW, "Sniper Bow");
        archer.addItem(new ItemStack(Material.ARROW, 64));
        archer.addItem(new ItemStack(Material.ARROW, 64));
        archer.addEnchant(Enchantment.POWER, 4);
        archer.addEnchant(Enchantment.FLAME, 1);
        archer.addEnchant(Enchantment.INFINITY, 1);
        archer.addEnchant(Enchantment.PROTECTION, 2);
        kits.put("archer", archer);

        // Miner Kit - $300
        Kit miner = new Kit("miner", "Miner Kit", 300);
        miner.addArmor(Material.IRON_HELMET, Material.IRON_CHESTPLATE,
                       Material.IRON_LEGGINGS, Material.IRON_BOOTS);
        miner.addTool(Material.DIAMOND_PICKAXE);
        miner.addTool(Material.DIAMOND_SHOVEL);
        miner.addTool(Material.DIAMOND_AXE);
        miner.addItem(new ItemStack(Material.TORCH, 64));
        miner.addItem(new ItemStack(Material.BREAD, 32));
        miner.addEnchant(Enchantment.EFFICIENCY, 4);
        miner.addEnchant(Enchantment.FORTUNE, 3);
        kits.put("miner", miner);

        // Medic Kit - $350
        Kit medic = new Kit("medic", "Medic Kit", 350);
        medic.addArmor(Material.GOLDEN_HELMET, Material.DIAMOND_CHESTPLATE,
                       Material.DIAMOND_LEGGINGS, Material.GOLDEN_BOOTS);
        medic.addItem(new ItemStack(Material.GOLDEN_APPLE, 8));
        medic.addItem(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 2));
        medic.addItem(new ItemStack(Material.POTION, 4)); // Splash heal potions added dynamically
        medic.addWeapon(Material.DIAMOND_SWORD, "Medic Blade");
        medic.addEnchant(Enchantment.PROTECTION, 3);
        kits.put("medic", medic);

        // Ninja Kit - $450
        Kit ninja = new Kit("ninja", "Ninja Kit", 450);
        ninja.addArmor(Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE,
                       Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS);
        ninja.addWeapon(Material.STONE_SWORD, "Shadow Blade");
        ninja.addItem(new ItemStack(Material.ENDER_PEARL, 16));
        ninja.addItem(new ItemStack(Material.POTION, 4));
        ninja.addEnchant(Enchantment.SHARPNESS, 5);
        ninja.addEnchant(Enchantment.KNOCKBACK, 2);
        ninja.addEnchant(Enchantment.FEATHER_FALLING, 4);
        ninja.addEnchant(Enchantment.DEPTH_STRIDER, 3);
        kits.put("ninja", ninja);
    }

    private void loadData() {
        dataFile = new File(plugin.getDataFolder(), "kits.yml");
        if (!dataFile.exists()) {
            dataFile.getParentFile().mkdirs();
            try { dataFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        if (dataConfig.contains("purchased")) {
            for (String key : dataConfig.getConfigurationSection("purchased").getKeys(false)) {
                List<String> kitList = dataConfig.getStringList("purchased." + key);
                purchasedKits.put(UUID.fromString(key), new HashSet<>(kitList));
            }
        }
    }

    public void saveData() {
        purchasedKits.forEach((uuid, kits) ->
                dataConfig.set("purchased." + uuid.toString(), new ArrayList<>(kits)));
        try { dataConfig.save(dataFile); } catch (IOException e) { e.printStackTrace(); }
    }

    public void giveBasicKit(Player player) {
        Kit kit = kits.get("basic");
        if (kit != null) kit.give(player);
    }

    public boolean purchaseAndGiveKit(Player player, String kitName) {
        Kit kit = kits.get(kitName.toLowerCase());
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Unknown kit: " + kitName);
            return false;
        }

        UUID uuid = player.getUniqueId();

        if (kit.getPrice() > 0) {
            // Check cooldown
            if (kitCooldowns.containsKey(uuid)) {
                long remaining = KIT_COOLDOWN_MS - (System.currentTimeMillis() - kitCooldowns.get(uuid));
                if (remaining > 0) {
                    player.sendMessage(ChatColor.RED + "Kit cooldown: " + (remaining / 1000) + "s remaining.");
                    return false;
                }
            }

            if (!plugin.getEconomyManager().withdraw(uuid, kit.getPrice())) {
                player.sendMessage(ChatColor.RED + "You need " + plugin.getEconomyManager().formatMoney(kit.getPrice()) + " to buy this kit!");
                return false;
            }

            purchasedKits.computeIfAbsent(uuid, k -> new HashSet<>()).add(kitName);
            kitCooldowns.put(uuid, System.currentTimeMillis());
        }

        kit.give(player);
        player.sendMessage(ChatColor.GREEN + "You received the " + ChatColor.YELLOW + kit.getDisplayName() + ChatColor.GREEN + " kit!");
        return true;
    }

    public void openKitShopMenu(Player player) {
        int size = (int) Math.ceil(kits.size() / 9.0) * 9;
        size = Math.max(9, Math.min(size, 54));
        Inventory inv = Bukkit.createInventory(null, size, ChatColor.DARK_PURPLE + "✦ Kit Shop ✦");

        int slot = 0;
        for (Kit kit : kits.values()) {
            ItemStack display = new ItemStack(kit.getDisplayItem());
            ItemMeta meta = display.getItemMeta();
            meta.setDisplayName(ChatColor.YELLOW + kit.getDisplayName());
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Price: " + (kit.getPrice() == 0 ? ChatColor.GREEN + "FREE" : ChatColor.GOLD + "$" + kit.getPrice()));
            lore.add("");
            lore.add(ChatColor.AQUA + "Click to purchase & equip");
            lore.add(ChatColor.DARK_GRAY + "Kit ID: " + kit.getId());
            meta.setLore(lore);
            display.setItemMeta(meta);
            inv.setItem(slot++, display);
        }

        player.openInventory(inv);
    }

    public Kit getKitBySlot(int slot) {
        List<Kit> kitList = new ArrayList<>(kits.values());
        if (slot < kitList.size()) return kitList.get(slot);
        return null;
    }

    /** Spawn the one legendary mace into the world at spawn */
    public void spawnMace() {
        // Check if a mace already exists
        if (dataConfig.getBoolean("mace-spawned", false)) return;

        World world = Bukkit.getWorlds().get(0);
        Location spawnLoc = world.getSpawnLocation().add(0, 2, 3);

        ItemStack mace = new ItemStack(Material.MACE);
        ItemMeta meta = mace.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "⚡ Legendary Mace ⚡");
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_PURPLE + "The one and only mace on this server");
        lore.add(ChatColor.GRAY + "Windburst III | Breach V | Unbreakable");
        lore.add(ChatColor.LIGHT_PURPLE + "Holder gets purple name tag");
        meta.setLore(lore);
        meta.setUnbreakable(true);
        // Store marker in NBT
        meta.getPersistentDataContainer().set(maceKey, PersistentDataType.BOOLEAN, true);
        mace.setItemMeta(meta);
        mace.addUnsafeEnchantment(Enchantment.WIND_BURST, 3);
        mace.addUnsafeEnchantment(Enchantment.BREACH, 5);

        world.dropItemNaturally(spawnLoc, mace);
        dataConfig.set("mace-spawned", true);
        saveData();

        plugin.getLogger().info("Legendary Mace spawned at world spawn!");
    }

    public boolean isLegendaryMace(ItemStack item) {
        if (item == null || item.getType() != Material.MACE) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.getPersistentDataContainer().has(maceKey, PersistentDataType.BOOLEAN);
    }

    public Map<String, Kit> getKits() { return kits; }

    // ---- Inner Kit class ----
    public static class Kit {
        private final String id;
        private final String displayName;
        private final double price;
        private Material displayItem = Material.CHEST;
        private final List<ItemStack> items = new ArrayList<>();
        private Material[] armorPieces;
        private final Map<Enchantment, Integer> globalEnchants = new HashMap<>();

        public Kit(String id, String displayName, double price) {
            this.id = id;
            this.displayName = displayName;
            this.price = price;
        }

        public void addArmor(Material helm, Material chest, Material legs, Material boots) {
            armorPieces = new Material[]{helm, chest, legs, boots};
            displayItem = chest;
        }

        public void addWeapon(Material mat, String name) {
            ItemStack weapon = new ItemStack(mat);
            ItemMeta meta = weapon.getItemMeta();
            if (meta != null) { meta.setDisplayName(ChatColor.YELLOW + name); weapon.setItemMeta(meta); }
            items.add(weapon);
        }

        public void addTool(Material mat) { items.add(new ItemStack(mat)); }
        public void addItem(ItemStack item) { items.add(item); }
        public void addEnchant(Enchantment ench, int level) { globalEnchants.put(ench, level); }

        public void give(Player player) {
            PlayerInventory inv = player.getInventory();

            if (armorPieces != null) {
                inv.setHelmet(enchant(new ItemStack(armorPieces[0]), Enchantment.PROTECTION));
                inv.setChestplate(enchant(new ItemStack(armorPieces[1]), Enchantment.PROTECTION));
                inv.setLeggings(enchant(new ItemStack(armorPieces[2]), Enchantment.PROTECTION));
                inv.setBoots(enchant(new ItemStack(armorPieces[3]), Enchantment.PROTECTION , Enchantment.FEATHER_FALLING));
            }

            for (ItemStack item : items) {
                ItemStack copy = item.clone();
                applyGlobalEnchants(copy);
                inv.addItem(copy);
            }

            player.sendMessage(ChatColor.GREEN + "Kit applied!");
        }

        private ItemStack enchant(ItemStack item, Enchantment... priorityEnchs) {
            for (Enchantment ench : priorityEnchs) {
                if (globalEnchants.containsKey(ench)) {
                    item.addUnsafeEnchantment(ench, globalEnchants.get(ench));
                }
            }
            return item;
        }

        private void applyGlobalEnchants(ItemStack item) {
            for (Map.Entry<Enchantment, Integer> e : globalEnchants.entrySet()) {
                if (e.getKey().canEnchantItem(item)) {
                    item.addUnsafeEnchantment(e.getKey(), e.getValue());
                }
            }
        }

        public String getId() { return id; }
        public String getDisplayName() { return displayName; }
        public double getPrice() { return price; }
        public Material getDisplayItem() { return displayItem; }
    }
}
