package me.home4.heartseries.wictotemtag.game;

import me.home4.heartseries.wictotemtag.WICTotemTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;

import java.util.*;

public class TournamentManager {
    private final WICTotemTag plugin;
    private final Map<NamedTextColor, TagTeam> teamRegistry = new LinkedHashMap<>();
    private final List<TagTeam> activeTournamentTeams = new ArrayList<>();

    private final List<Arena> arenaRegistry = new ArrayList<>();

    private final List<MatchPairing> schedule = new ArrayList<>();
    private int currentRound = 0;
    private boolean gameRunning = false;


    public TournamentManager(WICTotemTag plugin) {
        this.plugin = plugin;
    }

    public void setupArenas() {
        org.bukkit.World world = Bukkit.getWorlds().get(0);

        // First Map, Ice Map
        MapLayout basicLayout = new MapLayout("Basic",
                List.of(new Vector(27, -1, 0), new Vector(27, -1, 1), new Vector(27, -1, -1), new Vector(28, -1, 0)), // T1 Offsets
                90F,
                List.of(new Vector(-27, -1, 0), new Vector(-27, -1, 1), new Vector(-27, -1, -1), new Vector(-28, -1, 0)), // T2 Offsets
                -90F,
                List.of(new Vector(17, 2, 0), new Vector(-17, 2, 0)) // Totem Offsets
        );

        arenaRegistry.add(new Arena(new Location(world, 0.5, 4, 0.5), basicLayout));
        arenaRegistry.add(new Arena(new Location(world, -199.5, 4, 0.5), basicLayout));
        arenaRegistry.add(new Arena(new Location(world, -198.5, 4, -198.5), basicLayout));
        arenaRegistry.add(new Arena(new Location(world, 1.5, 4, -198.5), basicLayout));
    }

    public Arena findAvailableArena() {
        return arenaRegistry.stream().filter(a -> !a.isInUse()).findFirst().orElse(null);
    }

    public void generateSchedule() {
        schedule.clear();
        List<TagTeam> teams = new ArrayList<>(getTeams());
        if (teams.size() % 2 != 0) teams.add(null); // Ghost team for odd numbers

        int rounds = teams.size() - 1;
        int halfSize = teams.size() / 2;

        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < halfSize; i++) {
                TagTeam t1 = teams.get(i);
                TagTeam t2 = teams.get(teams.size() - 1 - i);
                schedule.add(new MatchPairing(r + 1, t1, t2));
            }
            TagTeam last = teams.remove(teams.size() - 1);
            teams.add(1, last);
        }
    }

    public void startRound() {
        List<MatchPairing> currentMatches = getMatchesForRound(currentRound);

        for (MatchPairing match : currentMatches) {
            TagTeam t1 = match.team1();
            TagTeam t2 = match.team2();

            // 1. If both are null (shouldn't happen) skip
            if (t1 == null && t2 == null) continue;

            // 2. THE FIX: If the first team is the Ghost, swap them.
            // GameInstance needs team1 to be the real team to function.
            if (t1 == null) {
                t1 = t2;
                t2 = null;
            }

            Arena availableArena = findAvailableArena();

            if (availableArena == null) {
                // Only happens if you have more matches than arenas built
                Bukkit.broadcast(Component.text("§cNot enough arenas! Skipping match."));
                continue;
            }

            // Create the match. If match.team2() is null, GameInstance handles it as solo.
            GameInstance game = new GameInstance(plugin.getGameManager(), t1, t2, availableArena);
            plugin.getGameManager().addGame(game);
        }
    }

    public void startTournament() {
        this.currentRound = 0; // Reset to beginning
        gameRunning = true;
        activeTournamentTeams.clear();
        for (TagTeam team : teamRegistry.values()) {
            if (!team.getPlayers().isEmpty()) {
                activeTournamentTeams.add(team);
                team.prepTourney();
            }
        }
        generateSchedule();    // Create the bracket
        syncAllScoreboards();
        // Start the automated loop for the first round
        runRoundSequence();
    }

    public void runRoundSequence() {
        this.currentRound++;
        if (currentRound > getTotalRounds()) {
//            Bukkit.broadcast(Component.text("§6§lTOURNAMENT COMPLETE!", NamedTextColor.GOLD));
            stopTournament();
            return;
        }


        // 1. DOWNTIME (15 Seconds)
        new BukkitRunnable() {
            int downtime = 15;
            @Override
            public void run() {
                if (plugin.getGameManager().isGlobalPaused()) return; // Wait if paused
                if (plugin.getTournamentManager().getCurrentRound() == 1 && downtime > 5) downtime = 5;
                if (!gameRunning) this.cancel();

                for (TagTeam team : teamRegistry.values()) {
                    team.updateDowntimeUI(downtime);
                }

                if (downtime > 0) {
                    if (downtime <= 5) Bukkit.broadcast(Component.text("§eNext round in " + downtime + "..."));
                    downtime--;
                    return;
                }

                // 2. START THE ROUND
                startRound(); // This spawns the GameInstances and teleports/freezes them

                // 3. WAIT FOR MATCHES TO FINISH
                // We schedule a check to see when all games are done
                waitForMatchEnd();
                this.cancel();
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void waitForMatchEnd() {
        System.out.println("Waiting for match to end");
        new BukkitRunnable() {
            @Override
            public void run() {
                int count = plugin.getGameManager().getActiveGamesCount();
                System.out.println("Count of Games still active:" + count);
                // If there are no active games in the manager, the round is over!
                if (count == 0) {
                    Bukkit.broadcast(Component.text("§aRound " + currentRound + " finished! Updating standings..."));

                    // Start the next round sequence after a 5 second result viewing delay
                    Bukkit.getScheduler().runTaskLater(plugin, () -> runRoundSequence(), 100L);
                    this.cancel();
                }
            }
        }.runTaskTimer(plugin, 100L, 20L); // Check every second
    }

    public void syncAllScoreboards() {
        Scoreboard mainBoard = Bukkit.getScoreboardManager().getMainScoreboard();
        for (TagTeam targetTeam : teamRegistry.values()) {
            Team t = mainBoard.getTeam(targetTeam.getName());
            if (t == null) t = mainBoard.registerNewTeam(targetTeam.getName());

            t.color(targetTeam.getColor());
            t.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);

            // Add the players to this team slot on this specific board
            for (UUID uuid : targetTeam.getPlayers()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) t.addEntry(p.getName());
            }
        }
        // Loop through every team's private scoreboard
        for (TagTeam viewerTeam : teamRegistry.values()) {
            // Tell that team's board to update its knowledge of all other teams
            viewerTeam.syncTeams(teamRegistry.values());
        }
    }

    public void removeFromAllScoreboards(Player player) {
        String playerName = player.getName();

        // 1. Scrub from the Main Scoreboard
        Scoreboard main = Bukkit.getScoreboardManager().getMainScoreboard();
        for (Team t : main.getTeams()) {
            t.removeEntry(playerName);
        }

        // 2. Scrub from every Team's private scoreboard
        for (TagTeam team : teamRegistry.values()) {
            Scoreboard board = team.getScoreboard();
            for (Team t : board.getTeams()) {
                t.removeEntry(playerName);
            }
        }
    }


    public List<MatchPairing> getMatchesForRound(int round) {
        List<MatchPairing> matches = new ArrayList<>();
        for (MatchPairing match : schedule) {
            if (match.round() == round) {
                matches.add(match);
            }
        }
        return matches;
    }

    public int getTeamsCount() {
        return getTeams().size();
    }

    public TagTeam getTeamByColor(NamedTextColor color) {
        if (!teamRegistry.containsKey(color)) {
            TagTeam team = new TagTeam(color.toString(), color);
            teamRegistry.put(color, team);
        }
        syncAllScoreboards();
        return teamRegistry.get(color);
    }

    public TagTeam getTeamByColorName(String name) {
        for (TagTeam team : teamRegistry.values()) {
            if (team.getName().equalsIgnoreCase(name)) return team;
        }
        return null;
    }

    // Helper for the Loop
    public Collection<TagTeam> getTeams() {
        return gameRunning ? activeTournamentTeams : teamRegistry.values();
    }

    public void pause() {
        plugin.getGameManager().setGlobalPaused(true);
        for (GameInstance game : plugin.getGameManager().getActiveGames().values()) {
            game.stopMusic();
        }
    }

    public void resume() {
        new BukkitRunnable() {
        int count = 5;

        @Override
        public void run() {
            if (count > 0) {
                // 1. Create the Title components
                Component mainTitle = Component.text(count, NamedTextColor.YELLOW);
                Component subTitle = Component.text("Resuming Match...", NamedTextColor.GRAY);

                // 2. Show title to everyone
                org.bukkit.Bukkit.getServer().showTitle(Title.title(mainTitle, subTitle));

                // 3. Play sound (Tick sound)
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BIT, 1.0f, 1.0f);
                }

                count--;
            } else {
                // 4. THE RESUME TRIGGER
                plugin.getGameManager().setGlobalPaused(false);

                // 5. Final GO signal
                Component goTitle = Component.text("GO!",NamedTextColor.GREEN);
                Bukkit.getServer().showTitle(Title.title(goTitle, net.kyori.adventure.text.Component.empty()));

                // 6. Final Sound
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 2.0f);
                }

                for (GameInstance game : plugin.getGameManager().getActiveGames().values()) {
                    game.startMusic();
                }

                this.cancel();
            }
        }
    }.runTaskTimer(plugin, 0L, 20L); // Run every 20 ticks (1 second)
    }

    public void stopTournament() {
        plugin.getGameManager().stopAll();

        for (Player player: Bukkit.getOnlinePlayers()) {
            player.teleport(plugin.getLobbySpawn());
            player.getInventory().clear();
        }
        gameRunning = false;

        plugin.getTournamentManager().broadcastResults();
        getTeams().forEach(TagTeam::statsCleanup);
    }

    public void broadcastResults() {
        // 1. Get and Sort teams (Wins first, then Seconds as tie-breaker)
        List<TagTeam> sortedTeams = new ArrayList<>(getTeams());
        sortedTeams.sort(Comparator.comparingInt(TagTeam::getTournamentWins)
                .thenComparingInt(TagTeam::getTotalTournamentSeconds)
                .reversed());

        // 2. Broadcast Header
        Bukkit.broadcast(Component.text("§6§lTOURNAMENT FINAL STANDINGS:", NamedTextColor.GOLD));

        // 3. Format and Loop
        for (int i = 0; i < sortedTeams.size(); i++) {
            TagTeam team = sortedTeams.get(i);

            if (team.getPlayers().isEmpty()) continue;

            // Capitalize name (e.g., "green" -> "Green Team")
            String rawName = team.getName().toLowerCase();
            String formattedName = rawName.substring(0, 1).toUpperCase() + rawName.substring(1) + " Team";

            // Pluralization logic for "Win" and "second"
            String winText = (team.getTournamentWins() == 1) ? "Win" : "Wins";
            String secText = (team.getTotalTournamentSeconds() == 1) ? "second" : "seconds";

            // Final Line: "1. Green Team - 1 Win, 20 seconds"
            String resultLine = String.format("§e%d. %s - %d %s, %d %s",
                    (i + 1),
                    formattedName,
                    team.getTournamentWins(),
                    winText,
                    team.getTotalTournamentSeconds(),
                    secText
            );

            Bukkit.broadcast(Component.text(resultLine));
        }
    }

    public int getCurrentRound() { return currentRound; }
    public int getTotalRounds() { return getTeamsCount() % 2 == 0 ? getTeamsCount() - 1 : getTeamsCount(); }

    public boolean isGameRunning() { return gameRunning; }
}

record MatchPairing(int round, TagTeam team1, TagTeam team2) {}