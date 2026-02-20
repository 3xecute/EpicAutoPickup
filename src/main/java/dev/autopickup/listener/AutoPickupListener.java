package dev.autopickup.listener;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.manager.LangManager;
import dev.autopickup.model.PlayerData;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

public class AutoPickupListener implements Listener {

    private final AutoPickupPlugin plugin;

    public AutoPickupListener(AutoPickupPlugin plugin) {
        this.plugin = plugin;
    }

    // ── Natural pickup: apply filter + route to chest if needed ─────────────
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        PlayerData data = plugin.getPlayerDataManager().getData(player);
        if (!data.isApActive()) return;

        String materialName = event.getItem().getItemStack().getType().name();

        // Global blacklist
        if (plugin.getConfig().getStringList("global-blacklist").contains(materialName)) {
            event.setCancelled(true);
            return;
        }

        // Player filter
        if (!data.isItemAllowed(materialName)) {
            event.setCancelled(true);
            return;
        }

        // Chest mode: cancel the natural pickup, handle manually
        if (data.getStorageMode() == PlayerData.StorageMode.CHEST) {
            event.setCancelled(true);
            boolean stored = plugin.getAutoPickupManager().tryStoreInChest(player, data, event.getItem().getItemStack());
            if (stored) {
                data.addSessionItems(event.getItem().getItemStack().getAmount());
                event.getItem().remove();
            }
            return;
        }

        // Inventory mode: let vanilla handle it, just track
        data.addSessionItems(event.getItem().getItemStack().getAmount());
    }

    // ── XP tracking ─────────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.HIGH)
    public void onXpPickup(PlayerExpChangeEvent event) {
        Player     player = event.getPlayer();
        PlayerData data   = plugin.getPlayerDataManager().getData(player);
        if (!data.isApActive()) return;
        if (!data.isXpCollectEnabled()) return;
        if (!plugin.getConfig().getBoolean("xp-collect", true)) return;
        data.addSessionXp(event.getAmount());
    }

    // ── Chest registration via right-click ───────────────────────────────────
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player     player = event.getPlayer();
        PlayerData data   = plugin.getPlayerDataManager().getData(player);
        if (!data.isAwaitingChestSet()) return;

        Block block = event.getClickedBlock();
        if (block == null) return;

        String typeName = block.getType().name();
        boolean isStorage = block.getType() == Material.CHEST
                || block.getType() == Material.TRAPPED_CHEST
                || block.getType() == Material.BARREL
                || typeName.endsWith("_SHULKER_BOX");

        if (!isStorage) return;

        event.setCancelled(true);
        data.setAwaitingChestSet(false);
        data.setChestLocation(block.getLocation());
        data.setStorageMode(PlayerData.StorageMode.CHEST);
        plugin.getPlayerDataManager().save(data);

        player.sendMessage(plugin.getLangManager().get("chest-set",
                LangManager.ph(
                        "world", block.getWorld().getName(),
                        "x",     String.valueOf(block.getX()),
                        "y",     String.valueOf(block.getY()),
                        "z",     String.valueOf(block.getZ())
                )));
    }

    // ── Player join: preload data ────────────────────────────────────────────
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        plugin.getPlayerDataManager().getData(event.getPlayer());
    }

    // ── Player quit: cleanup + save ──────────────────────────────────────────
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player     player = event.getPlayer();
        PlayerData data   = plugin.getPlayerDataManager().getData(player);

        plugin.getEffectManager().cleanup(player);
        plugin.getAutoPickupManager().cleanupPlayer(player.getUniqueId());

        if (data.isApActive()) data.disableAp();
        plugin.getPlayerDataManager().unload(player.getUniqueId());
    }
}
