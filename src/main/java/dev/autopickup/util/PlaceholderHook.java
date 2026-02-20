package dev.autopickup.util;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.model.PlayerData;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class PlaceholderHook extends PlaceholderExpansion {

    private final AutoPickupPlugin plugin;

    public PlaceholderHook(AutoPickupPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() { return "autopickup"; }

    @Override
    public @NotNull String getAuthor() { return "AutoPickup"; }

    @Override
    public @NotNull String getVersion() { return "1.0.0"; }

    @Override
    public boolean persist() { return true; }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "";
        PlayerData data = plugin.getPlayerDataManager().getData(player);

        return switch (params.toLowerCase()) {
            case "active" -> data.isApActive() ? "true" : "false";
            case "remaining" -> data.isApActive() ? (data.getRemainingSeconds() == -1 ? "∞" : String.valueOf(data.getRemainingSeconds())) : "0";
            case "radius" -> String.valueOf(data.getRadius());
            case "storage" -> data.getStorageMode().name();
            case "filter_mode" -> data.getFilterMode().name();
            case "filter_count" -> String.valueOf(data.getFilterList().size());
            case "items_collected" -> String.valueOf(data.getSessionItemsCollected());
            case "xp_collected" -> String.valueOf(data.getSessionXpCollected());
            case "total_items" -> String.valueOf(data.getTotalItemsCollected());
            default -> null;
        };
    }
}
