package me.home4.heartseries.wictotemtag.ui;

import me.home4.heartseries.wictotemtag.game.GameInstance;
import me.home4.heartseries.wictotemtag.game.TagTeam;
import me.home4.heartseries.wictotemtag.game.TournamentManager;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.List;

public class ScoreboardHandler {

    public void updateSidebar(Player player, TagTeam playerTeam, TournamentManager tm, GameInstance currentMatch) {
        Scoreboard board = playerTeam.getScoreboard();
        Objective obj = board.getObjective("tournament");
        if (obj == null) {
            obj = board.registerNewObjective("tournament", Criteria.DUMMY, Component.text("§6§lTOTEM TAG"));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        }

        // Clear previous entries
        board.getEntries().forEach(board::resetScores);

        int total = tm.getTotalRounds();
        int current = tm.getCurrentRound();

        // Line 1: Rounds [3/7] [W][L]...
        String line1 = "§fRounds [" + current + "/" + total + "] " + playerTeam.getHistorySlice(0, 3, total);
        obj.getScore(line1).setScore(7);

        // Line 2: [L] [ ] [ ] [ ] (Only if there are more than 3 rounds total)
        if (total > 3) {
            String line2 = " " + playerTeam.getHistorySlice(3, 8, total); // Space at start makes the string unique
            obj.getScore(line2).setScore(6);
        }

        // Line 3: Empty
        obj.getScore("§1").setScore(5);

        // Line 4: Total Wins
        obj.getScore("§fTotal Wins: §a" + playerTeam.getTournamentWins()).setScore(4);

        // Line 5: Total Seconds
        obj.getScore("§fTotal Seconds: §e" + playerTeam.getTotalTournamentSeconds()).setScore(3);

        // Line 6: Empty
        obj.getScore("§2").setScore(2);

        // Line 7: Facing
        String facingName = "§7Waiting...";
        if (currentMatch != null) {
            TagTeam opponent = currentMatch.getOpponent(playerTeam);
            facingName = opponent != null ? "§r" + opponent.getName() : "§7Ghost Match";
        }
        obj.getScore("§fFacing: " + facingName).setScore(1);
    }
}
