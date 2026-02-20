package dev.autopickup.gui;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.manager.LangManager;
import dev.autopickup.model.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class StorageMenuGUI extends MainMenuGUI implements Listener {

    private static final int SLOT_INVENTORY = 20;
    private static final int SLOT_CHEST     = 24;
    private static final int SLOT_SETCHEST  = 31;
    private static final int SLOT_FALLBACK  = 37;
    private static final int SLOT_BACK      = 45;
    private static final int SLOT_CLOSE     = 49;

    public StorageMenuGUI(AutoPickupPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    public void open() {
        LangManager lang = plugin.getLangManager();
        PlayerData  data = plugin.getPlayerDataManager().getData(player);

        inv = Bukkit.createInventory(null, 54, deserialize("§8» §6Depolama §8«"));

        ItemStack pane = makeItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);

        boolean isInventory = data.getStorageMode() == PlayerData.StorageMode.INVENTORY;
        boolean isChest     = data.getStorageMode() == PlayerData.StorageMode.CHEST;
        String  selected    = lang.getRaw("gui-selected");
        String  notSelected = lang.getRaw("gui-not-selected");

        // Inventory mode button
        inv.setItem(SLOT_INVENTORY, makeItem(
            isInventory ? Material.CHEST : Material.TRAPPED_CHEST,
            lang.getRaw("gui-storage-inventory-name"),
            parseLore(lang.getRaw("gui-storage-inventory-lore",
                LangManager.ph("selected", isInventory ? selected : notSelected)))
        ));

        // Chest mode button
        String chestLocStr = "§cBelirtilmedi";
        if (data.getChestLocation() != null) {
            Location loc = data.getChestLocation();
            chestLocStr = "§b" + (int)loc.getX() + ", " + (int)loc.getY() + ", " + (int)loc.getZ();
        }
        inv.setItem(SLOT_CHEST, makeItem(
            isChest ? Material.CHEST : Material.TRAPPED_CHEST,
            lang.getRaw("gui-storage-chest-name"),
            parseLore(lang.getRaw("gui-storage-chest-lore",
                LangManager.ph("selected", isChest ? selected : notSelected,
                               "chest_loc", chestLocStr)))
        ));

        // Set chest
        inv.setItem(SLOT_SETCHEST, makeItem(Material.ENDER_CHEST,
            lang.getRaw("gui-storage-setchest-name"),
            parseLore(lang.getRaw("gui-storage-setchest-lore"))
        ));

        // Fallback indicator (config-level)
        boolean fallback = plugin.getConfig().getBoolean("chest.fallback-to-inventory", true);
        String  stateOn  = lang.getRaw("state-on");
        String  stateOff = lang.getRaw("state-off");
        inv.setItem(SLOT_FALLBACK, makeItem(
            fallback ? Material.LIME_DYE : Material.GRAY_DYE,
            lang.getRaw("gui-storage-fallback-name").replace("{state}", fallback ? stateOn : stateOff),
            parseLore(lang.getRaw("gui-storage-fallback-lore"))
        ));

        inv.setItem(SLOT_BACK,  makeItem(Material.ARROW,   lang.getRaw("gui-back-name"),  List.of()));
        inv.setItem(SLOT_CLOSE, makeItem(Material.BARRIER, lang.getRaw("gui-close-name"), List.of()));

        player.openInventory(inv);
    }

    @Override
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!isOurInventory(event.getWhoClicked(), event.getInventory())) return;
        event.setCancelled(true);
        if (!inv.equals(event.getClickedInventory())) return;

        int        slot = event.getRawSlot();
        PlayerData data = plugin.getPlayerDataManager().getData(player);

        if (slot == SLOT_INVENTORY) {
            data.setStorageMode(PlayerData.StorageMode.INVENTORY);
            open();
        } else if (slot == SLOT_CHEST) {
            if (data.getChestLocation() == null) {
                player.sendMessage(plugin.getLangManager().get("chest-not-set"));
            } else {
                data.setStorageMode(PlayerData.StorageMode.CHEST);
            }
            open();
        } else if (slot == SLOT_SETCHEST) {
            data.setAwaitingChestSet(true);
            player.closeInventory();
            player.sendMessage(plugin.getLangManager().get("chest-set-mode"));
        } else if (slot == SLOT_BACK) {
            player.closeInventory();
            new MainMenuGUI(plugin, player).open();
        } else if (slot == SLOT_CLOSE) {
            player.closeInventory();
        }
    }

    @Override
    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!isOurInventory(event.getWhoClicked(), event.getInventory())) return;
        event.setCancelled(true);
    }

    @Override
    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        if (!p.getUniqueId().equals(player.getUniqueId())) return;
        if (!inv.equals(event.getInventory())) return;
        HandlerList.unregisterAll(this);
    }
}
