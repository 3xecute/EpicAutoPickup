package dev.autopickup.manager;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.model.PlayerData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class AutoPickupManager {

    private final AutoPickupPlugin plugin;

    // Per-player cooldown to avoid spamming "inventory full" message every tick
    private final Map<UUID, Long> invFullMessageCooldown = new HashMap<>();

    public AutoPickupManager(AutoPickupPlugin plugin) {
        this.plugin = plugin;
    }

    // ==================== ENABLE / DISABLE ====================

    public boolean enableAp(Player player, long durationSeconds) {
        PlayerDataManager pdm  = plugin.getPlayerDataManager();
        PlayerData        data = pdm.getData(player);
        LangManager       lang = plugin.getLangManager();

        // World check
        List<String> enabledWorlds = plugin.getConfig().getStringList("enabled-worlds");
        if (!enabledWorlds.isEmpty() && !enabledWorlds.contains(player.getWorld().getName())) {
            player.sendMessage(lang.get("world-disabled"));
            return false;
        }

        // Cooldown check
        int cooldown = pdm.getCooldown(player);
        if (cooldown > 0 && data.getLastUsed() > 0) {
            long elapsed = (System.currentTimeMillis() - data.getLastUsed()) / 1000;
            if (elapsed < cooldown) {
                long remaining = cooldown - elapsed;
                player.sendMessage(lang.get("cooldown-active", LangManager.ph("remaining", String.valueOf(remaining))));
                return false;
            }
        }

        // Duration validation
        if (durationSeconds <= 0) {
            player.sendMessage(lang.get("duration-must-positive"));
            return false;
        }
        int maxDuration = pdm.getMaxDuration(player);
        if (maxDuration != -1 && durationSeconds > maxDuration) {
            player.sendMessage(lang.get("duration-too-long", LangManager.ph("max", String.valueOf(maxDuration))));
            return false;
        }

        data.enableAp(durationSeconds);

        plugin.getEffectManager().playEnableSound(player, data);
        plugin.getEffectManager().spawnEnableParticles(player, data);
        plugin.getEffectManager().showBossBar(player, data);

        player.sendMessage(lang.get("ap-enabled", LangManager.ph("time", String.valueOf(durationSeconds))));
        return true;
    }

    public void disableAp(Player player, boolean expired) {
        PlayerData  data = plugin.getPlayerDataManager().getData(player);
        LangManager lang = plugin.getLangManager();

        if (!data.isApActive() && !expired) {
            player.sendMessage(lang.get("ap-already-disabled"));
            return;
        }

        data.disableAp();
        plugin.getEffectManager().playDisableSound(player, data);
        plugin.getEffectManager().spawnDisableParticles(player, data);
        plugin.getEffectManager().removeBossBar(player);

        player.sendMessage(lang.get(expired ? "ap-expired" : "ap-stopped"));

        if (plugin.getConfig().getBoolean("session-log.show-on-disable", true)) {
            showSessionLog(player, data);
        }
    }

    private void showSessionLog(Player player, PlayerData data) {
        LangManager lang = plugin.getLangManager();
        player.sendMessage(lang.get("session-log-header"));
        player.sendMessage(lang.get("session-log-duration",  LangManager.ph("duration", String.valueOf(data.getLastSessionDuration()))));
        player.sendMessage(lang.get("session-log-collected", LangManager.ph("amount",   String.valueOf(data.getSessionItemsCollected()))));
        player.sendMessage(lang.get("session-log-xp",        LangManager.ph("xp",       String.valueOf(data.getSessionXpCollected()))));
        player.sendMessage(lang.get("session-log-footer"));
    }

    // ==================== RADIUS SCAN (called every tick from scheduler) ====================

    /**
     * Scans nearby items for all online players with AP active.
     * This is the core "magnet" mechanic — runs every tick.
     */
    public void scanAndCollect(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getData(player);
        if (!data.isApActive()) return;

        // World check
        List<String> enabledWorlds = plugin.getConfig().getStringList("enabled-worlds");
        if (!enabledWorlds.isEmpty() && !enabledWorlds.contains(player.getWorld().getName())) return;

        List<String> globalBlacklist = plugin.getConfig().getStringList("global-blacklist");
        double radius = data.getRadius();

        // Get all Item entities within radius using getNearbyEntities (faster than iterating all entities)
        Collection<Entity> nearby = player.getWorld().getNearbyEntities(
                player.getLocation(), radius, radius, radius,
                e -> e instanceof Item
        );

        for (Entity entity : nearby) {
            Item itemEntity = (Item) entity;

            // Skip items that are not yet pickupable (just dropped, pickup delay)
            if (itemEntity.getPickupDelay() > 0) continue;

            // Skip items already being removed
            if (!itemEntity.isValid() || itemEntity.isDead()) continue;

            ItemStack item       = itemEntity.getItemStack();
            String    matName    = item.getType().name();

            // Global blacklist
            if (globalBlacklist.contains(matName)) continue;

            // Player filter
            if (!data.isItemAllowed(matName)) continue;

            // Try to store
            boolean stored;
            if (data.getStorageMode() == PlayerData.StorageMode.CHEST) {
                stored = tryStoreInChest(player, data, item);
            } else {
                stored = tryStoreInInventory(player, data, item);
            }

            if (stored) {
                data.addSessionItems(item.getAmount());
                itemEntity.remove();
            }
        }
    }

    // ==================== STORAGE ====================

    public boolean tryStoreInInventory(Player player, PlayerData data, ItemStack item) {
        if (isInventoryFull(player.getInventory(), item)) {
            // Throttle "inventory full" message — max once every 3 seconds
            long now = System.currentTimeMillis();
            Long lastMsg = invFullMessageCooldown.get(player.getUniqueId());
            if (lastMsg == null || now - lastMsg >= 3000) {
                invFullMessageCooldown.put(player.getUniqueId(), now);
                plugin.getEffectManager().playInventoryFullSound(player, data);
                plugin.getEffectManager().spawnInventoryFullParticles(player, data);
                player.sendMessage(plugin.getLangManager().get("inventory-full"));
            }
            return false;
        }
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(item.clone());
        return leftover.isEmpty();
    }

    public boolean tryStoreInChest(Player player, PlayerData data, ItemStack item) {
        Location chestLoc = data.getChestLocation();

        if (chestLoc == null) {
            player.sendMessage(plugin.getLangManager().get("chest-not-set"));
            data.setStorageMode(PlayerData.StorageMode.INVENTORY);
            return tryStoreInInventory(player, data, item);
        }

        Block block = chestLoc.getBlock();
        if (!(block.getState() instanceof Chest chest)) {
            player.sendMessage(plugin.getLangManager().get("chest-not-found"));
            data.setChestLocation(null);
            data.setStorageMode(PlayerData.StorageMode.INVENTORY);
            return tryStoreInInventory(player, data, item);
        }

        Inventory chestInv = chest.getBlockInventory();
        if (isInventoryFull(chestInv, item)) {
            plugin.getEffectManager().playChestFullSound(player, data);
            if (plugin.getConfig().getBoolean("chest.fallback-to-inventory", true)) {
                player.sendMessage(plugin.getLangManager().get("chest-full"));
                return tryStoreInInventory(player, data, item);
            } else {
                // Throttle chest-full message too
                long now = System.currentTimeMillis();
                Long lastMsg = invFullMessageCooldown.getOrDefault(player.getUniqueId(), 0L);
                if (now - lastMsg >= 3000) {
                    invFullMessageCooldown.put(player.getUniqueId(), now);
                    player.sendMessage(plugin.getLangManager().get("chest-full-no-fallback"));
                }
                return false;
            }
        }

        Map<Integer, ItemStack> leftover = chestInv.addItem(item.clone());
        return leftover.isEmpty();
    }

    private boolean isInventoryFull(Inventory inv, ItemStack item) {
        for (ItemStack slot : inv.getContents()) {
            if (slot == null) return false;
            if (slot.isSimilar(item) && slot.getAmount() < slot.getMaxStackSize()) return false;
        }
        return true;
    }

    // ==================== MISC ====================

    public void cleanupPlayer(UUID uuid) {
        invFullMessageCooldown.remove(uuid);
    }
}
