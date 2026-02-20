package dev.autopickup.manager;

import dev.autopickup.AutoPickupPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class LangManager {

    private final AutoPickupPlugin plugin;
    private FileConfiguration lang;
    private String currentLang;

    public LangManager(AutoPickupPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        String language = plugin.getConfig().getString("language", "tr").toLowerCase();
        this.currentLang = language;

        // Save default lang files if they don't exist
        for (String l : new String[]{"tr", "en", "ru"}) {
            File f = new File(plugin.getDataFolder(), "lang/" + l + ".yml");
            if (!f.exists()) {
                plugin.saveResource("lang/" + l + ".yml", false);
            }
        }

        File langFile = new File(plugin.getDataFolder(), "lang/" + language + ".yml");
        if (!langFile.exists()) {
            plugin.getLogger().warning("Language file not found: " + language + ".yml, falling back to en.yml");
            langFile = new File(plugin.getDataFolder(), "lang/en.yml");
        }

        lang = YamlConfiguration.loadConfiguration(langFile);

        // Load defaults from jar
        InputStream defStream = plugin.getResource("lang/" + language + ".yml");
        if (defStream == null) defStream = plugin.getResource("lang/en.yml");
        if (defStream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defStream, StandardCharsets.UTF_8));
            lang.setDefaults(defaults);
        }
    }

    public String get(String key) {
        String prefix = lang.getString("prefix", "&8[&bAP&8] &7");
        String message = lang.getString(key, "&cMissing message: " + key);
        return colorize(prefix + message);
    }

    public String getRaw(String key) {
        String message = lang.getString(key, "&cMissing: " + key);
        return colorize(message);
    }

    public String get(String key, Map<String, String> placeholders) {
        String msg = get(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            msg = msg.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return msg;
    }

    public String getRaw(String key, Map<String, String> placeholders) {
        String msg = getRaw(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            msg = msg.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return msg;
    }

    public static Map<String, String> ph(String... keyValues) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            map.put(keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    private String colorize(String s) {
        return s.replace("&", "§");
    }

    public String getCurrentLang() { return currentLang; }
}
