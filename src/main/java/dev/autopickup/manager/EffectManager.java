package dev.autopickup.manager;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.model.PlayerData;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EffectManager {

    private final AutoPickupPlugin plugin;
    private final Map<UUID, BossBar> bossBars = new HashMap<>();

    public EffectManager(AutoPickupPlugin plugin) {
        this.plugin = plugin;
    }

    // ==================== SOUNDS ====================

    public void playEnableSound(Player player, PlayerData data) {
        if (!data.isSoundEnabled()) return;
        if (!plugin.getConfig().getBoolean("sounds.on-enable.enabled", true)) return;
        playSound(player, "sounds.on-enable");
    }

    public void playDisableSound(Player player, PlayerData data) {
        if (!data.isSoundEnabled()) return;
        if (!plugin.getConfig().getBoolean("sounds.on-disable.enabled", true)) return;
        playSound(player, "sounds.on-disable");
    }

    public void playInventoryFullSound(Player player, PlayerData data) {
        if (!data.isSoundEnabled()) return;
        if (!plugin.getConfig().getBoolean("sounds.on-inventory-full.enabled", true)) return;
        playSound(player, "sounds.on-inventory-full");
    }

    public void playChestFullSound(Player player, PlayerData data) {
        if (!data.isSoundEnabled()) return;
        if (!plugin.getConfig().getBoolean("sounds.on-chest-full.enabled", true)) return;
        playSound(player, "sounds.on-chest-full");
    }

    private void playSound(Player player, String path) {
        try {
            String soundName = plugin.getConfig().getString(path + ".sound", "ENTITY_EXPERIENCE_ORB_PICKUP");
            float volume = (float) plugin.getConfig().getDouble(path + ".volume", 1.0);
            float pitch = (float) plugin.getConfig().getDouble(path + ".pitch", 1.0);
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid sound name in config: " + path);
        }
    }

    // ==================== PARTICLES ====================

    public void spawnEnableParticles(Player player, PlayerData data) {
        if (!data.isParticleEnabled()) return;
        if (!plugin.getConfig().getBoolean("particles.on-enable.enabled", true)) return;
        spawnParticles(player, "particles.on-enable");
    }

    public void spawnDisableParticles(Player player, PlayerData data) {
        if (!data.isParticleEnabled()) return;
        if (!plugin.getConfig().getBoolean("particles.on-disable.enabled", true)) return;
        spawnParticles(player, "particles.on-disable");
    }

    public void spawnInventoryFullParticles(Player player, PlayerData data) {
        if (!data.isParticleEnabled()) return;
        if (!plugin.getConfig().getBoolean("particles.on-inventory-full.enabled", true)) return;
        spawnParticles(player, "particles.on-inventory-full");
    }

    private void spawnParticles(Player player, String path) {
        try {
            String particleName = plugin.getConfig().getString(path + ".particle", "VILLAGER_HAPPY");
            int count = plugin.getConfig().getInt(path + ".count", 15);
            double spread = plugin.getConfig().getDouble(path + ".spread", 0.5);
            Particle particle = Particle.valueOf(particleName.toUpperCase());
            player.getWorld().spawnParticle(particle,
                    player.getLocation().add(0, 1, 0),
                    count, spread, spread, spread, 0);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid particle name in config: " + path);
        }
    }

    // ==================== BOSSBAR ====================

    public void showBossBar(Player player, PlayerData data) {
        if (!data.isBossbarEnabled()) return;
        if (!plugin.getConfig().getBoolean("bossbar.enabled", true)) return;

        removeBossBar(player);

        BossBar.Color color = parseBossBarColor();
        BossBar.Overlay overlay = parseBossBarOverlay();

        BossBar bossBar = BossBar.bossBar(
                Component.text("AutoPickup"),
                1.0f,
                color,
                overlay
        );

        player.showBossBar(bossBar);
        bossBars.put(player.getUniqueId(), bossBar);
    }

    public void updateBossBar(Player player, PlayerData data) {
        BossBar bossBar = bossBars.get(player.getUniqueId());
        if (bossBar == null) return;

        long remaining = data.getRemainingSeconds();
        long maxDuration = plugin.getPlayerDataManager().getMaxDuration(player);

        float progress;
        String timeStr;

        if (remaining == -1) {
            // Unlimited
            progress = 1.0f;
            timeStr = "∞";
        } else {
            progress = maxDuration > 0 ? Math.min(1.0f, (float) remaining / maxDuration) : 0;
            timeStr = remaining + "s";
        }

        String storage = data.getStorageMode() == PlayerData.StorageMode.CHEST ? "§6Chest" : "§aInventory";
        Component title = LegacyComponentSerializer.legacySection().deserialize(
                "§bAutoPickup §7| §a" + timeStr + " §7| " + storage
        );

        bossBar.name(title);
        bossBar.progress(Math.max(0.0f, Math.min(1.0f, progress)));

        // Change color based on remaining time
        if (remaining != -1) {
            if (remaining <= 10) {
                bossBar.color(BossBar.Color.RED);
            } else if (remaining <= 30) {
                bossBar.color(BossBar.Color.YELLOW);
            } else {
                bossBar.color(parseBossBarColor());
            }
        }
    }

    public void removeBossBar(Player player) {
        BossBar bossBar = bossBars.remove(player.getUniqueId());
        if (bossBar != null) {
            player.hideBossBar(bossBar);
        }
    }

    // ==================== ACTIONBAR ====================

    public void sendActionBar(Player player, PlayerData data) {
        if (!data.isActionbarEnabled()) return;
        if (!plugin.getConfig().getBoolean("actionbar.enabled", true)) return;

        long remaining = data.getRemainingSeconds();
        String timeStr = remaining == -1 ? "∞" : remaining + "s";
        String storage = data.getStorageMode() == PlayerData.StorageMode.CHEST ? "§6Sandık" : "§aEnvanter";

        String lang = plugin.getConfig().getString("language", "tr");
        if (lang.equals("en")) {
            storage = data.getStorageMode() == PlayerData.StorageMode.CHEST ? "§6Chest" : "§aInventory";
        } else if (lang.equals("ru")) {
            storage = data.getStorageMode() == PlayerData.StorageMode.CHEST ? "§6Сундук" : "§aИнвентарь";
        }

        Component actionBar = LegacyComponentSerializer.legacySection().deserialize(
                "§bAP §a" + timeStr + " §7| §b" + data.getRadius() + "blk §7| " + storage
        );
        player.sendActionBar(actionBar);
    }

    // ==================== HELPERS ====================

    private BossBar.Color parseBossBarColor() {
        String color = plugin.getConfig().getString("bossbar.color", "GREEN").toUpperCase();
        try {
            return BossBar.Color.valueOf(color);
        } catch (IllegalArgumentException e) {
            return BossBar.Color.GREEN;
        }
    }

    private BossBar.Overlay parseBossBarOverlay() {
        String style = plugin.getConfig().getString("bossbar.style", "SOLID").toUpperCase();
        try {
            return BossBar.Overlay.valueOf(style);
        } catch (IllegalArgumentException e) {
            return BossBar.Overlay.PROGRESS;
        }
    }

    public void cleanup(Player player) {
        removeBossBar(player);
    }
}
