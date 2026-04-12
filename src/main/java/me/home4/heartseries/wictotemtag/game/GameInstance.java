package me.home4.heartseries.wictotemtag.game;

import me.home4.heartseries.wictotemtag.WICTotemTag;
import me.home4.heartseries.wictotemtag.ui.ScoreboardHandler;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class GameInstance {
    private final UUID id = UUID.randomUUID();
    private final List<TagTeam> teams = new ArrayList<>();
    private final Set<UUID> currentHolders = new HashSet<>();
    private int timeLeft = 90;
    private boolean isActive = false;
    private boolean isFrozen = false;
    private final GameManager manager;
    private final Arena arena;
    private final ScoreboardHandler sidebar = new ScoreboardHandler();
    private final Map<UUID, Long> immunity = new HashMap<>();



    public GameInstance(GameManager manager, TagTeam t1, TagTeam t2, Arena arena) {
        this.manager = manager;
        this.teams.add(t1);
        if (t2 != null) this.teams.add(t2);
        this.arena = arena;
    }

    public void start() {
        this.isActive = true;
        this.arena.setInUse(true);

        // Teleport Team 1
        List<UUID> t1Uuids = new ArrayList<>(teams.get(0).getPlayers());
        for (int i = 0; i < t1Uuids.size(); i++) {
            Player p = Bukkit.getPlayer(t1Uuids.get(i));
            if (p != null) {
                p.teleport(arena.getTeam1Spawn(i));
            }
        }

        // Teleport Team 2 (if not a Ghost match)
        if (teams.size() > 1) {
            List<UUID> t2Uuids = new ArrayList<>(teams.get(1).getPlayers());
            for (int i = 0; i < t2Uuids.size(); i++) {
                Player p = Bukkit.getPlayer(t2Uuids.get(i));
                if (p != null) p.teleport(arena.getTeam2Spawn(i));
            }
            spawnTotems();
        }

        for (TagTeam team : teams) {
            for (UUID uuid : team.getPlayers()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) {
                    sidebar.updateSidebar(p, team, manager.getPlugin().getTournamentManager(), this);
                }
            }
        }

        this.isActive = true;
        this.isFrozen = true;

        teams.forEach(t -> t.updateUI(timeLeft, getOpponent(t) != null ? getOpponent(t).getMatchScore() : 0, false));

        new BukkitRunnable() {
            int countdown = 5;
            @Override
            public void run() {
                if (countdown > 0) {
                    matchMessage(Component.text("§eStarting in " + countdown + "..."));
                    countdown--;
                    return;
                }

                if (isFrozen) {
                    isFrozen = false; // Release the players
                    matchMessage(Component.text("§a§lGO!"));

                    startMusic();
                }

                if (timeLeft <= 0 || !isActive) {
                    finish();
                    stopMusic();
                    this.cancel();
                    return;
                }

                tickLogic();
            }
        }.runTaskTimer(Bukkit.getPluginManager().getPlugin("WICTotemTag"), 0L, 20L);
    }

    private void spawnTotems() {
        for (int i = 0; i < 2; i++) {
            Location loc = arena.getTotemSpawn(i);
            Item dropped = loc.getWorld().dropItem(loc, new ItemStack(Material.TOTEM_OF_UNDYING));
            dropped.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
        }
//        Bukkit.broadcast(net.kyori.adventure.text.Component.text("§6§lTOTEMS HAVE SPAWNED!", net.kyori.adventure.text.format.NamedTextColor.GOLD));
    }

    private void tickLogic() {
        // 1. Add scores based on totem holders
        for (UUID uuid : currentHolders) {
            if (manager.isGlobalPaused()) {
                // Optional: Update BossBar to show "PAUSED"
                teams.forEach(t -> t.updateUI(timeLeft, getOpponent(t) != null ? getOpponent(t).getMatchScore() : 0, true));
                return;
            }
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) continue;
            TagTeam team = getPlayerTeam(player);
            if (team != null) team.addMatchScore(1); // 1 point per second per totem
        }

        if (manager.isGlobalPaused()) {
            return;
        }

        for (TagTeam team : teams) {
            // Update the BossBar
            int enemyScore = getOpponent(team) != null ? getOpponent(team).getMatchScore() : 0;

            team.updateUI(timeLeft, enemyScore, manager.isGlobalPaused());
        }
        timeLeft--;
    }

    public void startMusic() {
        stopMusic(); // Safety check: stop any existing music first
        for (TagTeam team : teams) {
            for (UUID uuid : team.getPlayers()) {
                org.bukkit.entity.Player p = org.bukkit.Bukkit.getPlayer(uuid);
                if (p != null) {
                    p.playSound(p.getLocation(), Sound.MUSIC_DISC_MELLOHI, org.bukkit.SoundCategory.AMBIENT, 1000f, 1f);
                }
            }
        }
    }

    public void stopMusic() {
//        System.out.println("Stopping Music");
        for (TagTeam team : teams) {
            for (UUID uuid : team.getPlayers()) {
                Player p = Bukkit.getPlayer(uuid);
//                System.out.println(p);
                if (p != null) {
                    p.stopSound(Sound.MUSIC_DISC_MELLOHI, SoundCategory.AMBIENT);
                }
            }
        }
    }

    public TagTeam getPlayerTeam(Player player) {
        return teams.stream()
                .filter(t -> t.getPlayers().contains(player.getUniqueId()))
                .findFirst().orElse(null);
    }

    public boolean isPlayerInGame(Player p) {
        return getPlayerTeam(p) != null;
    }

    public void addTotem(Player player) {
        currentHolders.add(player.getUniqueId());
        player.getInventory().setItemInOffHand(new ItemStack(Material.TOTEM_OF_UNDYING));
        player.setGlowing(true);
//        player.sendMessage("§6§lYou have a Totem!");
    }

    public void removeTotem(Player player) {
        currentHolders.remove(player.getUniqueId());
        player.getInventory().setItemInOffHand(null);
        player.setGlowing(false);
    }

    public boolean isHoldingTotem(Player player) {
        return currentHolders.contains(player.getUniqueId());
    }

    public void finish() {
        if (!isActive) return;
        isActive = false;

        TagTeam t1 = teams.get(0);
        if (teams.size() > 1) {
            TagTeam t2 = teams.get(1);
            // Standard Win/Loss/TIe logic
            Bukkit.broadcast(Component.text("§6§lMATCH OVER: §f" + t1.getName() + " vs " + t2.getName()));
            if (t1.getMatchScore() == t2.getMatchScore()) {
                t1.recordResult(RoundResult.TIE);
                t2.recordResult(RoundResult.TIE);
            } else {
                boolean t1Won = t1.getMatchScore() >= t2.getMatchScore(); // Tie goes to T1, will change to draw in the future
                t1.recordResult(t1Won ? RoundResult.WIN : RoundResult.LOSS);
                t2.recordResult(!t1Won ? RoundResult.WIN : RoundResult.LOSS);
                Bukkit.broadcast(Component.text("§eWinner: " + (t1Won ? t1.getName() : t2.getName())));
            }
        } else {
            // GHOST MATCH logic
            t1.recordResult(RoundResult.WIN); // Automatic win
            Bukkit.broadcast(Component.text("§6§lMATCH OVER: §f" + t1.getName() + " (Ghost Match)"));
            Bukkit.broadcast(Component.text("§eWinner: " + t1.getName()));
        }

        // 2. Cleanup Players in this match
        for (TagTeam team : teams) {
            for (UUID uuid : team.getPlayers()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) {
                    p.getInventory().clear();
                    p.setGlowing(false); // Reset until next round
                    sidebar.updateSidebar(p, team, manager.getPlugin().getTournamentManager(), this);
                    p.stopSound(Sound.MUSIC_DISC_MELLOHI);
                }
            }
            team.setBossbarWaiting();
            team.resetMatchScore();
        }

        stopMusic();

        // 3. Remove THIS game from the manager
        cleanupArena();
        manager.removeGame(id);
        this.arena.setInUse(false);

    }

    public void cleanupArena() {
        // Search the arena area for dropped totems
        arena.getCenter().getWorld().getNearbyEntities(arena.getCenter(), 100, 50, 100).forEach(entity -> {
            if (entity instanceof org.bukkit.entity.Item item) {
                if (item.getItemStack().getType() == Material.TOTEM_OF_UNDYING) {
                    item.remove();
                }
            }
        });
    }

    public void applyImmunity(Player p, int seconds) {
        immunity.put(p.getUniqueId(), System.currentTimeMillis() + (seconds * 1000L));
    }

    public boolean hasImmunity(Player p) {
        return immunity.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis();
    }

    private void matchMessage(Component message) {
        for (TagTeam team : teams) {
            for (UUID uuid : team.getPlayers()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) p.sendMessage(message);
            }
        }
    }

    private void matchTitle(Title title) {
        for (TagTeam team : teams) {
            for (UUID uuid : team.getPlayers()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) p.showTitle(title);
            }
        }
    }

    public boolean isFrozen() { return isFrozen; }
    public UUID getId() { return id; }
    public TagTeam getOpponent(TagTeam myTeam) {
        if (teams.size() < 2) return null; // Ghost match
        return teams.get(0) == myTeam ? teams.get(1) : teams.get(0);
    }
}
