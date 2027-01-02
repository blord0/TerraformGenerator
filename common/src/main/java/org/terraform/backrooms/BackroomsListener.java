package org.terraform.backrooms;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes the doors work, and keeps the levels quiet and empty
 */
public class BackroomsListener implements Listener {
    private static final long HUM_INTERVAL = 4000;
    private final Map<UUID, Long> lastHum = new ConcurrentHashMap<>();
    // Players on their way in from inside a block, and where to put them back
    private final Map<UUID, Location> falling = new ConcurrentHashMap<>();
    private final NamespacedKey prepared = new NamespacedKey(TerraformGeneratorPlugin.get(), "backrooms_prepared");

    @EventHandler
    public void onServerLoad(@NotNull ServerLoadEvent event) {
        BackroomsTravel.loadExisting();
    }

    @EventHandler
    public void onWorldLoad(@NotNull WorldLoadEvent event) {
        World world = event.getWorld();
        if (!BackroomsGenerator.isBackrooms(world)) {
            return;
        }
        world.setSpawnFlags(false, false);
        // Only the first time, so that they can be changed afterwards
        if (world.getPersistentDataContainer().has(prepared, PersistentDataType.BYTE)) {
            return;
        }
        world.getPersistentDataContainer().set(prepared, PersistentDataType.BYTE, (byte) 1);
        Location spawn = BackroomsGenerator.arrival(world, BackroomsLevel.LOBBY, 0, 0);
        world.setSpawnLocation(spawn);
        // Always noon and never any weather under the open sky
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setTime(6000);
        world.setStorm(false);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(@NotNull CreatureSpawnEvent event) {
        switch (event.getSpawnReason()) {
            case NATURAL, PATROL, VILLAGE_INVASION -> {
                if (BackroomsGenerator.isBackrooms(event.getLocation().getWorld())) {
                    event.setCancelled(true);
                }
            }
            default -> {
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(@NotNull PlayerTeleportEvent event) {
        Location to = event.getTo();
        if (to != null && BackroomsGenerator.isBackrooms(to.getWorld())
            && !BackroomsGenerator.isBackrooms(event.getFrom().getWorld()))
        {
            Location back = falling.get(event.getPlayer().getUniqueId());
            if (back == null) {
                BackroomsTravel.rememberOrigin(event.getPlayer(), event.getFrom());
            }
            else {
                BackroomsTravel.saveOrigin(event.getPlayer(), back);
            }
            event.getPlayer().sendMessage((TConfig.c.BACKROOMS_EXIT_DOOR_RARITY > 0 ? "§7Green doors lead out. " : "§7")
                                          + "White doors lead up a level, black doors down.");
        }
    }

    /**
     * Getting stuck inside a block drops a player into the Backrooms
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSuffocate(@NotNull EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.SUFFOCATION
            || !(event.getEntity() instanceof Player player)
            || !TConfig.c.BACKROOMS_SUFFOCATION_ENTRY
            || BackroomsGenerator.isBackrooms(player.getWorld())
            // Some versions call the world border suffocation too
            || !player.getWorld().getWorldBorder().isInside(player.getLocation()))
        {
            return;
        }
        World backrooms = BackroomsTravel.findWorld();
        if (backrooms == null) {
            return;
        }
        event.setCancelled(true);
        UUID id = player.getUniqueId();
        if (falling.containsKey(id)) {
            return;
        }
        falling.put(id, BackroomsTravel.safeSpot(player.getLocation()));
        BackroomsLevel chosen = BackroomsLevel.byNumber(TConfig.c.BACKROOMS_SUFFOCATION_LEVEL);
        BackroomsLevel level = chosen == null ? BackroomsLevel.LOBBY : chosen;
        Bukkit.getScheduler().runTask(TerraformGeneratorPlugin.get(), () -> {
            if (player.isOnline() && !player.isDead()) {
                player.leaveVehicle();
                BackroomsTravel.enter(player, backrooms, level);
            }
        });
        // The teleport waits for chunks, so don't start another meanwhile
        Bukkit.getScheduler().runTaskLater(TerraformGeneratorPlugin.get(), () -> falling.remove(id), 100);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(@NotNull PlayerMoveEvent event) {
        Location to = event.getTo();
        Location from = event.getFrom();
        if (to == null || from.getBlockX() == to.getBlockX() && from.getBlockZ() == to.getBlockZ()
                          && from.getBlockY() == to.getBlockY()
            || !BackroomsGenerator.isBackrooms(to.getWorld()))
        {
            return;
        }
        Player player = event.getPlayer();
        BackroomsLevel level = BackroomsLevel.at(to.getBlockX(), to.getBlockY());
        if (!goThroughDoor(player, to, level)) {
            hum(player, level);
        }
    }

    private boolean goThroughDoor(@NotNull Player player, @NotNull Location at, @NotNull BackroomsLevel level) {
        int x = at.getBlockX() - level.shift();
        int z = at.getBlockZ();
        if (Math.floorMod(x, BackroomsDoors.GRID) != 0 || Math.floorMod(z, BackroomsDoors.GRID) != 0
            || at.getBlockY() != level.floor() + 1 && at.getBlockY() != level.floor() + 2)
        {
            return false;
        }
        World world = at.getWorld();
        // The blocks decide and not the config, which may have been different
        // when this door was made
        BackroomsDoors.Kind kind = doorAt(world, x, z, level);
        if (kind == null) {
            return false;
        }
        player.playSound(player.getLocation(), Sound.BLOCK_WOODEN_DOOR_CLOSE, SoundCategory.BLOCKS, 1, 0.7f);
        if (kind == BackroomsDoors.Kind.EXIT && TConfig.c.BACKROOMS_EXIT_DOOR_RARITY > 0) {
            BackroomsTravel.leave(player);
        }
        else {
            BackroomsLevel target = target(world, x, z, level, kind);
            BackroomsTravel.travel(player, BackroomsGenerator.beside(world, target, x, z), target);
        }
        return true;
    }

    private static @Nullable BackroomsDoors.Kind doorAt(@NotNull World world, int x, int z, @NotNull BackroomsLevel level) {
        Material door = world.getBlockAt(x + level.shift(), level.floor() + 1, z).getType();
        Material frame = world.getBlockAt(x + level.shift(), level.floor(), z).getType();
        for (BackroomsDoors.Kind kind : BackroomsDoors.Kind.values()) {
            Blocks.Door style = Blocks.door(kind);
            if (door == style.lower().getMaterial() && frame == style.frame().getMaterial()) {
                return kind;
            }
        }
        return null;
    }

    /**
     * Doors at the same place on two levels lead to each other. The first and
     * last levels are neighbours too, and which way their doors go shows in the
     * doors of the levels beside them.
     */
    private static @NotNull BackroomsLevel target(@NotNull World world, int x, int z, @NotNull BackroomsLevel level,
                                                  @NotNull BackroomsDoors.Kind kind)
    {
        int number = level.ordinal();
        if (kind == BackroomsDoors.Kind.EXIT) {
            // Left over from when there were exits
            return BackroomsLevel.VALUES[number ^ 1];
        }
        BackroomsLevel last = BackroomsLevel.VALUES[BackroomsLevel.VALUES.length - 1];
        BackroomsLevel target;
        if (level == BackroomsLevel.LOBBY) {
            if (doorAt(world, x, z, BackroomsLevel.GARAGE) != BackroomsDoors.Kind.UP) {
                return BackroomsLevel.GARAGE;
            }
            // Doors from before the second stack join the first and tenth levels
            target = doorAt(world, x, z, BackroomsLevel.MEADOW) == BackroomsDoors.Kind.DOWN ? BackroomsLevel.MEADOW : last;
        }
        else if (level == BackroomsLevel.MEADOW && kind == BackroomsDoors.Kind.DOWN) {
            return doorAt(world, x, z, BackroomsLevel.SKY_ROOMS) == BackroomsDoors.Kind.DOWN
                    ? BackroomsLevel.LOBBY : BackroomsLevel.SKY_ROOMS;
        }
        else if (level == last) {
            return doorAt(world, x, z, BackroomsLevel.VALUES[number - 1]) == BackroomsDoors.Kind.DOWN
                    ? BackroomsLevel.LOBBY : BackroomsLevel.VALUES[number - 1];
        }
        else {
            target = BackroomsLevel.VALUES[number + (kind == BackroomsDoors.Kind.UP ? 1 : -1)];
        }
        if (target.isFar() && !level.isFar()
            && !world.getWorldBorder().isInside(BackroomsGenerator.beside(world, target, x, z)))
        {
            // The second stack can't be reached in a world this small
            return level == BackroomsLevel.LOBBY ? BackroomsLevel.MEADOW : BackroomsLevel.LOBBY;
        }
        return target;
    }

    // The lights of the yellow rooms and the offices, and whatever is in the pipes
    private void hum(@NotNull Player player, @NotNull BackroomsLevel level) {
        if (level != BackroomsLevel.LOBBY && level != BackroomsLevel.OFFICES && level != BackroomsLevel.PIPEWORKS) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastHum.get(player.getUniqueId());
        if (last != null && now - last < HUM_INTERVAL) {
            return;
        }
        lastHum.put(player.getUniqueId(), now);
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_AMBIENT, SoundCategory.AMBIENT, 0.4f, level == BackroomsLevel.PIPEWORKS ? 0.5f : 1.8f);
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        lastHum.remove(event.getPlayer().getUniqueId());
        falling.remove(event.getPlayer().getUniqueId());
    }
}
