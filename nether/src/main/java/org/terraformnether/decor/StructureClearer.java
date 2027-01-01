package org.terraformnether.decor;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.terraformnether.NetherChunkGenerator;
import org.terraformnether.NetherConfig;
import org.terraformnether.NetherTerrain;
import org.terraformnether.TerraformNetherPlugin;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Fortresses and bastions are built after the giant fungi and lava falls, and only replace what's
 * in the way of their own blocks. This clears enough room to walk there, and takes away lava falls
 * that would land on them and fungi that lost a part of their trunk.
 */
public final class StructureClearer extends BlockPopulator {

    private static final int HEADROOM = 3;
    /** How far away a block that only bastions have can be from the rest of their floor. */
    private static final int NEARBY = 2;
    /** How far vanilla's huge fungi can reach into the next chunk. */
    private static final int MARGIN = 4;
    private static final Set<Material> FUNGUS = EnumSet.of(
            Material.NETHER_WART_BLOCK, Material.WARPED_WART_BLOCK, Material.SHROOMLIGHT,
            Material.CRIMSON_STEM, Material.CRIMSON_HYPHAE, Material.WARPED_STEM, Material.WARPED_HYPHAE,
            Material.WEEPING_VINES, Material.WEEPING_VINES_PLANT,
            Material.TWISTING_VINES, Material.TWISTING_VINES_PLANT);
    private static final Set<Material> FORTRESS = EnumSet.of(
            Material.NETHER_BRICKS, Material.NETHER_BRICK_FENCE, Material.NETHER_BRICK_STAIRS,
            Material.NETHER_BRICK_SLAB, Material.NETHER_BRICK_WALL);
    /** Only bastions have these. */
    private static final Set<Material> BASTION = EnumSet.of(
            Material.POLISHED_BLACKSTONE_BRICKS, Material.CRACKED_POLISHED_BLACKSTONE_BRICKS,
            Material.POLISHED_BLACKSTONE_BRICK_STAIRS, Material.POLISHED_BLACKSTONE_BRICK_SLAB,
            Material.CHISELED_POLISHED_BLACKSTONE, Material.POLISHED_BLACKSTONE,
            Material.GILDED_BLACKSTONE, Material.GOLD_BLOCK);
    /** Bastions have these too, but so does the ground. */
    private static final Set<Material> MAYBE_BASTION = EnumSet.of(
            Material.BLACKSTONE, Material.BLACKSTONE_STAIRS, Material.BLACKSTONE_SLAB,
            Material.BASALT, Material.POLISHED_BASALT);

    private final TerraformNetherPlugin plugin;
    private final NetherChunkGenerator generator;

    public StructureClearer(@NotNull TerraformNetherPlugin plugin, @NotNull NetherChunkGenerator generator) {
        this.plugin = plugin;
        this.generator = generator;
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                         @NotNull LimitedRegion region) {
        NetherConfig config = plugin.getNetherConfig();
        if (config.decoration().enabled()) {
            FeaturePlanner features = generator.features(worldInfo);
            for (Stamp.Finished fungus : features.trunks(chunkX, chunkZ)) {
                if (isTrunkCut(region, features.terrain(), fungus)) {
                    removeFungus(region, features.terrain(), fungus, features.others(fungus, chunkX, chunkZ));
                }
            }
        }

        boolean fortresses = config.clearFortressPaths();
        boolean bastions = config.clearBastionPaths();
        if (!fortresses && !bastions) {
            return;
        }
        if (config.decoration().enabled()) {
            FeaturePlanner features = generator.features(worldInfo);
            for (Stamp.Finished fall : features.lavaFalls(chunkX, chunkZ)) {
                if (isCutOff(region, fall, config.lavaLevel(), fortresses, bastions)) {
                    removeFall(region, features.terrain(), fall);
                }
            }
        }

        // The chunks around this one may have been finished before this part of the structure was there,
        // and this chunk's own fungi can hang over their floors
        int minX = (chunkX << 4) - MARGIN;
        int minZ = (chunkZ << 4) - MARGIN;
        int size = 16 + 2 * MARGIN;
        int topY = Math.min(config.topY(), worldInfo.getMaxHeight());
        for (int x = minX; x < minX + size; x++) {
            for (int z = minZ; z < minZ + size; z++) {
                clearFloors(region, x, z, config.lavaLevel(), topY, fortresses, bastions);
            }
        }
    }

    /**
     * @return whether a part of the trunk or the ground under it is missing, as far as that can be seen from here
     */
    private static boolean isTrunkCut(LimitedRegion region, NetherTerrain terrain, Stamp.Finished fungus) {
        for (int[] block : fungus.trunk()) {
            if (!region.isInRegion(block[0], block[1], block[2])) {
                continue;
            }
            Material type = region.getType(block[0], block[1], block[2]);
            // It stands on the ground, and can go through a bit of it
            boolean ground = terrain.isSolid(block[0], block[1], block[2]) && type.isSolid();
            if (!ground && !FUNGUS.contains(type)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Takes away what's left of a fungus, except for blocks that belong to another one as well. If that
     * one turns out to be cut too, they go together with it.
     */
    private static void removeFungus(LimitedRegion region, NetherTerrain terrain, Stamp.Finished fungus,
                                     List<Stamp.Finished> others) {
        Set<Long> shared = new HashSet<>();
        for (Stamp.Finished other : others) {
            if (isTrunkCut(region, terrain, other)) {
                continue;
            }
            other.forEachBlock((x, y, z) -> shared.add(region.isInRegion(x, y, z) ? key(x, y, z) : 0L));
        }
        fungus.forEachBlock((x, y, z) -> {
            if (!region.isInRegion(x, y, z) || shared.contains(key(x, y, z))
                    || !FUNGUS.contains(region.getType(x, y, z))) {
                return;
            }
            region.setType(x, y, z, Material.AIR);
            // Vanilla adds vines of its own
            for (int up = y + 1; isVine(region, x, up, z, Material.TWISTING_VINES, Material.TWISTING_VINES_PLANT); up++) {
                region.setType(x, up, z, Material.AIR);
            }
            for (int down = y - 1; isVine(region, x, down, z, Material.WEEPING_VINES, Material.WEEPING_VINES_PLANT); down--) {
                region.setType(x, down, z, Material.AIR);
            }
        });
    }

    private static boolean isVine(LimitedRegion region, int x, int y, int z, Material tip, Material body) {
        if (!region.isInRegion(x, y, z)) {
            return false;
        }
        Material type = region.getType(x, y, z);
        return type == tip || type == body;
    }

    private static long key(int x, int y, int z) {
        return (long) x << 36 | (z & 0xFFFFFFFL) << 8 | (y & 0xFFL);
    }

    /**
     * Makes room above all floors in one column.
     */
    private static void clearFloors(LimitedRegion region, int x, int z, int lavaLevel, int topY,
                                    boolean fortresses, boolean bastions) {
        int above = HEADROOM;
        boolean cleared = false;
        // Whether it still has to be checked if the floor belongs to a bastion
        boolean unsure = false;
        // A floor can be level with the lava sea
        for (int y = lavaLevel - 1; y < topY; y++) {
            Material type = region.getType(x, y, z);
            boolean clearedBelow = cleared;
            cleared = false;
            if (fortresses && (type == Material.NETHER_BRICKS || type == Material.NETHER_BRICK_STAIRS)
                    || bastions && BASTION.contains(type)) {
                above = 0;
                unsure = false;
            } else if (bastions && MAYBE_BASTION.contains(type)) {
                above = 0;
                unsure = true;
            } else if (above < HEADROOM) {
                int floor = y - above - 1;
                above++;
                if (FUNGUS.contains(type)) {
                    if (unsure && !isNextTo(BASTION, region, x, floor, z)) {
                        above = HEADROOM;
                        continue;
                    }
                    unsure = false;
                    region.setType(x, y, z, Material.AIR);
                    cleared = true;
                } else if (!type.isAir()) {
                    // Something else is on top, so nobody walks here
                    above = HEADROOM;
                }
            } else if (clearedBelow) {
                cleared = finishVine(region, x, y, z, type);
            }
        }
    }

    private static boolean isNextTo(Set<Material> blocks, LimitedRegion region, int x, int y, int z) {
        for (int dx = -NEARBY; dx <= NEARBY; dx++) {
            for (int dz = -NEARBY; dz <= NEARBY; dz++) {
                if (blocks.contains(region.getType(x + dx, y, z + dz))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * @return whether a structure is in the way of a lava fall, of a kind that should be cleared
     */
    private static boolean isCutOff(LimitedRegion region, Stamp.Finished fall, int lavaLevel,
                                    boolean fortresses, boolean bastions) {
        for (int[] column : fall.columnTops()) {
            int x = column[0];
            int z = column[2];
            int y = findObstacle(region, x, column[1], z, lavaLevel);
            if (y < 0) {
                continue;
            }
            if (fortresses && bastions) {
                return true;
            }
            boolean fortress = false;
            for (; y >= lavaLevel - 1 && !fortress; y--) {
                fortress = isNextTo(FORTRESS, region, x, y, z);
            }
            if (fortress ? fortresses : bastions) {
                return true;
            }
        }
        return false;
    }

    /**
     * Falls are only planned where it's open all the way down to the lava sea, so whatever is there
     * instead was put there by a structure. That can be air too, because rooms are built with the
     * air inside them. Only vanilla's own huge fungi grow through lava as well.
     *
     * @param top where the lava comes from
     * @return the height of the first block that isn't part of the fall anymore, or -1
     */
    private static int findObstacle(LimitedRegion region, int x, int top, int z, int lavaLevel) {
        for (int y = top; y >= lavaLevel - 1; y--) {
            Material type = region.getType(x, y, z);
            if (y <= lavaLevel) {
                // Basalt columns can grow out of the lava sea here
                if (FORTRESS.contains(type) || BASTION.contains(type)) {
                    return y;
                }
            } else if (type == Material.LAVA) {
                if (y < top && !isFalling(region.getBlockData(x, y, z))) {
                    return y;
                }
            } else if (!FUNGUS.contains(type)) {
                return y;
            }
        }
        return -1;
    }

    /**
     * Takes away all of a lava fall, also the parts that go past the structure, and closes the hole
     * in the ceiling that it came from.
     */
    private static void removeFall(LimitedRegion region, NetherTerrain terrain, Stamp.Finished fall) {
        for (int[] column : fall.columnTops()) {
            int x = column[0];
            int z = column[2];
            // Bastions have lava falls too. Those have a source of their own, below the top of this one
            boolean own = false;
            for (int y = column[1]; y >= terrain.config().lavaLevel(); y--) {
                if (region.getType(x, y, z) != Material.LAVA) {
                    own = false;
                } else if (y < column[1] && !isFalling(region.getBlockData(x, y, z))) {
                    own = true;
                } else if (!own) {
                    region.setType(x, y, z, terrain.isSolid(x, y, z) ? Material.NETHERRACK : Material.AIR);
                }
            }
        }
    }

    private static boolean isFalling(BlockData data) {
        return data instanceof Levelled lava && lava.getLevel() >= 8;
    }

    /**
     * Takes care of a vine that lost its lower part.
     *
     * @return whether the block was removed
     */
    private static boolean finishVine(LimitedRegion region, int x, int y, int z, Material type) {
        if (type == Material.TWISTING_VINES || type == Material.TWISTING_VINES_PLANT) {
            // These stand on the part that's gone
            region.setType(x, y, z, Material.AIR);
            return true;
        }
        if (type == Material.WEEPING_VINES_PLANT) {
            // Without a fully grown end it would grow back down
            region.setBlockData(x, y, z, Blocks.WEEPING_TIP);
        }
        return false;
    }
}
