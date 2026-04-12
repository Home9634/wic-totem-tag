package me.home4.heartseries.wictotemtag;

import me.home4.heartseries.wictotemtag.commands.TagCommand;
import me.home4.heartseries.wictotemtag.game.*;
import me.home4.heartseries.wictotemtag.listeners.AdminListener;
import me.home4.heartseries.wictotemtag.listeners.TagListener;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

public final class WICTotemTag extends JavaPlugin {

    private GameManager gameManager;
    private TournamentManager tournamentManager;
    private LobbyData lobbyData;
    private LobbyManager lobbyManager;
    @Override
    public void onEnable() {
        // Initialize Managers
        this.gameManager = new GameManager(this);
        this.tournamentManager = new TournamentManager(this);
        this.lobbyData = new LobbyData(this);
        this.lobbyManager = new LobbyManager();

        this.tournamentManager.setupArenas();
        Bukkit.getScheduler().runTaskLater(this, () -> {
            this.lobbyManager.cleanupOldHolograms();
            this.lobbyManager.loadFromStore(lobbyData, tournamentManager);
        }, 80L);

        // Register Listeners
        getServer().getPluginManager().registerEvents(new TagListener(this), this);
        getServer().getPluginManager().registerEvents(new AdminListener(this), this);


        // Register Command (We'll simplify for the MVP)
        TagCommand tagCommand = new TagCommand(this);
        getCommand("ptag").setExecutor(tagCommand);
        getCommand("ptag").setTabCompleter(tagCommand);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        getServer().getScheduler().cancelTasks(this);
        this.lobbyManager.cleanupOldHolograms();
        this.tournamentManager.getTeams().forEach(TagTeam::fullCleanup);
    }

    public GameManager getGameManager() { return gameManager; }
    public TournamentManager getTournamentManager() { return tournamentManager; }
    public LobbyManager getLobbyManager() { return lobbyManager; }
    public LobbyData getLobbyData() { return lobbyData; }

    public Location getLobbySpawn() { return new Location(Bukkit.getWorlds().get(0), 0.5, 5, 70.5);
    }
}
