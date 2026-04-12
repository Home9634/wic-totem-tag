package me.home4.heartseries.wictotemtag.listeners;

import me.home4.heartseries.wictotemtag.WICTotemTag;
import me.home4.heartseries.wictotemtag.game.TagTeam;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class TagListener implements Listener {
    private final WICTotemTag plugin;


    public TagListener(WICTotemTag plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPunch(EntityDamageByEntityEvent event) {
        event.setDamage(0);
        if (plugin.getGameManager().isGlobalPaused()) {
            event.setCancelled(true);
            return;
        }

        if (!(event.getDamager() instanceof Player attacker && event.getEntity() instanceof Player victim)) return;

        var game = plugin.getGameManager().getGameByPlayer(attacker);
        if (game == null || game.isFrozen()) return;

        if (!game.isHoldingTotem(victim)) return;
        if (game.hasImmunity(victim)) {
            attacker.sendMessage("§cThat player is briefly immune!");
            return;
        }

        TagTeam attackerTeam = game.getPlayerTeam(attacker);
        TagTeam victimTeam = game.getPlayerTeam(victim);

        if (attackerTeam == null || victimTeam == null) return; // Not in game
        if (attackerTeam == victimTeam) {
            attacker.sendMessage("§cYou cannot steal from your own teammate!");
            return;
        }

        if (game.isHoldingTotem(attacker)) {
            attacker.sendMessage("§cYou already have a totem! You can't carry another.");
            return;
        }

        game.removeTotem(victim);
        game.addTotem(attacker);
        game.applyImmunity(attacker, 3);

        victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 40, 1));
        victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 2));
        attacker.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 1));
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (event.getItemDrop().getItemStack().getType() == Material.TOTEM_OF_UNDYING) {
            // You cannot drop the totem!
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        // Prevent them from moving the totem
        if (event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.TOTEM_OF_UNDYING) {
            // You can't move it out of your main inventory slots
        }
    }

    @EventHandler
    public void onPickup(org.bukkit.event.entity.EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getItem().getItemStack().getType() != Material.TOTEM_OF_UNDYING) return;

        var game = plugin.getGameManager().getGameByPlayer(player);
        if (game == null) return;

        if (game.isHoldingTotem(player)) {
            event.setCancelled(true); // Let it stay on the ground for someone else
            return;
        }

        game.addTotem(player);
        event.getItem().remove();
        event.setCancelled(true);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent event) {
        // Prevent pressing 'F' to swap the totem out of the offhand
        if (event.getMainHandItem().getType() == Material.TOTEM_OF_UNDYING ||
                event.getOffHandItem().getType() == Material.TOTEM_OF_UNDYING) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        player.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, PotionEffect.INFINITE_DURATION, 1, false, false, false));

        var game = plugin.getGameManager().getGameByPlayer(player);
        if (game == null) {
            player.setGravity(true);
            return;
        };

        if (game.isFrozen() || plugin.getGameManager().isGlobalPaused()) {
            // Check if they actually moved their position, not just their head
            if ((game.isFrozen() || plugin.getGameManager().isGlobalPaused()) && player.getGameMode().equals(GameMode.CREATIVE)) {
                player.setGravity(true);
                return;
            }
            if (event.getFrom().getX() != event.getTo().getX() || event.getFrom().getZ() != event.getTo().getZ()) {
                player.setGravity(false);
                event.setTo(event.getFrom()); // Teleport them back to where they were
                return;
            }
        }
        player.setGravity(true);

    }


    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLobbyInteract(PlayerInteractEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null || event.getClickedBlock().getType() != Material.LODESTONE) return;

        // Check if the game is NOT active
        if (plugin.getGameManager().getGameByPlayer(event.getPlayer()) == null) {
            plugin.getLobbyManager().handleInteraction(event.getPlayer(), event.getClickedBlock().getLocation());
            event.setCancelled(true); // Don't let them interact with the lodestone's menu if it had one
        }
    }
}
