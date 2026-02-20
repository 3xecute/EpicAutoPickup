package dev.autopickup.gui;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.manager.LangManager;
import dev.autopickup.model.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainMenuGUI implements Listener {

    protected final AutoPickupPlugin plugin;
    protected final Player player;
    protected Inventory inv;

    private static final int SLOT_STATUS   = 4;
    private static final int SLOT_TOGGLE   = 13;
    private static final int SLOT_SETTINGS = 28;
    private static final int SLOT_FILTER   = 30;
    private static final int SLOT_STORAGE  = 32;
    private static final int SLOT_LOG      = 34;
    private static final int SLOT_CLOSE    = 49;

    public MainMenuGUI(AutoPickupPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void open() {
        LangManager lang = plugin.getLangManager();
        PlayerData data  = plugin.getPlayerDataManager().getData(player);

        inv = Bukkit.createInventory(null, 54, deserialize(lang.getRaw("gui-main-title")));

        ItemStack pane = makeItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);

        boolean active    = data.isApActive();
        String  remaining = data.getRemainingSeconds() == -1 ? "∞" : String.valueOf(data.getRemainingSeconds());
        String  storage   = data.getStorageMode() == PlayerData.StorageMode.CHEST ? "§6Sandık" : "§aEnvanter";

        // Status
        inv.setItem(SLOT_STATUS, makeItem(
            active ? Material.LIME_DYE : Material.GRAY_DYE,
            active ? lang.getRaw("gui-status-active-name") : lang.getRaw("gui-status-inactive-name"),
            parseLore(lang.getRaw("gui-status-lore",
                LangManager.ph("remaining", remaining, "radius", String.valueOf(data.getRadius()), "storage", storage)))
        ));

        // Toggle
        if (active) {
            inv.setItem(SLOT_TOGGLE, makeItem(Material.RED_CONCRETE,
                lang.getRaw("gui-disable-name"), parseLore(lang.getRaw("gui-disable-lore"))));
        } else {
            inv.setItem(SLOT_TOGGLE, makeItem(Material.GREEN_CONCRETE,
                lang.getRaw("gui-enable-name"),
                parseLore(lang.getRaw("gui-enable-lore", LangManager.ph("remaining", "0")))));
        }

        // Sub-menu buttons
        inv.setItem(SLOT_SETTINGS, makeItem(Material.COMPARATOR,
            lang.getRaw("gui-settings-name"), parseLore(lang.getRaw("gui-settings-lore"))));
        inv.setItem(SLOT_FILTER, makeItem(Material.HOPPER,
            lang.getRaw("gui-filter-name"), parseLore(lang.getRaw("gui-filter-lore"))));
        inv.setItem(SLOT_STORAGE, makeItem(Material.CHEST,
            lang.getRaw("gui-storage-name"), parseLore(lang.getRaw("gui-storage-lore"))));

        // Log
        inv.setItem(SLOT_LOG, makeItem(Material.BOOK, lang.getRaw("gui-log-name"),
            parseLore(lang.getRaw("gui-log-lore", LangManager.ph(
                "amount",   String.valueOf(data.getSessionItemsCollected()),
                "xp",       String.valueOf(data.getSessionXpCollected()),
                "duration", String.valueOf(data.getLastSessionDuration())
            )))));

        inv.setItem(SLOT_CLOSE, makeItem(Material.BARRIER, lang.getRaw("gui-close-name"), List.of()));

        player.openInventory(inv);
    }

    /* ── Protect: block ALL click types ── */
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!isOurInventory(event.getWhoClicked(), event.getInventory())) return;
        event.setCancelled(true);
        // Only act on clicks inside the GUI itself, not the player's bottom inventory
        if (!inv.equals(event.getClickedInventory())) return;

        int slot = event.getRawSlot();

        if (slot == SLOT_TOGGLE) {
            PlayerData data = plugin.getPlayerDataManager().getData(player);
            if (data.isApActive()) {
                plugin.getAutoPickupManager().disableAp(player, false);
            } else {
                long dur = plugin.getPlayerDataManager().getDefaultDuration(player);
                plugin.getAutoPickupManager().enableAp(player, dur);
            }
            player.closeInventory();

        } else if (slot == SLOT_SETTINGS) {
            player.closeInventory();
            new SettingsMenuGUI(plugin, player).open();

        } else if (slot == SLOT_FILTER) {
            player.closeInventory();
            new FilterMenuGUI(plugin, player).open();

        } else if (slot == SLOT_STORAGE) {
            player.closeInventory();
            new StorageMenuGUI(plugin, player).open();

        } else if (slot == SLOT_CLOSE) {
            player.closeInventory();
        }
    }

    /* ── Protect: block drag (split-stack into slots) ── */
    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!isOurInventory(event.getWhoClicked(), event.getInventory())) return;
        event.setCancelled(true);
    }

    /* ── Cleanup on close ── */
    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        if (!p.getUniqueId().equals(player.getUniqueId())) return;
        if (!inv.equals(event.getInventory())) return;
        HandlerList.unregisterAll(this);
    }

    /* ── Helpers ── */
    protected boolean isOurInventory(org.bukkit.entity.HumanEntity who, Inventory clicked) {
        if (!(who instanceof Player p)) return false;
        if (!p.getUniqueId().equals(player.getUniqueId())) return false;
        return inv.equals(clicked);
    }

    protected ItemStack makeItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta  meta = item.getItemMeta();
        meta.displayName(deserialize(name));
        List<Component> loreList = new ArrayList<>();
        for (String line : lore) loreList.add(deserialize("§r" + line));
        meta.lore(loreList);
        item.setItemMeta(meta);
        return item;
    }

    protected Component deserialize(String s) {
        return LegacyComponentSerializer.legacySection().deserialize(s);
    }

    protected List<String> parseLore(String raw) {
        if (raw == null || raw.isEmpty()) return List.of();
        return Arrays.asList(raw.split("\n"));
    }
}
