package me.home4.heartseries.wictotemtag.commands;

import me.home4.heartseries.wictotemtag.WICTotemTag;
import me.home4.heartseries.wictotemtag.game.GameInstance;
import me.home4.heartseries.wictotemtag.game.TagTeam;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
public class TagCommand implements CommandExecutor, TabCompleter {

    private final WICTotemTag plugin;

    public TagCommand(WICTotemTag plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("ptag.admin")) {
            sender.sendMessage(Component.text("§cNo permission. Only Operators can use this!"));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§cUsage: /ptag <team|match|tourney>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "team":
                handleTeamBranch(sender, args);
                break;
            case "match":
                handleMatchBranch(sender, args);
                break;
            case "tourney":
                handleTourneyBranch(sender, args);
                break;
            default:
                sender.sendMessage("§cUnknown command. Use: team, match, or tourney.");
                break;
        }
        return true;
    }

    private void handleTeamBranch(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /ptag team <setlodestone|add|lock|unlock>");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "setlodestone":
                if (!(sender instanceof Player player)) return;
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /ptag team setlodestone <color>");
                    return;
                }
                var block = player.getTargetBlockExact(5);
                if (block == null || block.getType() != Material.LODESTONE) {
                    player.sendMessage("§cLook at a Lodestone!");
                    return;
                }
                NamedTextColor color = NamedTextColor.NAMES.value(args[2].toLowerCase());
                if (color == null) {
                    player.sendMessage("§cInvalid color!");
                    return;
                }
                TagTeam team = plugin.getTournamentManager().getTeamByColor(color);
                plugin.getLobbyManager().registerLodestone(block.getLocation(), team);
                plugin.getLobbyData().saveLodestone(color.toString(), block.getLocation());
                player.sendMessage("§aLodestone bound to Team " + team.getName());
                break;

            case "add":
                if (args.length < 4) {
                    sender.sendMessage("§cUsage: /ptag team add <player> <color>");
                    return;
                }
                Player target = Bukkit.getPlayer(args[2]);
                TagTeam targetTeam = plugin.getTournamentManager().getTeamByColorName(args[3]);
                if (target == null || targetTeam == null) {
                    sender.sendMessage("§cPlayer or Team color not found.");
                    return;
                }
                plugin.getTournamentManager().getTeams().forEach(t -> t.removePlayer(target));
                targetTeam.addPlayer(target);
                plugin.getTournamentManager().syncAllScoreboards();
                plugin.getLobbyManager().updateHolograms();
                sender.sendMessage("§aForced " + target.getName() + " into Team " + targetTeam.getName());
                break;

            case "lock":
                plugin.getLobbyManager().setJoinLocked(true);
                Bukkit.broadcast(Component.text("§c§lTeam selection is now LOCKED!"));
                break;

            case "unlock":
                plugin.getLobbyManager().setJoinLocked(false);
                Bukkit.broadcast(Component.text("§a§lTeam selection is now UNLOCKED!"));
                break;
        }
    }

    private void handleMatchBranch(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /ptag match <restart>");
            return;
        }

        if (args[1].equalsIgnoreCase("restart")) {
            // TODO: Implement plu  gin.getGameManager().restartAllActiveMatches()
            // This should teleport players back to arena spawns and reset the 90s timer.
            sender.sendMessage("§aRestarting current match(es)...");
        }

        if (args[1].equalsIgnoreCase("stopmusic")) {
            plugin.getGameManager().getActiveGames().values().forEach(GameInstance::stopMusic);
            sender.sendMessage("§aMusic stopped for all active matches.");
        }
    }

    private void handleTourneyBranch(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /ptag tourney <start|stop|pause|resume|results>");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "start":
                if (plugin.getTournamentManager().getTeamsCount() < 2) {
                    sender.sendMessage("§cNot enough teams registered!");
                    return;
                }
                plugin.getTournamentManager().startTournament();
                sender.sendMessage("§aTournament started!");
                break;

            case "pause":
                plugin.getTournamentManager().pause();
                break;

            case "resume":
                plugin.getTournamentManager().resume();
                sender.sendMessage("§aResuming tournament...");
                break;

            case "stop":
                plugin.getTournamentManager().stopTournament();
                sender.sendMessage("§cTournament stopped and reset.");
                break;

            case "results":
                // TODO: Implement plugin.getTournamentManager().broadcastResults()
                // This should print the sorted leaderboard (Wins | Seconds) to chat.
                plugin.getTournamentManager().broadcastResults();
                sender.sendMessage("§eDisplaying current tournament results...");
                break;
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> suggestions = new ArrayList<>();

        if (args.length == 1) {
            StringUtil.copyPartialMatches(args[0], Arrays.asList("team", "match", "tourney"), suggestions);
        }
        else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("team")) {
                StringUtil.copyPartialMatches(args[1], Arrays.asList("setlodestone", "add", "lock", "unlock"), suggestions);
            } else if (args[0].equalsIgnoreCase("match")) {
                StringUtil.copyPartialMatches(args[1], Arrays.asList("restart", "stopmusic"), suggestions);
            } else if (args[0].equalsIgnoreCase("tourney")) {
                StringUtil.copyPartialMatches(args[1], Arrays.asList("start", "stop", "pause", "resume", "results"), suggestions);
            }
        }
        else if (args.length == 3) {
            if (args[0].equalsIgnoreCase("team")) {
                if (args[1].equalsIgnoreCase("setlodestone")) {
                    List<String> colors = plugin.getLobbyManager().getAllowedColors().stream()
                            .map(c -> c.toString().toUpperCase()).collect(Collectors.toList());
                    StringUtil.copyPartialMatches(args[2], colors, suggestions);
                } else if (args[1].equalsIgnoreCase("add")) {
                    return null; // Online players
                }
            }
        }
        else if (args.length == 4) {
            if (args[0].equalsIgnoreCase("team") && args[1].equalsIgnoreCase("add")) {
                List<String> teams = plugin.getTournamentManager().getTeams().stream()
                        .map(TagTeam::getName).collect(Collectors.toList());
                StringUtil.copyPartialMatches(args[3], teams, suggestions);
            }
        }

        return suggestions;
    }
}
