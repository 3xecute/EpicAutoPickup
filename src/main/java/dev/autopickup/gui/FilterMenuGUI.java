package dev.autopickup.gui;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.manager.LangManager;
import dev.autopickup.model.PlayerData;
import org.bukkit.Bukkit;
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

import java.util.ArrayList;
import java.util.List;

public class FilterMenuGUI extends MainMenuGUI implements Listener {

    private static final int PAGE_SIZE  = 36;
    private static final int SLOT_MODE  = 37;
    private static final int SLOT_CLEAR = 39;
    private static final int SLOT_PREV  = 45;
    private static final int SLOT_BACK  = 49;
    private static final int SLOT_NEXT  = 53;

    private int page = 0;

    public FilterMenuGUI(AutoPickupPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    public void open() {
        LangManager lang = plugin.getLangManager();
        PlayerData  data = plugin.getPlayerDataManager().getData(player);

        inv = Bukkit.createInventory(null, 54, deserialize("§8» §eFiltre §7(Sayfa " + (page + 1) + ")"));

        ItemStack pane = makeItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);

        // Item list
        List<String> filterItems = new ArrayList<>(data.getFilterList());
        int start = page * PAGE_SIZE;
        int end   = Math.min(start + PAGE_SIZE, filterItems.size());

        for (int i = start; i < end; i++) {
            String matName = filterItems.get(i);
            int    slot    = i - start;
            try {
                Material mat = Material.valueOf(matName);
                inv.setItem(slot, makeItem(mat, "§e" + matName,
                    List.of("§7" + matName, "", "§cSağ/Sol tık: Kaldır")));
            } catch (IllegalArgumentException e) {
                inv.setItem(slot, makeItem(Material.BARRIER, "§c" + matName,
                    List.of("§7Geçersiz item", "§cSağ/Sol tık: Kaldır")));
            }
        }

        // Mode toggle
        boolean isWhitelist = data.getFilterMode() == PlayerData.FilterMode.WHITELIST;
        inv.setItem(SLOT_MODE, makeItem(
            isWhitelist ? Material.WHITE_WOOL : Material.BLACK_WOOL,
            "§bMod: " + (isWhitelist ? "§aWhitelist" : "§eBlacklist"),
            List.of(isWhitelist ? "§7Sadece listelenenler toplanır" : "§7Listelenenler toplanmaz",
                    "", "§eTıkla: Değiştir")
        ));

        // Clear
        inv.setItem(SLOT_CLEAR, makeItem(Material.LAVA_BUCKET,
            "§cTüm Filtreleri Temizle",
            List.of("§7Tüm filtre listesini sıfırla.", "", "§cTıkla: Temizle")));

        // Pagination
        if (page > 0)
            inv.setItem(SLOT_PREV, makeItem(Material.ARROW, "§7← Önceki Sayfa", List.of()));
        if (end < filterItems.size())
            inv.setItem(SLOT_NEXT, makeItem(Material.ARROW, "§7Sonraki Sayfa →", List.of()));

        inv.setItem(SLOT_BACK, makeItem(Material.ARROW, lang.getRaw("gui-back-name"), List.of()));

        player.openInventory(inv);
    }

    @Override
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!isOurInventory(event.getWhoClicked(), event.getInventory())) return;
        event.setCancelled(true);
        if (!inv.equals(event.getClickedInventory())) return;

        int        slot        = event.getRawSlot();
        PlayerData data        = plugin.getPlayerDataManager().getData(player);
        LangManager lang       = plugin.getLangManager();
        List<String> filterItems = new ArrayList<>(data.getFilterList());

        if (slot < PAGE_SIZE) {
            int index = page * PAGE_SIZE + slot;
            if (index < filterItems.size()) {
                String item = filterItems.get(index);
                data.getFilterList().remove(item);
                player.sendMessage(lang.get("filter-removed", LangManager.ph("item", item)));
                open();
            }
        } else if (slot == SLOT_MODE) {
            if (data.getFilterMode() == PlayerData.FilterMode.BLACKLIST) {
                data.setFilterMode(PlayerData.FilterMode.WHITELIST);
                player.sendMessage(lang.get("filter-mode-whitelist"));
            } else {
                data.setFilterMode(PlayerData.FilterMode.BLACKLIST);
                player.sendMessage(lang.get("filter-mode-blacklist"));
            }
            open();
        } else if (slot == SLOT_CLEAR) {
            data.getFilterList().clear();
            player.sendMessage(lang.get("filter-cleared"));
            open();
        } else if (slot == SLOT_PREV && page > 0) {
            page--;
            open();
        } else if (slot == SLOT_NEXT) {
            page++;
            open();
        } else if (slot == SLOT_BACK) {
            player.closeInventory();
            new MainMenuGUI(plugin, player).open();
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
