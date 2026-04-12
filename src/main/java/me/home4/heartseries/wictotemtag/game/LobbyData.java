package me.home4.heartseries.wictotemtag.game;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;

public class LobbyData {
    private final File file;
    private final FileConfiguration config;

    public LobbyData(JavaPlugin plugin) {
        this.file = new File(plugin.getDataFolder(), "locations.yml");
        if (!file.exists()) {
            try { file.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public void saveLodestone(String teamName, Location loc) {
        String path = "lodestones." + teamName;
        config.set(path + ".world", loc.getWorld().getName());
        config.set(path + ".x", loc.getBlockX());
        config.set(path + ".y", loc.getBlockY());
        config.set(path + ".z", loc.getBlockZ());
        save();
    }

    public Location loadLodestone(String teamName) {
        String path = "lodestones." + teamName;
//        System.out.println("Config Contains Path: " + config.contains(path));
        if (!config.contains(path)) return null;
        return new Location(
                Bukkit.getWorld(config.getString(path + ".world")),
                config.getInt(path + ".x"),
                config.getInt(path + ".y"),
                config.getInt(path + ".z")
        );
    }

    private void save() {
        try { config.save(file); } catch (IOException e) { e.printStackTrace(); }
    }
}
