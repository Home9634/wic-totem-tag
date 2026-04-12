package me.home4.heartseries.wictotemtag.listeners;

import me.home4.heartseries.wictotemtag.WICTotemTag;
import me.home4.heartseries.wictotemtag.game.GameInstance;
import me.home4.heartseries.wictotemtag.game.TagTeam;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class AdminListener implements Listener {
    private final WICTotemTag plugin;


    public AdminListener(WICTotemTag plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // 1. If the tournament IS NOT running, remove them from the team
        if (!plugin.getTournamentManager().isGameRunning()) {
            // Find their team and remove them
            for (TagTeam team : plugin.getTournamentManager().getTeams()) {
                if (team.getPlayers().contains(player.getUniqueId())) {
                    team.removePlayer(player);

                    // Update the lobby holograms so the count goes down
                    plugin.getLobbyManager().updateHolograms();
                    break;
                }
            }
            plugin.getTournamentManager().removeFromAllScoreboards(player);
        }

        plugin.getTournamentManager().syncAllScoreboards();

        // 2. If the tournament IS running, we do NOTHING.
        // This keeps them in the team registry so they can rejoin.
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Default setup for everyone
        player.setGameMode(GameMode.ADVENTURE);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, PotionEffect.INFINITE_DURATION, 1, false, false));

        if (plugin.getTournamentManager().isGameRunning()) {
            // TOURNAMENT IS ACTIVE: Check if this player belongs to a team
            TagTeam playerTeam = null;
            for (TagTeam team : plugin.getTournamentManager().getTeams()) {
                if (team.getPlayers().contains(player.getUniqueId())) {
                    playerTeam = team;
                    break;
                }
            }

            if (playerTeam != null) {
                // REJOINING PLAYER: Restore their UI
                player.setScoreboard(playerTeam.getScoreboard());
                player.showBossBar(playerTeam.getBossBar());

                // Check if they are currently in a match
                GameInstance currentMatch = plugin.getGameManager().getGameByPlayer(player);
                if (currentMatch != null) {
                    // Optional: Teleport them back to their arena spawn
                    // so they aren't stuck in the lobby while the match is live
                    // player.teleport(currentMatch.getArena().getTeamSpawnForPlayer(player));
                    player.sendMessage("§aTournament is live! Restoring your team status...");
                }
            } else {
                // SPECTATOR: Someone joined who isn't on a team
                player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
                player.teleport(plugin.getLobbySpawn());
                player.sendMessage("§eA tournament is currently in progress. You are spectating.");
            }
        } else {
            // NO TOURNAMENT: Everyone goes to lobby
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            player.teleport(plugin.getLobbySpawn());
        }
    }

    @EventHandler
    public void onBlockInteract(org.bukkit.event.player.PlayerInteractEvent event) {
        // 1. Only care about right-clicking blocks
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;

        // 2. Check if the block is any type of Trapdoor
        if (org.bukkit.Tag.TRAPDOORS.isTagged(event.getClickedBlock().getType())) {

            // 3. Bypass for Creative mode admins
            if (event.getPlayer().getGameMode() == org.bukkit.GameMode.CREATIVE) return;

            // 4. Cancel the interaction
            event.setCancelled(true);
        }
    }
}
