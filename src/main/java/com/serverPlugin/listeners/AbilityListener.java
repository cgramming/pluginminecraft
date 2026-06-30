package com.serverPlugin.listeners;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.*;
import org.bukkit.entity.HappyGhast;

import java.util.UUID;

public class AbilityListener implements Listener {

    private final ServerPlugin plugin;

    public AbilityListener(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    /** Warden Blast: Strongest Man crouches and punches */
    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        // Check if Richest Man right-clicks their own ghast to ride it
        if (plugin.getTitleManager().isRichestMan(uuid)) {
            Entity clicked = event.getRightClicked();
            HappyGhast myGhast = plugin.getAbilityManager().getRichestGhast(uuid);
            if (myGhast != null && clicked.getUniqueId().equals(myGhast.getUniqueId())) {
                // Mount the player on the ghast
                myGhast.addPassenger(player);
                player.sendMessage(ChatColor.GOLD + "You are riding your Happy Ghast!");
            }
        }
    }
    @EventHandler
    public void onTarget(org.bukkit.event.entity.EntityTargetLivingEntityEvent event) {

        if (!(event.getTarget() instanceof Player player)) return;
        if((event.getEntity() instanceof Zombie zombie)) {
            if (plugin.getTitleManager().isKing(player.getUniqueId()) && plugin.getAbilityManager().isKingZombie(player.getUniqueId(), zombie)) {
                event.setCancelled(true);
            }
        }
    }
    @EventHandler
    public void onDismount(EntityDismountEvent e) {
        if (!(e.getDismounted() instanceof HappyGhast ghast)) return;
        if (!(e.getEntity() instanceof Player player)) return;

        HappyGhast stored = plugin.getAbilityManager().richestGhasts.remove(player.getUniqueId());
        if (stored != null) {
            ghast.remove();
        }
    }

    /** Warden Blast triggered on attack while sneaking */
    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        Player attacker = (Player) event.getDamager();
        UUID uuid = attacker.getUniqueId();

        // Only Strongest Man can use warden blast
        if (!plugin.getTitleManager().isStrongestMan(uuid)) return;

        // Must be sneaking to activate
        if (!attacker.isSneaking()) return;

        // Cancel normal hit and do warden blast instead
        event.setCancelled(true);
        plugin.getAbilityManager().useWardenBlast(attacker);
    }

    /** Keep ghast boosted for Richest Man */
    @EventHandler
    public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
        // No action needed here; sneak is checked in attack handler
    }

    /** Boost ghast speed for Richest Man via mount speed override */
    @EventHandler
    public void onVehicleMove(org.bukkit.event.vehicle.VehicleMoveEvent event) {
        Entity vehicle = event.getVehicle();
        if (!(vehicle instanceof HappyGhast)) return;

        HappyGhast ghast = (HappyGhast) vehicle;
        if (ghast.getPassengers().isEmpty()) return;

        Entity passenger = ghast.getPassengers().get(0);
        if (!(passenger instanceof Player)) return;

        Player rider = (Player) passenger;
        UUID uuid = rider.getUniqueId();

        // Only Richest Man can ride — eject anyone else
        if (!plugin.getTitleManager().isRichestMan(uuid)) {
            ghast.eject();
            rider.sendMessage(ChatColor.RED + "Only the Richest Man can ride this ghast!");
            return;
        }

        // Apply speed boost to rider
        double multiplier = plugin.getConfig().getDouble("abilities.ghast-speed-multiplier", 2.0);
        rider.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.SPEED, 40, (int)(multiplier * 2), true, false));
    }
}
