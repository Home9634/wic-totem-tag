package me.home4.heartseries.wictotemtag.game;

import me.home4.heartseries.wictotemtag.WICTotemTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LobbyManager {
    private final Map<Location, TagTeam> lodestoneRegistry = new HashMap<>();
    private final Map<TagTeam, TextDisplay> holograms = new HashMap<>();
    private boolean joinLocked = false;

    // Filter out the monotone colors as requested
    private final List<NamedTextColor> allowedColors = List.of(
            NamedTextColor.RED, NamedTextColor.GOLD, NamedTextColor.YELLOW,
            NamedTextColor.GREEN, NamedTextColor.DARK_GREEN, NamedTextColor.AQUA,
            NamedTextColor.DARK_AQUA, NamedTextColor.BLUE, NamedTextColor.LIGHT_PURPLE,
            NamedTextColor.DARK_PURPLE
    );

    public void registerLodestone(Location loc, TagTeam team) {
        lodestoneRegistry.put(loc, team);

        // Check if we already have a hologram for this team
        TextDisplay display = holograms.get(team);
        Location spawnLoc = loc.clone().add(0.5, 1.5, 0.5);

        if (display != null && display.isValid()) {
            // THE FIX: Move the existing entity to the new lodestone
            display.teleport(spawnLoc);
        }

        updateHologram(team, loc);
    }

    public void handleInteraction(Player player, Location clickedLoc) {
        if (joinLocked) {
            player.sendMessage("§cTeams are currently locked!");
            return;
        }

        TagTeam newTeam = lodestoneRegistry.get(clickedLoc);
        if (newTeam == null) return;

        if (newTeam.getPlayers().size() >= 4) {
            player.sendMessage("§cThis team is full!");
            return;
        }

        WICTotemTag plugin = WICTotemTag.getPlugin(WICTotemTag.class);

        plugin.getTournamentManager().getTeams().forEach(t -> t.removePlayer(player));

        newTeam.addPlayer(player);
        player.sendMessage(Component.text("§aJoined Team " + newTeam.getName()));

        plugin.getTournamentManager().syncAllScoreboards();

        // Update all holograms to show new player counts
        updateHolograms();
    }

    public void loadFromStore(LobbyData data, TournamentManager tm) {
        // Loop through all colors that aren't monotone
        for (NamedTextColor color : allowedColors) {
            String name = color.toString().toLowerCase();
            Location loc = data.loadLodestone(name);
            // System.out.println(data.loadLodestone(name));

            if (loc != null) {
                // Find or create the team in the TournamentManager
                TagTeam team = tm.getTeamByColor(color);
                registerLodestone(loc, team);
            }
        }
    }

    public void updateHolograms() {
        lodestoneRegistry.forEach((loc, t) -> updateHologram(t, loc));
    }

    private void updateHologram(TagTeam team, Location loc) {
        TextDisplay display = holograms.get(team);
        if (display == null || !display.isValid()) {
            // Spawn 1.5 blocks above the lodestone
            Location spawnLoc = loc.clone().add(0.5, 1.5, 0.5);
            display = (TextDisplay) loc.getWorld().spawnEntity(spawnLoc, EntityType.TEXT_DISPLAY);
            display.setBillboard(Display.Billboard.CENTER);
            holograms.put(team, display);
        }

        Component text = Component.text()
                .append(Component.text("§l" + team.getName().toUpperCase() + "\n"))
                .append(Component.text("§7Players: " + team.getPlayers().size() + "/4"))
                .build();
        display.text(text);
    }

    public void cleanupOldHolograms() {
        // Kill every TextDisplay in the world to start fresh
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            world.getEntitiesByClass(TextDisplay.class).forEach(display -> {
                // Check if the text contains "PLAYERS" to ensure it's one of ours
                // and not a random display entity from another plugin
//                System.out.println(display.text());
                display.remove();
            });
        }
        holograms.clear();
    }

    public void setJoinLocked(boolean locked) { this.joinLocked = locked; }
    public List<NamedTextColor> getAllowedColors() { return allowedColors; }
}
