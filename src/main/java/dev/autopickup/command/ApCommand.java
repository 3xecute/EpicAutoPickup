package dev.autopickup.command;

import dev.autopickup.AutoPickupPlugin;
import dev.autopickup.gui.MainMenuGUI;
import dev.autopickup.manager.LangManager;
import dev.autopickup.manager.PlayerDataManager;
import dev.autopickup.model.PlayerData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

public class ApCommand implements CommandExecutor, TabCompleter {

    private final AutoPickupPlugin plugin;

    public ApCommand(AutoPickupPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getLangManager().get("player-only"));
            return true;
        }

        if (!player.hasPermission("autopickup.use")) {
            player.sendMessage(plugin.getLangManager().get("no-permission"));
            return true;
        }

        LangManager lang = plugin.getLangManager();
        PlayerDataManager pdm = plugin.getPlayerDataManager();
        PlayerData data = pdm.getData(player);

        // No args = open GUI
        if (args.length == 0) {
            new MainMenuGUI(plugin, player).open();
            return true;
        }

        switch (args[0].toLowerCase()) {

            case "open" -> {
                long duration;
                if (args.length >= 2) {
                    try {
                        duration = Long.parseLong(args[1]);
                    } catch (NumberFormatException e) {
                        player.sendMessage(lang.get("invalid-number"));
                        return true;
                    }
                } else {
                    duration = pdm.getDefaultDuration(player);
                }

                if (data.isApActive()) {
                    player.sendMessage(lang.get("ap-already-enabled",
                            LangManager.ph("remaining", String.valueOf(data.getRemainingSeconds()))));
                    return true;
                }

                plugin.getAutoPickupManager().enableAp(player, duration);
            }

            case "stop", "off", "close" -> {
                if (!data.isApActive()) {
                    player.sendMessage(lang.get("ap-already-disabled"));
                    return true;
                }
                plugin.getAutoPickupManager().disableAp(player, false);
            }

            case "status" -> {
                if (data.isApActive()) {
                    player.sendMessage(lang.get("status-active",
                            LangManager.ph(
                                    "remaining", String.valueOf(data.getRemainingSeconds()),
                                    "radius", String.valueOf(data.getRadius())
                            )));
                } else {
                    player.sendMessage(lang.get("status-inactive"));
                }
            }

            case "setchest" -> {
                data.setAwaitingChestSet(true);
                player.sendMessage(lang.get("chest-set-mode"));
            }

            case "reload" -> {
                if (!player.hasPermission("autopickup.reload")) {
                    player.sendMessage(lang.get("no-permission"));
                    return true;
                }
                plugin.reload();
                player.sendMessage(lang.get("plugin-reloaded"));
            }

            case "filter" -> handleFilter(player, data, lang, args);

            case "radius" -> {
                if (!plugin.getConfig().getBoolean("radius.allow-custom", true)) {
                    player.sendMessage(lang.get("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(lang.get("invalid-usage"));
                    return true;
                }
                try {
                    int radius = Integer.parseInt(args[1]);
                    if (radius <= 0) {
                        player.sendMessage(lang.get("radius-must-positive"));
                        return true;
                    }
                    int maxRadius = pdm.getMaxRadius(player);
                    if (radius > maxRadius) {
                        player.sendMessage(lang.get("radius-too-large",
                                LangManager.ph("max", String.valueOf(maxRadius))));
                        return true;
                    }
                    data.setRadius(radius);
                    player.sendMessage(lang.get("radius-set",
                            LangManager.ph("radius", String.valueOf(radius))));
                } catch (NumberFormatException e) {
                    player.sendMessage(lang.get("invalid-number"));
                }
            }

            default -> player.sendMessage(lang.get("unknown-command"));
        }

        return true;
    }

    private void handleFilter(Player player, PlayerData data, LangManager lang, String[] args) {
        if (args.length < 2) {
            player.sendMessage(lang.get("invalid-usage"));
            return;
        }
        switch (args[1].toLowerCase()) {
            case "add" -> {
                if (args.length < 3) { player.sendMessage(lang.get("invalid-usage")); return; }
                String item = args[2].toUpperCase();
                if (data.getFilterList().contains(item)) {
                    player.sendMessage(lang.get("filter-already-exists", LangManager.ph("item", item)));
                } else {
                    data.getFilterList().add(item);
                    player.sendMessage(lang.get("filter-added", LangManager.ph("item", item)));
                }
            }
            case "remove" -> {
                if (args.length < 3) { player.sendMessage(lang.get("invalid-usage")); return; }
                String item = args[2].toUpperCase();
                if (!data.getFilterList().remove(item)) {
                    player.sendMessage(lang.get("filter-not-found", LangManager.ph("item", item)));
                } else {
                    player.sendMessage(lang.get("filter-removed", LangManager.ph("item", item)));
                }
            }
            case "clear" -> {
                data.getFilterList().clear();
                player.sendMessage(lang.get("filter-cleared"));
            }
            case "mode" -> {
                if (data.getFilterMode() == PlayerData.FilterMode.BLACKLIST) {
                    data.setFilterMode(PlayerData.FilterMode.WHITELIST);
                    player.sendMessage(lang.get("filter-mode-whitelist"));
                } else {
                    data.setFilterMode(PlayerData.FilterMode.BLACKLIST);
                    player.sendMessage(lang.get("filter-mode-blacklist"));
                }
            }
            default -> player.sendMessage(lang.get("unknown-command"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("open", "stop", "status", "setchest", "filter", "radius", "reload");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("filter")) {
            return Arrays.asList("add", "remove", "clear", "mode");
        }
        return List.of();
    }
}
