package me.home4.heartseries.wictotemtag.game;

import me.home4.heartseries.wictotemtag.WICTotemTag;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class GameManager {
    private final WICTotemTag plugin;
    private final Map<UUID, GameInstance> activeGames = new HashMap<>();
    private boolean globalPaused = false;

    public GameManager(WICTotemTag plugin) {
        this.plugin = plugin;
    }

    public void addGame(GameInstance game) {
        activeGames.put(game.getId(), game);
        game.start();
    }

    public void removeGame(UUID id) {
        activeGames.remove(id);
    }

    public void stopAll() {
        new ArrayList<>(activeGames.values()).forEach(GameInstance::finish);
    }

    public GameInstance getGameByPlayer(Player player) {
        for (GameInstance game : activeGames.values()) {
            if (game.isPlayerInGame(player)) return game;
        }
        return null;
    }

    public Map<UUID, GameInstance> getActiveGames() {
        return activeGames;
    }

    public int getActiveGamesCount() {
        return activeGames.size();
    }

    public boolean isGlobalPaused() { return globalPaused; }
    public void setGlobalPaused(boolean p) { this.globalPaused = p; }
    public WICTotemTag getPlugin() { return plugin; }
}
