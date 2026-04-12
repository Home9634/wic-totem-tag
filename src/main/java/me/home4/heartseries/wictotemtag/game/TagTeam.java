package me.home4.heartseries.wictotemtag.game;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.*;

public class TagTeam {
    private final String name;
    private final NamedTextColor color;
    private final Set<UUID> players = new HashSet<>();
    private final BossBar bossBar;
    private final Scoreboard scoreboard;
    private final List<RoundResult> roundHistory = new ArrayList<>();

    private int matchScore = 0; // Totem seconds in the current match
    private int tournamentWins = 0; // Rounds won overall
    private int totalTournamentSeconds = 0;

    public TagTeam(String name, NamedTextColor color) {
        this.name = name;
        this.color = color;
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.bossBar = BossBar.bossBar(Component.text("Waiting..."), 1.0f, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
    }

    public void syncTeams(Collection<TagTeam> allTournamentTeams) {
        for (TagTeam otherTeam : allTournamentTeams) {
            // Create a team on THIS scoreboard for the other team
            // Prefix with A_, B_, C_ based on order if you want specific Tab sorting
            Team t = this.scoreboard.getTeam(otherTeam.getName());
            if (t == null) t = this.scoreboard.registerNewTeam(otherTeam.getName());

            t.color(otherTeam.getColor()); // Set the glow/name color
            t.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);

            // Add all players of that team to this team-slot on this board
            for (UUID uuid : otherTeam.getPlayers()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) t.addEntry(p.getName());
            }
        }
    }

    public void addPlayer(Player player) {
        players.add(player.getUniqueId());
        player.setScoreboard(this.scoreboard);
        player.showBossBar(bossBar);
        player.setScoreboard(scoreboard);
    }

    public void removePlayer(Player player) {
        players.remove(player.getUniqueId());
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        player.setGlowing(false);
        player.hideBossBar(bossBar);
    }

    public String getRoundHistoryString(int totalRounds) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < totalRounds; i++) {
            if (i < roundHistory.size()) {
                sb.append(roundHistory.get(i).getIcon()).append(" ");
            } else {
                sb.append(RoundResult.EMPTY.getIcon()).append(" ");
            }
        }
        return sb.toString();
    }


    public void updateUI(int timeLeft, int opponentScore, boolean paused) {
        Component title = Component.text()
                .append(Component.text("YOU: " + matchScore, color))
                .append(Component.text("  |  ", NamedTextColor.GRAY))
                .append(Component.text(timeLeft + "s" + (paused ? "(PAUSED)" : ""), NamedTextColor.YELLOW))
                .append(Component.text("  |  ", NamedTextColor.GRAY))
                .append(Component.text("THEM: " + opponentScore, NamedTextColor.WHITE))
                .build();
        bossBar.name(title);
        bossBar.progress((float) timeLeft / 90.0f);
    }

    public void updateDowntimeUI(int seconds) {
        // Formatting the title: e.g., "NEXT ROUND: 12s"
        net.kyori.adventure.text.Component title = net.kyori.adventure.text.Component.text()
                .append(net.kyori.adventure.text.Component.text("NEXT ROUND: ", net.kyori.adventure.text.format.NamedTextColor.YELLOW, net.kyori.adventure.text.format.TextDecoration.BOLD))
                .append(net.kyori.adventure.text.Component.text(seconds + "s", net.kyori.adventure.text.format.NamedTextColor.WHITE))
                .build();

        bossBar.name(title);

        // Smoothly decrease the progress bar (from 1.0 down to 0.0)
        // 15.0 is your max downtime duration
        float progress = Math.max(0.0f, (float) seconds / 15.0f);
        bossBar.progress(progress);

        // Set color to WHITE or YELLOW to distinguish from match play
        bossBar.color(net.kyori.adventure.bossbar.BossBar.Color.WHITE);
    }

    // Logic to hide the bar from everyone without unregistering the team
    public void hideBossBar() {
        for (UUID uuid : players) {
            Player p = Bukkit.getPlayer(uuid);
            System.out.println("Attempt clearing Boss Bar for " + uuid);
            if (p != null) {
                System.out.println("Clearing Boss Bar for " + p.getName());
                p.hideBossBar(bossBar);
            }
        }
    }

    public void setBossbarWaiting() {
        bossBar.name(Component.text("Waiting..."));
        bossBar.progress(1.0f);
    }

    public void statsCleanup() {
        this.roundHistory.clear();
        this.tournamentWins = 0;
        this.totalTournamentSeconds = 0;
        this.matchScore = 0;
    }

    // Full tournament cleanup (unregisters the MC team)
    public void fullCleanup() {
        hideBossBar();
        statsCleanup();
        this.players.clear();
        for (String teamName : scoreboard.getTeams().stream().map(Team::getName).toList()) {
            Team t = scoreboard.getTeam(teamName);
            if (t != null) t.unregister();
        }
    }

    public void prepTourney() {
        statsCleanup();
        for (UUID uuid : players) {
            Player p = Bukkit.getPlayer(uuid);
            System.out.println("Attempt showing Boss Bar for " + uuid);
            if (p != null) {
                System.out.println("Showing Boss Bar for " + p.getName());
                p.showBossBar(bossBar);
            }
        }
    }


    public void recordResult(RoundResult result) {
        roundHistory.add(result);
        if (result == RoundResult.WIN) {
            tournamentWins++;
        }

        totalTournamentSeconds += matchScore;
        resetMatchScore();
    }

    public String getHistorySlice(int start, int end, int totalRounds) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < end; i++) {
            if (i >= totalRounds) break; // Don't show icons for rounds that don't exist

            if (i < roundHistory.size()) {
                sb.append(roundHistory.get(i).getIcon()).append(" ");
            } else {
                sb.append("§8[ ] ");
            }
        }
        return sb.toString();
    }

    public void resetMatchScore() { this.matchScore = 0; }

    // Getters
    public String getName() { return name; }
    public NamedTextColor getColor() { return color; }
    public Set<UUID> getPlayers() { return players; }
    public int getTournamentWins() { return tournamentWins; }
    public int getMatchScore() { return matchScore; }
    public void addMatchScore(int points) { this.matchScore += points; }
    public int getTotalTournamentSeconds() {
        return totalTournamentSeconds;
    }

    public Scoreboard getScoreboard() {
        return scoreboard;
    }

    public BossBar getBossBar() {
        return bossBar;
    }
}