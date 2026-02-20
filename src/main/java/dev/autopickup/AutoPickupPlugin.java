package dev.autopickup;

import dev.autopickup.command.ApCommand;
import dev.autopickup.listener.AutoPickupListener;
import dev.autopickup.manager.*;
import dev.autopickup.model.PlayerData;
import dev.autopickup.util.PlaceholderHook;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public class AutoPickupPlugin extends JavaPlugin {

    private static AutoPickupPlugin instance;

    private LangManager       langManager;
    private PlayerDataManager playerDataManager;
    private AutoPickupManager autoPickupManager;
    private EffectManager     effectManager;

    private BukkitTask timerTask;
    private BukkitTask scanTask;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        langManager       = new LangManager(this);
        playerDataManager = new PlayerDataManager(this);
        effectManager     = new EffectManager(this);
        autoPickupManager = new AutoPickupManager(this);

        getServer().getPluginManager().registerEvents(new AutoPickupListener(this), this);

        ApCommand apCommand = new ApCommand(this);
        getCommand("ap").setExecutor(apCommand);
        getCommand("ap").setTabCompleter(apCommand);

        if (getConfig().getBoolean("placeholderapi.enabled", true)
                && getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderHook(this).register();
            getLogger().info("PlaceholderAPI hooked successfully!");
        }

        startTimerTask();
        startScanTask();

        getLogger().info("EpicAutoPickup v" + getDescription().getVersion()
                + " enabled! Language: " + getConfig().getString("language", "tr"));
    }

    @Override
    public void onDisable() {
        if (timerTask != null) timerTask.cancel();
        if (scanTask  != null) scanTask.cancel();
        playerDataManager.saveAll();
        getLogger().info("EpicAutoPickup disabled. All data saved.");
    }

    // ── BossBar + ActionBar updater (every second) ──────────────────────────
    private void startTimerTask() {
        int interval = getConfig().getInt("actionbar.update-interval", 20);
        timerTask = getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) {
                PlayerData data = playerDataManager.getData(player);
                if (!data.isApActive()) continue;

                // Expire check
                if (data.getRemainingSeconds() == 0) {
                    autoPickupManager.disableAp(player, true);
                    continue;
                }

                effectManager.updateBossBar(player, data);
                effectManager.sendActionBar(player, data);
            }
        }, 20L, interval);
    }

    // ── Radius item scanner (every 2 ticks = ~100ms, smooth pickup feel) ───
    private void startScanTask() {
        scanTask = getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) {
                autoPickupManager.scanAndCollect(player);
            }
        }, 10L, 2L);  // initial delay 10 ticks, repeat every 2 ticks
    }

    public void reload() {
        reloadConfig();
        langManager.reload();
    }

    public static AutoPickupPlugin getInstance()      { return instance; }
    public LangManager       getLangManager()         { return langManager; }
    public PlayerDataManager getPlayerDataManager()   { return playerDataManager; }
    public AutoPickupManager getAutoPickupManager()   { return autoPickupManager; }
    public EffectManager     getEffectManager()       { return effectManager; }
}
