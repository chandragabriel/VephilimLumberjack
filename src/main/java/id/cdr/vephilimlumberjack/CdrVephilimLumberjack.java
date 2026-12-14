package id.cdr.vephilimlumberjack;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class CdrVephilimLumberjack extends JavaPlugin {
    private NodeManager nodeManager;
    private CooldownManager cooldownManager;
    private TimberItem timberItem;
    private VisualManager visualManager;
    private final SessionManager sessions = new SessionManager();
    private org.bukkit.scheduler.BukkitTask sessionTicker;
    private boolean dataReady;
    private TimingPreview timingPreview;
    private int legacyTicks;
    private StationRegistry stations;
    private TimberSellNpcListener foreman;
    private SaleJournal saleJournal;
    SaleJournal saleJournal(){return saleJournal;}
    private int cleanupSeconds;
    private AdminMenu adminMenu;
    AdminMenu adminMenu(){return adminMenu;}

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!prepareData()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        reloadConfig();
        stations = new StationRegistry(getDataFolder().toPath());
        if (!loadStations()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        nodeManager = new NodeManager(this);
        cooldownManager = new CooldownManager(this);
        timberItem = new TimberItem(this);
        visualManager = new VisualManager(this);

        nodeManager.load();
        cooldownManager.load();
        dataReady = true;
        timingPreview = new TimingPreview(this);
        getServer().getPluginManager().registerEvents(timingPreview, this);
        sessionTicker = getServer().getScheduler().runTaskTimer(this, this::tickSessions, 1L, 1L);

        adminMenu=new AdminMenu(this);
        getServer().getPluginManager().registerEvents(adminMenu,this);
        LumberCommand lumberCommand = new LumberCommand(this);
        PluginCommand command = getCommand("lumber");
        if (command == null) {
            getLogger().severe("Command /lumber is missing from plugin.yml. Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        command.setExecutor(lumberCommand);
        command.setTabCompleter(lumberCommand);

        getServer().getPluginManager().registerEvents(new LumberListener(this), this);
        getServer().getPluginManager().registerEvents(new ProductionProtection(this),this);
        setupTimberSellerNpc();

        getLogger().info("CdrVephilimLumberjack v" + getPluginMeta().getVersion() + " enabled with " + nodeManager.size() + " node(s).");
    }

    @Override
    public void onDisable() {
        if (sessionTicker != null) sessionTicker.cancel();
        if(adminMenu!=null)adminMenu.closeAll();
        if (foreman != null) foreman.closeMenus();
        if (timingPreview != null) timingPreview.clear();
        sessions.clear();
        if (visualManager != null) getServer().getOnlinePlayers().forEach(visualManager::restoreAll);
        if (dataReady && nodeManager != null) nodeManager.save();
        if (dataReady && cooldownManager != null) cooldownManager.save();
    }

    public boolean reloadPlugin() {
        if (!prepareData() || !loadStations()) return false;
        if(adminMenu!=null)adminMenu.closeAll();
        if (foreman != null) foreman.closeMenus();
        timingPreview.clear();
        sessions.clear();
        getServer().getOnlinePlayers().forEach(visualManager::restoreAll);
        reloadConfig();
        nodeManager.load();
        cooldownManager.load();
        getServer().getOnlinePlayers().forEach(visualManager::reapplyActiveCooldowns);
        return true;
    }

    StationRegistry stations() { return stations; }

    private boolean loadStations() {
        try { stations.load(); return true; }
        catch (java.io.IOException | org.bukkit.configuration.InvalidConfigurationException ex) {
            getLogger().severe("Station data load failed: " + ex.getMessage());
            return false;
        }
    }

    private boolean prepareData() {
        try {
            if (ConfigMigration.migrate(getDataFolder().toPath())) {
                getLogger().info("Migrated config schema to 1; original files backed up in migration-backups.");
            }
            if(PlaytestSettings.migrate(getDataFolder().toPath()))getLogger().info("Applied RC10 playtest profile; previous config backed up.");
            return true;
        } catch (java.io.IOException | org.bukkit.configuration.InvalidConfigurationException ex) {
            getLogger().severe("Data validation/migration failed: " + ex.getMessage());
            return false;
        }
    }

    private void tickSessions() {
        timingPreview.tick();
        if (++legacyTicks < 20) return;
        legacyTicks = 0;
        long delay = Math.max(0L, getConfig().getLong("settings.hit-delay-ms", 650L));
        long timeout = Math.max(delay, getConfig().getLong("settings.progress-reset-ms", 5000L));
        sessions.expire(System.currentTimeMillis(), timeout);
        visualManager.tick();
        if(++cleanupSeconds>=60){cleanupSeconds=0;cooldownManager.pruneExpired();}
    }

    public SessionManager sessions() { return sessions; }
    TimingPreview timingPreview() { return timingPreview; }

    private void setupTimberSellerNpc() {
        try{saleJournal=new SaleJournal(getDataFolder().toPath());}
        catch(java.io.IOException ex){getLogger().severe("Foreman disabled: journal initialization failed: "+ex);return;}
        foreman = new TimberSellNpcListener(this,saleJournal);
        getServer().getPluginManager().registerEvents(foreman, this);
        getLogger().info("Lumberjack Foreman enabled; Vault provider resolved at interaction time.");
    }

    public NodeManager nodes() {
        return nodeManager;
    }

    public CooldownManager cooldowns() {
        return cooldownManager;
    }

    public TimberItem timber() {
        return timberItem;
    }

    public VisualManager visuals() {
        return visualManager;
    }

    public Material requiredTool() {
        Material material = Material.matchMaterial(getConfig().getString("settings.required-tool", "DIAMOND_AXE"));
        return material == null ? Material.DIAMOND_AXE : material;
    }

    public String message(String path, String fallback) {
        return color(getConfig().getString(path, fallback));
    }

    public String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
    }
}
