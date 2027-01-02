package org.terraform.backrooms;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;

import java.io.File;
import java.util.Locale;
import java.util.Objects;

/**
 * Gets players into the Backrooms, between levels and out again
 */
public final class BackroomsTravel {
    private static final NamespacedKey ORIGIN = new NamespacedKey(TerraformGeneratorPlugin.get(), "backrooms_origin");

    private BackroomsTravel() {
    }

    /**
     * The first loaded world with the Backrooms in it
     */
    public static @Nullable World findWorld() {
        for (World world : Bukkit.getWorlds()) {
            if (BackroomsGenerator.isBackrooms(world)) {
                return world;
            }
        }
        return null;
    }

    /**
     * Loads the world, or makes it if there isn't one yet
     */
    public static @Nullable World load(@NotNull String name) {
        World world = Bukkit.getWorld(name);
        if (world != null) {
            return world;
        }
        return new WorldCreator(name)
                .environment(World.Environment.NORMAL)
                .generator(new BackroomsGenerator())
                .generateStructures(false)
                .createWorld();
    }

    /**
     * Loads the worlds that were made before, unless a world manager already
     * has. Anyone who logged out in one would otherwise lose their place.
     */
    static void loadExisting() {
        for (String name : TConfig.c.BACKROOMS_WORLDS) {
            if (Bukkit.getWorld(name) == null && isOnDisk(name)) {
                load(name);
            }
        }
    }

    private static boolean isOnDisk(@NotNull String name) {
        if (name.isBlank()) {
            return false;
        }
        // Next to the main world up to 26.2, and inside it from 26.3 on
        File main = Bukkit.getWorlds().get(0).getWorldFolder();
        return new File(Bukkit.getWorldContainer(), name).isDirectory()
               || new File(main.getParentFile(), name.toLowerCase(Locale.ENGLISH)).isDirectory()
               || new File(main, "dimensions/minecraft/" + name.toLowerCase(Locale.ENGLISH)).isDirectory();
    }

    public static void enter(@NotNull Player player, @NotNull World world, @NotNull BackroomsLevel level) {
        travel(player, BackroomsGenerator.arrival(world, level, 0, 0), level);
    }

    static void travel(@NotNull Player player, @NotNull Location to, @NotNull BackroomsLevel level) {
        World world = Objects.requireNonNull(to.getWorld());
        if (world.isChunkLoaded(to.getBlockX() >> 4, to.getBlockZ() >> 4)) {
            arrive(player, to, level);
            return;
        }
        try {
            world.getChunkAtAsync(to).thenAccept(chunk -> {
                if (player.isOnline()) {
                    arrive(player, to, level);
                }
            });
        }
        catch (NoSuchMethodError e) {
            arrive(player, to, level);
        }
    }

    // In chunks from before the doors were moved there may be something here
    private static void arrive(@NotNull Player player, @NotNull Location to, @NotNull BackroomsLevel level) {
        World world = Objects.requireNonNull(to.getWorld());
        boolean free = canStand(world, to.getBlockX(), to.getBlockY(), to.getBlockZ());
        teleport(player, free ? to : safeSpot(to));
        announce(player, level);
    }

    static void announce(@NotNull Player player, @NotNull BackroomsLevel level) {
        player.sendTitle("§fLevel " + level.ordinal(), "§7" + level.title() + ". " + level.subtitle() + ".", 10, 60, 30);
    }

    /**
     * Remembers where to put a player back. Only somewhere they can stand, or
     * the exit would drop them.
     */
    static void rememberOrigin(@NotNull Player player, @NotNull Location from) {
        World world = from.getWorld();
        if (world == null || !((org.bukkit.entity.Entity) player).isOnGround()) {
            player.getPersistentDataContainer().remove(ORIGIN);
            return;
        }
        saveOrigin(player, from);
    }

    static void saveOrigin(@NotNull Player player, @NotNull Location from) {
        World world = Objects.requireNonNull(from.getWorld());
        player.getPersistentDataContainer().set(ORIGIN, PersistentDataType.STRING,
                world.getUID() + ";" + from.getX() + ";" + from.getY() + ";" + from.getZ() + ";" + from.getYaw());
    }

    /**
     * The nearest place to stand with room for a player, looking upwards first,
     * or else the world's spawn
     */
    static @NotNull Location safeSpot(@NotNull Location from) {
        World world = Objects.requireNonNull(from.getWorld());
        int x = from.getBlockX();
        int y = from.getBlockY();
        int z = from.getBlockZ();
        for (int r = 0; r <= 8; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    for (int i = 0; i <= 32; i++) {
                        // 0, 1, -1, 2, -2 and so on up to 16 each way
                        int dy = (i & 1) == 1 ? (i + 1) / 2 : -i / 2;
                        if (canStand(world, x + dx, y + dy, z + dz)) {
                            return new Location(world, x + dx + 0.5, y + dy, z + dz + 0.5, from.getYaw(), 0);
                        }
                    }
                }
            }
        }
        return world.getSpawnLocation().add(0.5, 0, 0.5);
    }

    private static boolean canStand(@NotNull World world, int x, int y, int z) {
        if (y <= world.getMinHeight() || y >= world.getMaxHeight() - 1) {
            return false;
        }
        Material floor = world.getBlockAt(x, y - 1, z).getType();
        return floor.isSolid() && floor != Material.MAGMA_BLOCK && floor != Material.CACTUS
               && isRoom(world.getBlockAt(x, y, z)) && isRoom(world.getBlockAt(x, y + 1, z));
    }

    private static boolean isRoom(@NotNull Block block) {
        Material type = block.getType();
        return block.isPassable() && !block.isLiquid() && type != Material.FIRE
               && !type.name().equals("SOUL_FIRE") && !type.name().equals("POWDER_SNOW");
    }

    /**
     * Back to where they came in from, or else their bed, or else the main world's spawn
     */
    public static void leave(@NotNull Player player) {
        Location to = origin(player);
        if (to == null) {
            to = player.getBedSpawnLocation();
        }
        if (to == null || BackroomsGenerator.isBackrooms(to.getWorld())) {
            to = Bukkit.getWorlds().get(0).getSpawnLocation().add(0.5, 0, 0.5);
        }
        teleport(player, to);
    }

    private static @Nullable Location origin(@NotNull Player player) {
        String saved = player.getPersistentDataContainer().get(ORIGIN, PersistentDataType.STRING);
        if (saved == null) {
            return null;
        }
        try {
            String[] parts = saved.split(";");
            World world = Bukkit.getWorld(java.util.UUID.fromString(parts[0]));
            return world == null ? null : new Location(world,
                    Double.parseDouble(parts[1]), Double.parseDouble(parts[2]), Double.parseDouble(parts[3]),
                    Float.parseFloat(parts[4]), 0);
        }
        catch (RuntimeException e) {
            return null;
        }
    }

    static void teleport(@NotNull Player player, @NotNull Location to) {
        try {
            // Loads the chunks first without holding up the server
            player.teleportAsync(to);
        }
        catch (NoSuchMethodError e) {
            player.teleport(to);
        }
    }
}
