package com.serverPlugin;

import com.serverPlugin.commands.*;
import com.serverPlugin.listeners.*;
import com.serverPlugin.managers.*;
import org.bukkit.plugin.java.JavaPlugin;

public class ServerPlugin extends JavaPlugin {

    private static ServerPlugin instance;

    private EconomyManager economyManager;
    private KitManager kitManager;
    private TitleManager titleManager;
    private PenaltyManager penaltyManager;
    private ShopManager shopManager;
    private TradeManager tradeManager;
    private MapManager mapManager;
    private AbilityManager abilityManager;
    private SidebarManager sidebarManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        // Initialize managers
        economyManager = new EconomyManager(this);
        kitManager = new KitManager(this);
        titleManager = new TitleManager(this);
        penaltyManager = new PenaltyManager(this);
        shopManager = new ShopManager(this);
        tradeManager = new TradeManager(this);
        mapManager = new MapManager(this);
        abilityManager = new AbilityManager(this);
        sidebarManager = new SidebarManager(this);

        // Register commands
        getCommand("kit").setExecutor(new KitCommand(this));
        getCommand("shop").setExecutor(new ShopCommand(this));
        getCommand("sell").setExecutor(new SellCommand(this));
        getCommand("pay").setExecutor(new PayCommand(this));
        getCommand("bal").setExecutor(new BalanceCommand(this));
        getCommand("trade").setExecutor(new TradeCommand(this));
        getCommand("titles").setExecutor(new TitlesCommand(this));
        getCommand("map").setExecutor(new MapCommand(this));
        getCommand("king").setExecutor(new KingCommand(this));
        getCommand("richest").setExecutor(new RichestCommand(this));
        getCommand("warden").setExecutor(new WardenCommand(this));
        getCommand("setspawnshop").setExecutor(new SetSpawnShopCommand(this));
        getCommand("reloadplugin").setExecutor(new ReloadCommand(this));
        getCommand("escape").setExecutor(new com.serverPlugin.commands.EscapeCommand(this));
        getCommand("streaks").setExecutor(new com.serverPlugin.commands.StreaksCommand(this));

        // Register listeners
        getServer().getPluginManager().registerEvents(new PlayerDeathListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        getServer().getPluginManager().registerEvents(new ChamberListener(this), this);
        getServer().getPluginManager().registerEvents(new KillListener(this), this);
        getServer().getPluginManager().registerEvents(new AbilityListener(this), this);
        getServer().getPluginManager().registerEvents(new MaceListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatFormatListener(this), this);
        getServer().getPluginManager().registerEvents(new ShopInventoryListener(this), this);

        // Start title update tasks
        titleManager.startTasks();
        sidebarManager.startTask();
        mapManager.startMapTask();

        // Set world border
        setupWorldBorder();

        // Spawn the one Mace
        kitManager.spawnMace();

        getLogger().info("ServerPlugin enabled successfully!");
    }

    @Override
    public void onDisable() {
        economyManager.saveData();
        titleManager.saveData();
        kitManager.saveData();
        getLogger().info("ServerPlugin disabled. Data saved.");
    }

    private void setupWorldBorder() {
        int size = getConfig().getInt("world.size", 15000);
        getServer().getWorlds().forEach(world -> {
            world.getWorldBorder().setSize(size * 2);
            world.getWorldBorder().setCenter(0, 0);
        });
    }

    public static ServerPlugin getInstance() { return instance; }
    public EconomyManager getEconomyManager() { return economyManager; }
    public KitManager getKitManager() { return kitManager; }
    public TitleManager getTitleManager() { return titleManager; }
    public PenaltyManager getPenaltyManager() { return penaltyManager; }
    public ShopManager getShopManager() { return shopManager; }
    public TradeManager getTradeManager() { return tradeManager; }
    public MapManager getMapManager() { return mapManager; }
    public AbilityManager getAbilityManager() { return abilityManager; }
    public SidebarManager getSidebarManager() { return sidebarManager; }
}
