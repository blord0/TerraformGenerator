package org.terraform.biome.chinaheaven;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.chunkdata.ITfgChunkData;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.noise.FastNoise;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One column of the realm: cliffs and summits, bridges, and the clouds below
 */
final class HeavenTerrain {
    static final int ISLAND = 9;
    private static final Material FIREFLY_BUSH = Material.getMaterial("FIREFLY_BUSH");
    // Sheets of white glass, spaced out so that each one adds to the haze
    private static final int[] CLOUD_Y = {94, 99, 104};
    private static final Map<Long, FastNoise> NOISE = new ConcurrentHashMap<>();

    private HeavenTerrain() {
    }

    static void build(@NotNull ChunkCache cache,
                      @NotNull TerraformWorld tw,
                      @NotNull ITfgChunkData chunk,
                      int x,
                      int z,
                      int rawX,
                      int rawZ,
                      double edge)
    {
        FastNoise noise = NOISE.computeIfAbsent(tw.getSeed(), seed -> {
            FastNoise n = new FastNoise((int) (long) seed + 31851);
            n.SetNoiseType(FastNoise.NoiseType.SimplexFractal);
            n.SetFractalOctaves(3);
            n.SetFrequency(0.045f);
            return n;
        });
        int ground = cache.getTransformedHeight(x, z);
        int cellX = Math.floorDiv(rawX, HeavenSites.CELL);
        int cellZ = Math.floorDiv(rawZ, HeavenSites.CELL);

        // The highest rock any nearby peak puts in this column
        int rock = ground;
        HeavenSites.Peak summit = null;
        double summitDist = 0;
        for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
            for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
                HeavenSites.Peak peak = HeavenSites.peak(tw, cx, cz);
                double dist = Math.hypot(rawX - peak.x(), rawZ - peak.z());
                if (!peak.exists() || dist > peak.radius() + HeavenSites.SKIRT + 4) {
                    continue;
                }
                int height = mountain(noise, peak, dist, rawX, rawZ, ground);
                if (height > rock) {
                    rock = height;
                    summit = dist <= peak.radius() ? peak : null;
                    summitDist = dist;
                }
            }
        }

        // Solid all the way from the valley floor
        for (int y = ground + 1; y <= rock; y++) {
            chunk.setBlock(x, y, z, stone(noise, rawX, y, rawZ));
        }
        if (rock > ground) {
            cache.writeTransformedHeight(x, z, (short) rock);
            double green = noise.GetNoise(rawX * 1.3f + 77, rawZ * 1.3f - 53);
            Material cover = green > 0.1 ? Material.GRASS_BLOCK
                                         : green > -0.15 ? Material.MOSS_BLOCK : stone(noise, rawX, rock, rawZ);
            if (summit != null) {
                // White jade courts, inlaid with rings and crossing paths of gold
                int ring = (int) summitDist;
                boolean gold = ring == 11 || ring == summit.radius() - 2
                               || (ring > 8 && (rawX == summit.x() || rawZ == summit.z()));
                cover = gold ? Material.GOLD_BLOCK
                             : ring % 4 == 0 ? Material.CHISELED_QUARTZ_BLOCK : Material.SMOOTH_QUARTZ;
            }
            chunk.setBlock(x, rock, z, cover);
            // Shrubs and flowering peach clinging to the slopes
            if (summit == null && (cover == Material.GRASS_BLOCK || cover == Material.MOSS_BLOCK)) {
                shrub(chunk, x, z, rawX, rawZ, rock);
            }
        }
        if (edge > 0.6) {
            clouds(noise, chunk, x, z, rawX, rawZ, rock);
        }
        // Only the nearest summit's ledge, so neighbours never carve into each other
        int ownerX = cellX;
        int ownerZ = cellZ;
        double nearest = Double.MAX_VALUE;
        for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
            for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
                HeavenSites.Peak peak = HeavenSites.peak(tw, cx, cz);
                double beyond = Math.hypot(rawX - peak.x(), rawZ - peak.z()) - peak.radius();
                if (peak.exists() && beyond < nearest) {
                    nearest = beyond;
                    ownerX = cx;
                    ownerZ = cz;
                }
            }
        }
        terrace(tw, cache, chunk, x, z, rawX, rawZ, ownerX, ownerZ);
        island(tw, noise, chunk, x, z, rawX, rawZ, cellX, cellZ, rock);

        List<HeavenSites.Link> links = links(tw, cellX, cellZ);
        if (!bridge(chunk, x, z, rawX, rawZ, rock, links) && summit != null
            && isRim(summit, rawX, rawZ) && !isStairHead(summit, rawX, rawZ) && !nearBridge(rawX, rawZ, links))
        {
            // Balustrade around the summit, open where a bridge lands
            HeavenSites.Peak p = summit;
            chunk.setBlock(x, rock + 1, z, Material.DIORITE_WALL.createBlockData(
                    "[east=" + wall(p, rawX + 1, rawZ) + ",west=" + wall(p, rawX - 1, rawZ)
                    + ",south=" + wall(p, rawX, rawZ + 1) + ",north=" + wall(p, rawX, rawZ - 1) + "]"));
        }
        // Gates and rainbows go up last, so nothing overwrites them
        arches(chunk, x, z, rawX, rawZ, links);
    }

    /**
     * A ledge below each summit, rising along one arc to meet it, so that the
     * two levels are joined by a long stair
     */
    private static void terrace(TerraformWorld tw,
                                ChunkCache cache,
                                ITfgChunkData chunk,
                                int x,
                                int z,
                                int rawX,
                                int rawZ,
                                int cellX,
                                int cellZ)
    {
        HeavenSites.Peak peak = HeavenSites.peak(tw, cellX, cellZ);
        double dist = Math.hypot(rawX - peak.x(), rawZ - peak.z());
        if (!peak.exists() || dist <= peak.radius() || dist > peak.radius() + 6) {
            return;
        }
        double arc = arc(peak, rawX, rawZ);
        double level = peak.top() - 9 + (arc < 1.2 ? Math.round(18 * arc / 1.2) / 2.0 : 0);
        int y = (int) level;
        for (int h = y - 4; h < y; h++) {
            chunk.setBlock(x, h, z, h == y - 1 ? Material.CHISELED_QUARTZ_BLOCK : Material.CALCITE);
        }
        chunk.setBlock(x, y, z, isLedgeEdge(peak, rawX, rawZ) ? Material.GOLD_BLOCK : Material.SMOOTH_QUARTZ);
        // Open air above, so the stair has headroom where it cuts into the rock
        for (int h = y + 1; h <= peak.top() + 2; h++) {
            chunk.setBlock(x, h, z, Material.AIR);
        }
        if (level > y) {
            chunk.setBlock(x, y + 1, z, Material.SMOOTH_QUARTZ_SLAB.createBlockData());
        }
        else if (isLedgeEdge(peak, rawX, rawZ)) {
            chunk.setBlock(x, y + 1, z, Material.END_STONE_BRICK_WALL.createBlockData(
                    "[east=" + ledge(peak, rawX + 1, rawZ) + ",west=" + ledge(peak, rawX - 1, rawZ)
                    + ",south=" + ledge(peak, rawX, rawZ + 1) + ",north=" + ledge(peak, rawX, rawZ - 1) + "]"));
        }
        cache.writeTransformedHeight(x, z, (short) y);
    }

    // Islands adrift over the corners of the cells, each spilling a still fall of light
    private static void island(TerraformWorld tw,
                               FastNoise noise,
                               ITfgChunkData chunk,
                               int x,
                               int z,
                               int rawX,
                               int rawZ,
                               int cellX,
                               int cellZ,
                               int rock)
    {
        for (int cx = cellX - 1; cx <= cellX; cx++) {
            for (int cz = cellZ - 1; cz <= cellZ; cz++) {
                if (!HeavenSites.islandExists(tw, cx, cz)) {
                    continue;
                }
                int ix = islandX(cx);
                int iz = islandZ(cz);
                int y = islandY(tw, cx, cz);
                double dist = Math.hypot(rawX - ix, rawZ - iz);
                if (dist > ISLAND) {
                    continue;
                }
                // A ragged root of rock hanging underneath
                int depth = 2 + (int) ((1 - dist / ISLAND) * 16
                                       * (1 + noise.GetNoise(rawX * 3.1f, rawZ * 3.1f) * 0.7));
                for (int h = y - depth; h < y; h++) {
                    chunk.setBlock(x, h, z, h >= y - 2 ? Material.DIRT : stone(noise, rawX, h, rawZ));
                }
                chunk.setBlock(x, y, z, dist > ISLAND - 1.5 ? Material.GOLD_BLOCK : Material.GRASS_BLOCK);
                if (FIREFLY_BUSH != null && dist <= ISLAND - 1.5
                    && (Math.abs(rawX - ix) > 2 || Math.abs(rawZ - iz) > 2))
                {
                    int roll = Math.floorMod((rawX * 734287 + rawZ * 912271) ^ (rawX * rawZ * 31), 200);
                    if (roll < 9) {
                        chunk.setBlock(x, y + 1, z, FIREFLY_BUSH);
                    }
                }
                // Glass, not water: nothing ever flows
                if (rawX == ix + ISLAND && rawZ == iz) {
                    for (int h = y; h > Math.max(rock, 100); h--) {
                        chunk.setBlock(x, h, z, Material.LIGHT_BLUE_STAINED_GLASS);
                    }
                }
            }
        }
    }

    static int islandX(int cellX) {
        return cellX * HeavenSites.CELL + HeavenSites.CELL;
    }

    static int islandZ(int cellZ) {
        return cellZ * HeavenSites.CELL + HeavenSites.CELL;
    }

    static int islandY(TerraformWorld tw, int cellX, int cellZ) {
        return 206 + tw.getHashedRand(cellX, 31867, cellZ).nextInt(22);
    }

    private static final Material[] RAINBOW = {
            Material.RED_STAINED_GLASS,
            Material.ORANGE_STAINED_GLASS,
            Material.YELLOW_STAINED_GLASS,
            Material.LIME_STAINED_GLASS,
            Material.LIGHT_BLUE_STAINED_GLASS,
            Material.MAGENTA_STAINED_GLASS
    };

    // A gate where each bridge leaves a summit, and a rainbow over its middle
    private static void arches(ITfgChunkData chunk,
                               int x,
                               int z,
                               int rawX,
                               int rawZ,
                               List<HeavenSites.Link> links)
    {
        for (HeavenSites.Link link : links) {
            double off = link.off(rawX, rawZ);
            if (off > 9) {
                continue;
            }
            double along = link.along(rawX, rawZ);
            double from = link.a().radius() - 0.5;
            double to = link.length() - link.b().radius() + 0.5;
            if (Math.abs(along - (from + to) / 2) < 0.7) {
                int base = (int) link.surface((from + to) / 2);
                int high = (int) Math.round(Math.sqrt(81 - off * off));
                int low = (int) Math.round(Math.sqrt(Math.max(0, 81 - (off + 1) * (off + 1))));
                for (int h = low; h <= high; h++) {
                    for (int band = 0; band < RAINBOW.length; band++) {
                        chunk.setBlock(x, base + h + 5 - band, z, RAINBOW[band]);
                    }
                }
            }
            for (double gate : new double[] {from, to}) {
                if (Math.abs(along - gate) > 0.7 || off > 5.5) {
                    continue;
                }
                int deck = (int) link.surface(gate);
                if (off > 2 && off <= 3.2) {
                    for (int h = -1; h <= 7; h++) {
                        chunk.setBlock(x, deck + h, z, h == 7 ? Material.GOLD_BLOCK : Material.QUARTZ_PILLAR);
                    }
                }
                if (off <= 4) {
                    chunk.setBlock(x, deck + 6, z, Material.RED_NETHER_BRICKS);
                    chunk.setBlock(x, deck + 7, z, Material.GOLD_BLOCK);
                    chunk.setBlock(x, deck + 8, z, Material.SMOOTH_QUARTZ);
                }
                if (off <= 2) {
                    chunk.setBlock(x, deck + 9, z, Material.GOLD_BLOCK);
                    chunk.setBlock(x, deck + 10, z, off < 0.6 ? Material.PEARLESCENT_FROGLIGHT
                                                              : Material.SMOOTH_QUARTZ);
                }
                if (off > 4) {
                    chunk.setBlock(x, deck + 9, z, Material.GOLD_BLOCK);
                }
            }
        }
    }

    /**
     * Level summit, a shoulder that carries the terrace, then cliffs spreading
     * into a broad ragged foot on the valley floor
     */
    static int mountain(FastNoise noise, HeavenSites.Peak peak, double dist, int x, int z, int ground) {
        if (dist <= peak.radius()) {
            return peak.top();
        }
        double beyond = dist - peak.radius() - 6.5;
        if (beyond <= 0) {
            return peak.top() - 3;
        }
        // Big lobes for the outline, small ones for the crags
        beyond += noise.GetNoise(x * 0.5f, z * 0.5f) * 14 + noise.GetNoise(x * 2.3f, z * 2.3f) * 4;
        double out = Math.max(0, Math.min(1, beyond / (HeavenSites.SKIRT - 7)));
        double crag = noise.GetNoise(x * 1.6f + 301, z * 1.6f - 207) * 22 * out * (1 - out);
        int height = (int) (ground + (peak.top() - 9 - ground) * Math.pow(1 - out, 1.5) + crag);
        return Math.max(ground, Math.min(peak.top() - 3, height));
    }

    private static Material stone(FastNoise noise, int x, int y, int z) {
        double strata = noise.GetNoise(x * 0.6f, y * 2.6f, z * 0.6f);
        return strata > 0.55 ? Material.GOLD_BLOCK
               : strata > 0.4 ? Material.SMOOTH_QUARTZ
               : strata > 0.18 ? Material.CALCITE
               : strata < -0.3 ? Material.ANDESITE : Material.STONE;
    }

    private static void shrub(ITfgChunkData chunk, int x, int z, int rawX, int rawZ, int rock) {
        int roll = Math.floorMod((rawX * 734287 + rawZ * 912271) ^ (rawX * rawZ * 31), 100);
        if (roll < 14) {
            String leaves = roll < 3 ? "cherry" : roll < 9 ? "spruce" : "azalea";
            for (int h = 1; h <= 1 + roll % 3; h++) {
                chunk.setBlock(x, rock + h, z, Bukkit.createBlockData("minecraft:" + leaves + "_leaves[persistent=true]"));
            }
        }
        else if (FIREFLY_BUSH != null && roll < 17) {
            chunk.setBlock(x, rock + 1, z, FIREFLY_BUSH);
        }
    }

    // Wide enough to have no gaps at the corners
    private static boolean isRim(HeavenSites.Peak peak, int x, int z) {
        double dist = Math.hypot(x - peak.x(), z - peak.z());
        return dist <= peak.radius() && dist > peak.radius() - 1.5;
    }

    private static double arc(HeavenSites.Peak peak, int x, int z) {
        return Math.atan2(z - peak.z(), x - peak.x()) + Math.PI;
    }

    // Left open in the balustrade for the stair from the terrace
    private static boolean isStairHead(HeavenSites.Peak peak, int x, int z) {
        double arc = arc(peak, x, z);
        return arc > 0.95 && arc < 1.22;
    }

    private static boolean isLedgeEdge(HeavenSites.Peak peak, int x, int z) {
        double dist = Math.hypot(x - peak.x(), z - peak.z());
        return dist > peak.radius() + 4.6 && dist <= peak.radius() + 6;
    }

    private static String ledge(HeavenSites.Peak peak, int x, int z) {
        return isLedgeEdge(peak, x, z) ? "low" : "none";
    }

    private static String wall(HeavenSites.Peak peak, int x, int z) {
        return isRim(peak, x, z) ? "low" : "none";
    }

    private static void clouds(FastNoise noise, ITfgChunkData chunk, int x, int z, int rawX, int rawZ, int ground) {
        for (int i = 0; i < CLOUD_Y.length; i++) {
            double puff = noise.GetNoise(rawX * 0.5f + i * 411, rawZ * 0.5f - i * 233);
            int y = CLOUD_Y[i] + (int) Math.round(puff * 2);
            if (puff > -0.3 && y > ground + 8) {
                chunk.setBlock(x, y, z, Material.WHITE_STAINED_GLASS);
            }
        }
    }

    private static @NotNull List<HeavenSites.Link> links(TerraformWorld tw, int cellX, int cellZ) {
        List<HeavenSites.Link> links = new ArrayList<>(4);
        for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
            for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
                for (int side = 0; side < 2; side++) {
                    HeavenSites.Link link = HeavenSites.link(tw, cx, cz, side == 0);
                    if (link != null) {
                        links.add(link);
                    }
                }
            }
        }
        return links;
    }

    private static boolean onBridge(HeavenSites.Link link, int x, int z, double width) {
        return link.off(x, z) <= width && link.spans(link.along(x, z));
    }

    private static boolean nearBridge(int x, int z, List<HeavenSites.Link> links) {
        return links.stream().anyMatch(link -> onBridge(link, x, z, 1.6));
    }

    // Rails are wide enough to stay joined up when the bridge runs at an angle
    private static boolean isRail(int x, int z, List<HeavenSites.Link> links) {
        boolean rail = false;
        for (HeavenSites.Link link : links) {
            if (onBridge(link, x, z, 1.6)) {
                return false;
            }
            rail |= onBridge(link, x, z, 3);
        }
        return rail;
    }

    private static boolean bridge(ITfgChunkData chunk,
                                  int x,
                                  int z,
                                  int rawX,
                                  int rawZ,
                                  int rock,
                                  List<HeavenSites.Link> links)
    {
        boolean rail = isRail(rawX, rawZ, links);
        for (HeavenSites.Link link : links) {
            if (!onBridge(link, rawX, rawZ, rail ? 3 : 1.6)) {
                continue;
            }
            double along = link.along(rawX, rawZ);
            double surface = link.surface(along);
            int y = (int) Math.ceil(surface) - 1;
            if (y <= rock) {
                continue;
            }
            if (rail) {
                chunk.setBlock(x, y - 1, z, Material.CALCITE);
                chunk.setBlock(x, y, z, Math.floorMod((int) along, 7) == 3
                                        ? Material.GOLD_BLOCK : Material.SMOOTH_QUARTZ);
                chunk.setBlock(x, y + 1, z, fence(rawX, rawZ, links));
                if (Math.floorMod((int) along, 7) == 3 && link.off(rawX, rawZ) > 2.2) {
                    chunk.setBlock(x, y + 2, z, Material.LANTERN);
                }
            }
            else {
                // Half steps carry the deck up and down
                chunk.setBlock(x, y, z, surface == Math.floor(surface)
                                        ? (link.off(rawX, rawZ) < 0.6 ? Material.GOLD_BLOCK : Material.SMOOTH_QUARTZ).createBlockData()
                                        : Material.SMOOTH_QUARTZ_SLAB.createBlockData());
                chunk.setBlock(x, y - 1, z, Material.QUARTZ_SLAB.createBlockData("[type=top]"));
            }
            return true;
        }
        return false;
    }

    private static BlockData fence(int x, int z, List<HeavenSites.Link> links) {
        return Material.BIRCH_FENCE.createBlockData("[east=" + isRail(x + 1, z, links)
                                                      + ",west=" + isRail(x - 1, z, links)
                                                      + ",south=" + isRail(x, z + 1, links)
                                                      + ",north=" + isRail(x, z - 1, links) + "]");
    }
}
