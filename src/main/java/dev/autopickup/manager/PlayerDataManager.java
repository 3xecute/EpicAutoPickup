package dev.autopickup.manager;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.model.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PlayerDataManager {

    private final AutoPickupPlugin plugin;
    private final Map<UUID, PlayerData> dataMap = new HashMap<>();
    private final File dataFolder;

    public PlayerDataManager(AutoPickupPlugin plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");
        if (!dataFolder.exists()) dataFolder.mkdirs();
    }

    public PlayerData getData(Player player) {
        return dataMap.computeIfAbsent(player.getUniqueId(), uuid -> loadOrCreate(player));
    }

    public PlayerData getData(UUID uuid) {
        return dataMap.get(uuid);
    }

    private PlayerData loadOrCreate(Player player) {
        File file = getFile(player.getUniqueId());
        if (file.exists()) {
            return load(player.getUniqueId(), player.getName(), file);
        }
        PlayerData data = new PlayerData(player.getUniqueId(), player.getName());
        // Set defaults from config
        data.setRadius(getDefaultRadius(player));
        return data;
    }

    private int getDefaultRadius(Player player) {
        String tier = getTier(player);
        return plugin.getConfig().getInt("radius." + tier + "-tier", 5);
    }

    private PlayerData load(UUID uuid, String name, File file) {
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        PlayerData data = new PlayerData(uuid, name);

        data.setSoundEnabled(cfg.getBoolean("sound-enabled", true));
        data.setParticleEnabled(cfg.getBoolean("particle-enabled", true));
        data.setActionbarEnabled(cfg.getBoolean("actionbar-enabled", true));
        data.setBossbarEnabled(cfg.getBoolean("bossbar-enabled", true));
        data.setXpCollectEnabled(cfg.getBoolean("xp-collect-enabled", true));
        data.setRadius(cfg.getInt("radius", 5));
        data.setStorageMode(PlayerData.StorageMode.valueOf(
                cfg.getString("storage-mode", "INVENTORY")));
        data.setFilterMode(PlayerData.FilterMode.valueOf(
                cfg.getString("filter-mode", "BLACKLIST")));

        // Load chest location
        if (cfg.contains("chest-location")) {
            try {
                String world = cfg.getString("chest-location.world");
                double x = cfg.getDouble("chest-location.x");
                double y = cfg.getDouble("chest-location.y");
                double z = cfg.getDouble("chest-location.z");
                if (Bukkit.getWorld(world) != null) {
                    data.setChestLocation(new Location(Bukkit.getWorld(world), x, y, z));
                }
            } catch (Exception ignored) {}
        }

        // Load filter list
        List<String> filters = cfg.getStringList("filter-list");
        data.getFilterList().addAll(filters);

        return data;
    }

    public void save(PlayerData data) {
        File file = getFile(data.getUuid());
        FileConfiguration cfg = new YamlConfiguration();

        cfg.set("sound-enabled", data.isSoundEnabled());
        cfg.set("particle-enabled", data.isParticleEnabled());
        cfg.set("actionbar-enabled", data.isActionbarEnabled());
        cfg.set("bossbar-enabled", data.isBossbarEnabled());
        cfg.set("xp-collect-enabled", data.isXpCollectEnabled());
        cfg.set("radius", data.getRadius());
        cfg.set("storage-mode", data.getStorageMode().name());
        cfg.set("filter-mode", data.getFilterMode().name());

        if (data.getChestLocation() != null) {
            Location loc = data.getChestLocation();
            cfg.set("chest-location.world", loc.getWorld().getName());
            cfg.set("chest-location.x", loc.getX());
            cfg.set("chest-location.y", loc.getY());
            cfg.set("chest-location.z", loc.getZ());
        }

        cfg.set("filter-list", new ArrayList<>(data.getFilterList()));

        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save player data for " + data.getName());
        }
    }

    public void saveAll() {
        for (PlayerData data : dataMap.values()) {
            save(data);
        }
    }

    public void unload(UUID uuid) {
        PlayerData data = dataMap.remove(uuid);
        if (data != null) save(data);
    }

    private File getFile(UUID uuid) {
        return new File(dataFolder, uuid.toString() + ".yml");
    }

    public String getTier(Player player) {
        if (player.hasPermission("autopickup.admin")) return "admin";
        if (player.hasPermission("autopickup.vip")) return "vip";
        return "default";
    }

    public int getMaxDuration(Player player) {
        String tier = getTier(player);
        return plugin.getConfig().getInt("duration." + tier + "-tier.max", 600);
    }

    public int getDefaultDuration(Player player) {
        String tier = getTier(player);
        return plugin.getConfig().getInt("duration." + tier + "-tier.default", 60);
    }

    public int getCooldown(Player player) {
        String tier = getTier(player);
        return plugin.getConfig().getInt("cooldown." + tier + "-tier", 30);
    }

    public int getMaxRadius(Player player) {
        String tier = getTier(player);
        return plugin.getConfig().getInt("radius." + tier + "-tier", 5);
    }
}
