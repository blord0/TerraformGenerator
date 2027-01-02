package org.terraform.backrooms;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

/**
 * Generates the worlds listed in backrooms.worlds. Every column depends only on
 * the seed and where it is, so chunks never need each other and the order they
 * generate in doesn't matter.
 */
public class BackroomsGenerator extends ChunkGenerator {

    public static boolean isBackrooms(@Nullable World world) {
        return world != null && world.getGenerator() instanceof BackroomsGenerator;
    }

    /**
     * Where someone coming through a square's door ends up: just past it, looking away
     */
    public static @NotNull Location arrival(@NotNull World world, @NotNull BackroomsLevel level, int cellX, int cellZ) {
        long seed = world.getSeed();
        return beside(world, level, BackroomsDoors.doorX(seed, cellX, cellZ), BackroomsDoors.doorZ(seed, cellX, cellZ));
    }

    static @NotNull Location beside(@NotNull World world, @NotNull BackroomsLevel level, int doorX, int doorZ) {
        return new Location(world, doorX + level.shift() + 0.5, level.floor() + 1, doorZ + 2.5, 0, 0);
    }

    @Override
    public void generateNoise(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                              @NotNull ChunkData chunk)
    {
        long seed = worldInfo.getSeed();
        BackroomsLevel[] stack = BackroomsLevel.stack(chunkX << 4);
        int startX = (chunkX << 4) - stack[0].shift();
        int startZ = chunkZ << 4;
        for (BackroomsLevel level : stack) {
            shell(chunk, level);
        }
        Column c = new Column(chunk, seed);
        // No chunk is in two places that could have a food room or a landmark
        Footprint[] rooms = new Footprint[stack.length];
        Footprint[] landmarks = new Footprint[stack.length];
        for (int i = 0; i < stack.length; i++) {
            landmarks[i] = Landmarks.find(seed, stack[i], startX, startZ);
            rooms[i] = landmarks[i] != null ? null : Stashes.find(seed, stack[i], startX, startZ);
        }
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                c.moveTo(startX + x, startZ + z);
                for (int i = 0; i < stack.length; i++) {
                    BackroomsLevel level = stack[i];
                    c.enter(level);
                    Footprint taken = landmarks[i] != null ? landmarks[i] : rooms[i];
                    c.gap = taken == null ? Column.FREE : -taken.fromEdge(c.x, c.z);
                    if (c.gap <= 0) {
                        if (landmarks[i] != null) {
                            Landmarks.build(c, level, taken);
                        }
                        else {
                            Stashes.build(c, level, taken);
                        }
                        continue;
                    }
                    switch (level) {
                        case LOBBY -> IndoorLevels.lobby(c);
                        case GARAGE -> IndoorLevels.garage(c);
                        case OFFICES -> IndoorLevels.offices(c);
                        case MALL -> IndoorLevels.mall(c);
                        case HOTEL -> IndoorLevels.hotel(c);
                        case POOLROOMS -> IndoorLevels.poolrooms(c);
                        case STILL_WATER -> DreamLevels.stillWater(c);
                        case PLAYGROUND -> DreamLevels.playground(c);
                        case SKY_ROOMS -> DreamLevels.skyRooms(c);
                        case MEADOW -> CityLevel.city(c);
                        case LIBRARY -> FarLevels.library(c);
                        case STATION -> FarLevels.station(c);
                        case PIPEWORKS -> FarLevels.pipeworks(c);
                        case DRY_SEA -> FarLevels.drySea(c);
                    }
                    c.door();
                }
            }
        }
        chunk.setRegion(0, BackroomsLevel.BOTTOM, 0, 16, BackroomsLevel.BOTTOM + 1, 16, Blocks.BEDROCK);
    }

    // The solid layers around a level, a whole chunk at a time
    private static void shell(@NotNull ChunkData chunk, @NotNull BackroomsLevel level) {
        int floor = level.floor();
        Blocks.Shell s = Blocks.shell(level);
        chunk.setRegion(0, level.bottom(), 0, 16, level.bottom() + 1, 16, Blocks.STONE);
        // The columns of the open levels do the rest
        chunk.setRegion(0, level.bottom() + 1, 0, 16, level.bottom() + BackroomsLevel.UNDERFLOOR, 16, s.under());
        if (level.isOpen()) {
            return;
        }
        int ceiling = floor + level.headroom() + 1;
        chunk.setRegion(0, floor, 0, 16, floor + 1, 16, s.floor());
        chunk.setRegion(0, ceiling, 0, 16, ceiling + 1, 16, s.ceiling());
        chunk.setRegion(0, ceiling + 1, 0, 16, level.top(), 16, Blocks.STONE);
    }

    @Override
    public @NotNull List<BlockPopulator> getDefaultPopulators(@NotNull World world) {
        return List.of(new Stashes());
    }

    @Override
    public @NotNull BiomeProvider getDefaultBiomeProvider(@NotNull WorldInfo worldInfo) {
        return new BackroomsBiomeProvider();
    }

    @Override
    public @NotNull Location getFixedSpawnLocation(@NotNull World world, @NotNull Random random) {
        return arrival(world, BackroomsLevel.LOBBY, 0, 0);
    }

    @Override
    public boolean isParallelCapable() {
        return true;
    }

    @Override
    public boolean shouldGenerateNoise() {
        return false;
    }

    @Override
    public boolean shouldGenerateSurface() {
        return false;
    }

    @Override
    public boolean shouldGenerateBedrock() {
        return false;
    }

    @Override
    public boolean shouldGenerateCaves() {
        return false;
    }

    @Override
    public boolean shouldGenerateDecorations() {
        return false;
    }

    @Override
    public boolean shouldGenerateMobs() {
        return false;
    }

    @Override
    public boolean shouldGenerateStructures() {
        return false;
    }
}
