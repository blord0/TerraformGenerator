package org.terraform.coregen.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.generator.BlockPopulator;
import org.jetbrains.annotations.NotNull;
import org.terraform.data.SimpleChunkLocation;

import java.util.Random;

public class NativeGeneratorPatcherPopulator extends BlockPopulator implements Listener {

    // Location:blockdata entries marked for repair, by chunk.
    private static final PendingChanges<FlushCacheEntry> CHANGES = new PendingChanges<>(
            "NativeGeneratorPatcher",
            "terraformgenerator-pending-blocks.txt",
            entry -> entry.x + " " + entry.y + " " + entry.z + " " + entry.data.getAsString(),
            line -> {
                String[] parts = line.split(" ", 4);
                return new FlushCacheEntry(Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]),
                        Bukkit.createBlockData(parts[3])
                );
            },
            (world, entry) -> world.getBlockAt(entry.x, entry.y, entry.z).setBlockData(entry.data, false)
    );

    public static void pushChange(String world, int x, int y, int z, BlockData data) {
        CHANGES.push(new SimpleChunkLocation(world, x, y, z), new FlushCacheEntry(x, y, z, data.clone()));
    }

    public static void syncAndFlush() {
        CHANGES.flush();
    }

    //This method uses the deprecated bukkit populate because it comes after the
    // normal API's populate
    @Override
    public void populate(@NotNull World world, @NotNull Random random, @NotNull Chunk chunk) {
        CHANGES.apply(world, new SimpleChunkLocation(chunk));
    }

    @EventHandler
    public void onChunkLoad(@NotNull ChunkLoadEvent event) {
        CHANGES.apply(event.getWorld(), new SimpleChunkLocation(event.getChunk()));
    }

    public static void saveChanges(@NotNull World world) {
        CHANGES.save(world);
    }

    public static void loadChanges(@NotNull World world) {
        CHANGES.load(world);
    }

    private record FlushCacheEntry(int x, int y, int z, BlockData data){
    }

}
