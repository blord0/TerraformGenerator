package org.terraform.coregen.bukkit;

import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.generator.BlockPopulator;
import org.jetbrains.annotations.NotNull;
import org.terraform.data.SimpleChunkLocation;
import org.terraform.data.SimpleLocation;

import java.util.Random;

public class PhysicsUpdaterPopulator extends BlockPopulator implements Listener {

    // Locations of water that has to be updated, by chunk
    private static final PendingChanges<SimpleLocation> CHANGES = new PendingChanges<>(
            "PhysicsUpdaterPopulator",
            "terraformgenerator-pending-physics.txt",
            loc -> loc.getX() + " " + loc.getY() + " " + loc.getZ(),
            line -> {
                String[] parts = line.split(" ");
                return new SimpleLocation(Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2])
                );
            },
            PhysicsUpdaterPopulator::update
    );

    public static void pushChange(String world, @NotNull SimpleLocation loc) {
        CHANGES.push(new SimpleChunkLocation(world, loc.getX(), loc.getY(), loc.getZ()), loc);
    }

    public static void syncAndFlush() {
        CHANGES.flush();
    }

    private static void update(@NotNull World world, @NotNull SimpleLocation loc) {
        Block target = world.getBlockAt(loc.getX(), loc.getY(), loc.getZ());
        // Something else could have been built here since
        if (target.getType() != Material.WATER) {
            return;
        }
        // Set block physics by calling setBlockData
        // Note that this should not be used for complex blocks.
        BlockData old = target.getBlockData();
        target.setType(Material.AIR);
        target.setBlockData(old, true);
    }

    @Override
    public void populate(@NotNull World world, @NotNull Random random, @NotNull Chunk chunk) {
        CHANGES.apply(world, new SimpleChunkLocation(chunk));
    }

    // populate isn't called for chunks that were generated before. Not applied straight
    // away, as block updates can load the chunks next to this one.
    @EventHandler
    public void onChunkLoad(@NotNull ChunkLoadEvent event) {
        CHANGES.applyIfLoaded(new SimpleChunkLocation(event.getChunk()));
    }

    public static void saveChanges(@NotNull World world) {
        CHANGES.save(world);
    }

    public static void loadChanges(@NotNull World world) {
        CHANGES.load(world);
    }
}
