package com.serverPlugin.managers;

import com.serverPlugin.ServerPlugin;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.bukkit.entity.HappyGhast;

import java.util.*;

public class AbilityManager {

    private final ServerPlugin plugin;

    // King zombie soldiers
    private final Map<UUID, List<Zombie>> kingSoldiers = new HashMap<>();

    // Richest Man ghast
    public final Map<UUID, HappyGhast> richestGhasts = new HashMap<>();

    // Warden blast cooldowns (Strongest Man)
    private final Map<UUID, Long> wardenCooldowns = new HashMap<>();

    // Track which zombies belong to king for removal
    private final Set<UUID> soldierZombieUUIDs = new HashSet<>();

    public AbilityManager(ServerPlugin plugin) {
        this.plugin = plugin;
    }

    // ==================== KING ABILITIES ====================

    public boolean spawnKingZombies(Player king) {
        UUID uuid = king.getUniqueId();
        List<Zombie> existing = kingSoldiers.getOrDefault(uuid, new ArrayList<>());

        // Remove dead/despawned zombies
        existing.removeIf(z -> !z.isValid() || z.isDead());

        if (!existing.isEmpty()) {
            king.sendMessage(ChatColor.RED + "Your zombie soldiers are still active! (" + existing.size() + " remaining)");
            return false;
        }

        int count = plugin.getConfig().getInt("titles.king-zombie-count", 10);
        int duration = plugin.getConfig().getInt("titles.king-zombie-duration", 120);

        List<Zombie> soldiers = new ArrayList<>();
        Location base = king.getLocation();

        for (int i = 0; i < count; i++) {
            double angle = (2 * Math.PI / count) * i;
            double x = base.getX() + Math.cos(angle) * 2;
            double z = base.getZ() + Math.sin(angle) * 2;
            Location spawnLoc = new Location(base.getWorld(), x, base.getY(), z);

            Zombie zombie = (Zombie) base.getWorld().spawnEntity(spawnLoc, EntityType.ZOMBIE);
            zombie.setCustomName(ChatColor.DARK_RED + "♔ Royal Guard");
            zombie.setCustomNameVisible(true);
            zombie.setBaby(false);

            // Gold armor
            zombie.getEquipment().setHelmet(new ItemStack(Material.GOLDEN_HELMET));
            zombie.getEquipment().setChestplate(new ItemStack(Material.GOLDEN_CHESTPLATE));
            zombie.getEquipment().setLeggings(new ItemStack(Material.GOLDEN_LEGGINGS));
            zombie.getEquipment().setBoots(new ItemStack(Material.GOLDEN_BOOTS));
            zombie.getEquipment().setItemInMainHand(new ItemStack(Material.GOLDEN_SWORD));

            // Drop chances to 0 so they don't drop items
            zombie.getEquipment().setHelmetDropChance(0);
            zombie.getEquipment().setChestplateDropChance(0);
            zombie.getEquipment().setLeggingsDropChance(0);
            zombie.getEquipment().setBootsDropChance(0);
            zombie.getEquipment().setItemInMainHandDropChance(0);

            zombie.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration * 20, 1));
            zombie.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration * 20, 0));

            // Set target to track enemies (non-king players)
            soldiers.add(zombie);
            soldierZombieUUIDs.add(zombie.getUniqueId());
        }

        kingSoldiers.put(uuid, soldiers);

        // Schedule despawn
        new BukkitRunnable() {
            @Override
            public void run() {
                despawnKingZombies(uuid);
                Player k = Bukkit.getPlayer(uuid);
                if (k != null) k.sendMessage(ChatColor.GRAY + "Your zombie soldiers have despawned.");
            }
        }.runTaskLater(plugin, duration * 20L);

        king.sendMessage(ChatColor.DARK_RED + "You summoned " + count + " zombie soldiers! They despawn in " + duration + "s.");
        Bukkit.broadcastMessage(ChatColor.DARK_RED + "★ The King has summoned his Royal Guard! ★");
        return true;
    }
    public boolean isKingZombie(UUID kingId, Zombie zombie) {
        List<Zombie> list = kingSoldiers.get(kingId);
        if (list == null) return false;

        return list.contains(zombie);
    }
    public void despawnKingZombies(UUID kingUUID) {
        List<Zombie> soldiers = kingSoldiers.remove(kingUUID);
        if (soldiers != null) {
            for (Zombie z : soldiers) {
                if (z != null && z.isValid()) {
                    soldierZombieUUIDs.remove(z.getUniqueId());
                    z.remove();
                }
            }
        }
    }

    public boolean isKingSoldier(UUID entityUUID) {
        return soldierZombieUUIDs.contains(entityUUID);
    }

    // ==================== RICHEST MAN ABILITIES ====================

    public boolean summonRichestGhast(Player player) {
        UUID uuid = player.getUniqueId();

        removeRichestGhast(uuid);

        Location loc = player.getLocation().add(0, 3, 0);

        Entity entity = loc.getWorld().spawnEntity(loc, EntityType.HAPPY_GHAST);

        if (!(entity instanceof HappyGhast ghast)) {
            return false;
        }

        ghast.setCustomName(ChatColor.GOLD + "★ Happy Ghast ★");
        ghast.setCustomNameVisible(true);
        ghast.setGlowing(true);
        ghast.setInvulnerable(false);
        ghast.setPersistent(true);
        ghast.setRemoveWhenFarAway(false);

        // 🔥 AUTO MOUNT HERE
        ghast.addPassenger(player);

        richestGhasts.put(uuid, ghast);

        new BukkitRunnable() {
            @Override
            public void run() {

                if (!ghast.isValid()) {
                    richestGhasts.remove(uuid);
                    cancel();
                    return;
                }

                Player richest = Bukkit.getPlayer(uuid);

                if (richest == null || !plugin.getTitleManager().isRichestMan(uuid)) {
                    ghast.remove();
                    richestGhasts.remove(uuid);
                    cancel();
                    return;
                }

                // No passenger check needed anymore (player is forced mounted)

                if (ghast.getPassengers().get(0) instanceof Player rider) {

                    Vector dir = rider.getLocation().getDirection().normalize();

                    Vector velocity = dir.multiply(0.8);
                    velocity.setY(dir.getY() * 0.4 + 0.2);

                    ghast.setVelocity(velocity);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }
    public void removeRichestGhast(UUID uuid) {
        HappyGhast ghast = richestGhasts.remove(uuid);
        if (ghast != null && ghast.isValid()) ghast.remove();
    }
    public UUID getOwner(HappyGhast ghast) {
        for (Map.Entry<UUID, HappyGhast> entry : richestGhasts.entrySet()) {
            if (entry.getValue().getUniqueId().equals(ghast.getUniqueId())) {
                return entry.getKey();
            }
        }
        return null;
    }


    public HappyGhast getRichestGhast(UUID uuid) { return richestGhasts.get(uuid); }

    // ==================== STRONGEST MAN ABILITIES ====================

    public boolean useWardenBlast(Player player) {
        UUID uuid = player.getUniqueId();
        long cooldown = plugin.getConfig().getLong("abilities.warden-cooldown", 60) * 1000L;

        if (wardenCooldowns.containsKey(uuid)) {
            long remaining = cooldown - (System.currentTimeMillis() - wardenCooldowns.get(uuid));
            if (remaining > 0) {
                player.sendMessage(ChatColor.RED + "Warden Blast on cooldown: " + (remaining / 1000) + "s");
                return false;
            }
        }

        wardenCooldowns.put(uuid, System.currentTimeMillis());

        double knockbackStr = plugin.getConfig().getDouble("abilities.warden-knockback", 20);
        Location loc = player.getLocation();
        double radius = 8.0;

        // Warden sonic boom visual effect
        loc.getWorld().spawnParticle(Particle.SCULK_SOUL, loc, 30, 2, 1, 2, 0.05);
        loc.getWorld().spawnParticle(Particle.EXPLOSION , loc, 5, 1, 0.5, 1, 0);
        loc.getWorld().playSound(loc, Sound.ENTITY_WARDEN_SONIC_BOOM, 2.0f, 1.0f);

        for (Entity nearby : loc.getWorld().getNearbyEntities(loc, radius, radius, radius)) {
            if (nearby instanceof Player && !nearby.getUniqueId().equals(uuid)) {
                Player target = (Player) nearby;
                Vector direction = target.getLocation().subtract(loc).toVector().normalize();
                direction.setY(0.5);
                direction = direction.multiply(knockbackStr);
                target.setVelocity(direction);
                target.damage(8.0, player); // 4 hearts sonic damage
                target.sendMessage(ChatColor.DARK_RED + "You were hit by the Warden Blast!");
            } else if (nearby instanceof Mob && !isKingSoldier(nearby.getUniqueId())) {
                Vector direction = nearby.getLocation().subtract(loc).toVector().normalize();
                direction.setY(0.5);
                nearby.setVelocity(direction.multiply(knockbackStr * 0.7));
            }
        }

        player.sendMessage(ChatColor.RED + "WARDEN BLAST unleashed! Cooldown: "
                + plugin.getConfig().getLong("abilities.warden-cooldown") + "s");

        // Title flash
        player.sendTitle(ChatColor.DARK_RED + "⚡ WARDEN BLAST ⚡", "", 5, 20, 10);

        return true;
    }

    public long getWardenCooldownRemaining(UUID uuid) {
        long cooldown = plugin.getConfig().getLong("abilities.warden-cooldown", 60) * 1000L;
        if (!wardenCooldowns.containsKey(uuid)) return 0;
        long remaining = cooldown - (System.currentTimeMillis() - wardenCooldowns.get(uuid));
        return Math.max(0, remaining / 1000);
    }
}
