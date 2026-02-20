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
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class SettingsMenuGUI extends MainMenuGUI implements Listener {

    private static final int SLOT_SOUND     = 10;
    private static final int SLOT_PARTICLE  = 12;
    private static final int SLOT_ACTIONBAR = 14;
    private static final int SLOT_BOSSBAR   = 16;
    private static final int SLOT_XP        = 22;
    private static final int SLOT_RADIUS    = 31;
    private static final int SLOT_BACK      = 45;
    private static final int SLOT_CLOSE     = 49;

    public SettingsMenuGUI(AutoPickupPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    public void open() {
        LangManager lang = plugin.getLangManager();
        PlayerData  data = plugin.getPlayerDataManager().getData(player);

        inv = Bukkit.createInventory(null, 54, deserialize("§8» §bAyarlar §8«"));

        ItemStack pane = makeItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);

        String on  = lang.getRaw("state-on");
        String off = lang.getRaw("state-off");

        inv.setItem(SLOT_SOUND, makeItem(
            data.isSoundEnabled() ? Material.NOTE_BLOCK : Material.BARRIER,
            lang.getRaw("gui-sound-toggle-name").replace("{state}", data.isSoundEnabled() ? on : off),
            parseLore(lang.getRaw("gui-sound-toggle-lore"))
        ));
        inv.setItem(SLOT_PARTICLE, makeItem(
            data.isParticleEnabled() ? Material.BLAZE_POWDER : Material.BARRIER,
            lang.getRaw("gui-particle-toggle-name").replace("{state}", data.isParticleEnabled() ? on : off),
            parseLore(lang.getRaw("gui-particle-toggle-lore"))
        ));
        inv.setItem(SLOT_ACTIONBAR, makeItem(
            data.isActionbarEnabled() ? Material.OAK_SIGN : Material.BARRIER,
            lang.getRaw("gui-actionbar-toggle-name").replace("{state}", data.isActionbarEnabled() ? on : off),
            parseLore(lang.getRaw("gui-actionbar-toggle-lore"))
        ));
        inv.setItem(SLOT_BOSSBAR, makeItem(
            data.isBossbarEnabled() ? Material.ENDER_CHEST : Material.BARRIER,
            lang.getRaw("gui-bossbar-toggle-name").replace("{state}", data.isBossbarEnabled() ? on : off),
            parseLore(lang.getRaw("gui-bossbar-toggle-lore"))
        ));
        inv.setItem(SLOT_XP, makeItem(
            data.isXpCollectEnabled() ? Material.EXPERIENCE_BOTTLE : Material.BARRIER,
            lang.getRaw("gui-xp-toggle-name").replace("{state}", data.isXpCollectEnabled() ? on : off),
            parseLore(lang.getRaw("gui-xp-toggle-lore"))
        ));

        int maxR = plugin.getPlayerDataManager().getMaxRadius(player);
        inv.setItem(SLOT_RADIUS, makeItem(Material.COMPASS,
            lang.getRaw("gui-radius-name").replace("{radius}", String.valueOf(data.getRadius())),
            parseLore(lang.getRaw("gui-radius-lore",
                LangManager.ph("radius", String.valueOf(data.getRadius()), "max", String.valueOf(maxR))))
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

        if (slot == SLOT_SOUND) {
            data.setSoundEnabled(!data.isSoundEnabled());
            open();
        } else if (slot == SLOT_PARTICLE) {
            data.setParticleEnabled(!data.isParticleEnabled());
            open();
        } else if (slot == SLOT_ACTIONBAR) {
            data.setActionbarEnabled(!data.isActionbarEnabled());
            open();
        } else if (slot == SLOT_BOSSBAR) {
            data.setBossbarEnabled(!data.isBossbarEnabled());
            if (!data.isBossbarEnabled()) plugin.getEffectManager().removeBossBar(player);
            else if (data.isApActive())   plugin.getEffectManager().showBossBar(player, data);
            open();
        } else if (slot == SLOT_XP) {
            data.setXpCollectEnabled(!data.isXpCollectEnabled());
            open();
        } else if (slot == SLOT_RADIUS) {
            int maxR = plugin.getPlayerDataManager().getMaxRadius(player);
            if (event.getClick() == ClickType.LEFT || event.getClick() == ClickType.SHIFT_LEFT) {
                if (data.getRadius() > 1) data.setRadius(data.getRadius() - 1);
            } else if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) {
                if (data.getRadius() < maxR) data.setRadius(data.getRadius() + 1);
            }
            open();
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
