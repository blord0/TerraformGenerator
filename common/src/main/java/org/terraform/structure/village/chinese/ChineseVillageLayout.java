package org.terraform.structure.village.chinese;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;

import static org.terraform.structure.village.chinese.VillageTerrain.key;

/**
 * Decides where everything goes: a plaza on the flattest ground nearby, the
 * buildings on the best plots around it, then paths from each door that follow
 * the lie of the land.
 */
final class ChineseVillageLayout {
    private static final int PLAZA = 7;
    private static final int REACH = 42;
    // Most the ground under a building may differ from its floor
    private static final int TOLERANCE = 4;
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final BlockFace[] SIDES = {BlockFace.EAST, BlockFace.WEST, BlockFace.SOUTH, BlockFace.NORTH};

    private record Plot(ChineseBuilding building, int x, int y, int z, BlockFace front) {
        int halfX() {
            return front.getModX() != 0 ? building.halfDepth : building.halfWidth;
        }

        int halfZ() {
            return front.getModX() != 0 ? building.halfWidth : building.halfDepth;
        }

        boolean covers(int px, int pz, int margin) {
            return Math.abs(px - x) <= halfX() + margin && Math.abs(pz - z) <= halfZ() + margin;
        }
    }

    private record Node(int x, int z, double cost) {
    }

    private final PopulatorDataAbstract data;
    private final Random random;
    private final VillageTerrain terrain;
    private final List<Plot> plots = new ArrayList<>();
    private final List<SimpleBlock> joints = new ArrayList<>();
    // Column to path height
    private final Map<Long, Integer> paths = new LinkedHashMap<>();
    private final Set<Long> lampSpots = new HashSet<>();
    private int centerX;
    private int centerZ;
    private int level;
    // Direction from the gate to the pagoda
    private BlockFace axis;

    ChineseVillageLayout(@NotNull PopulatorDataAbstract data, @NotNull Random random) {
        this.data = data;
        this.random = random;
        this.terrain = new VillageTerrain(data);
    }

    void build(int x, int z) {
        findCenter(x, z);
        axis = BlockUtils.getDirectBlockFace(random);
        layPlaza();

        // Gate first, as the main street starts there
        Plot gate = place(ChineseBuilding.GATE, 0, -30, axis.getOppositeFace());
        place(ChineseBuilding.PAGODA, 0, 30, null);
        place(ChineseBuilding.TEAHOUSE, 17, 13, null);
        place(ChineseBuilding.HOUSE, -17, 14, null);
        place(ChineseBuilding.HOUSE, 17, -14, null);
        place(ChineseBuilding.HOUSE, -17, -14, null);
        place(ChineseBuilding.HOUSE, -32, 2, null);
        place(ChineseBuilding.STALL, 9, 8, null);
        place(ChineseBuilding.STALL, -9, 8, null);
        place(ChineseBuilding.STALL, 9, -8, null);
        place(ChineseBuilding.STALL, -9, -8, null);
        place(ChineseBuilding.PADDY, 32, 4, null);

        if (gate != null) {
            // Straight through the gate, then on to the plaza
            for (int f = -gate.building.halfDepth; f <= gate.building.halfDepth; f++) {
                for (int r = -1; r <= 1; r++) {
                    VillageFrame frame = frame(gate);
                    SimpleBlock b = frame.at(r, 0, f);
                    paths.put(key(b.getX(), b.getZ()), gate.y);
                }
            }
        }
        for (Plot plot : plots) {
            route(plot);
        }

        // Paths go down first, so that buildings always win any overlap
        renderPaths();
        Map<ChineseBuilding, Integer> built = new HashMap<>();
        for (Plot plot : plots) {
            prepare(plot);
            plot.building.build(frame(plot), random, built.merge(plot.building, 1, Integer::sum) - 1);
        }
        ChineseBuilding.plaza(new VillageFrame(data, centerX, level, centerZ, axis.getOppositeFace(), joints));
        placeLamps();

        for (SimpleBlock joint : joints) {
            BlockUtils.correctSurroundingMultifacingData(joint);
        }
    }

    private VillageFrame frame(Plot plot) {
        return new VillageFrame(data, plot.x, plot.y, plot.z, plot.front, joints);
    }

    // The flattest, driest spot near where the village was rolled
    private void findCenter(int x, int z) {
        int best = Integer.MAX_VALUE;
        for (int dx = -24; dx <= 24; dx += 12) {
            for (int dz = -24; dz <= 24; dz += 12) {
                int median = terrain.median(x + dx, z + dz, 4, 4);
                int score = (Math.abs(dx) + Math.abs(dz)) / 6;
                for (int sx = -32; sx <= 32; sx += 8) {
                    for (int sz = -32; sz <= 32; sz += 8) {
                        int off = Math.abs(terrain.ground(x + dx + sx, z + dz + sz) - median);
                        // The middle matters most
                        int weight = Math.abs(sx) <= 8 && Math.abs(sz) <= 8 ? 6 : 1;
                        if (off > 3 || terrain.isWet(x + dx + sx, z + dz + sz)) {
                            score += weight * 3;
                        }
                    }
                }
                if (score < best) {
                    best = score;
                    centerX = x + dx;
                    centerZ = z + dz;
                }
            }
        }
        level = Math.max(TerraformGenerator.seaLevel + 1, terrain.median(centerX, centerZ, PLAZA, PLAZA));
    }

    private void layPlaza() {
        for (int dx = -PLAZA; dx <= PLAZA; dx++) {
            for (int dz = -PLAZA; dz <= PLAZA; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= PLAZA + 4) {
                    paths.put(key(centerX + dx, centerZ + dz), level);
                }
            }
        }
    }

    /**
     * Puts the building on the best plot near the wanted spot. s is to the side
     * of the main street and t along it, towards the pagoda.
     *
     * @param front the way it faces, or null to face the middle of the village
     * @return null if there is nowhere flat enough for it
     */
    private @Nullable Plot place(ChineseBuilding building, int s, int t, @Nullable BlockFace front) {
        BlockFace side = VillageFrame.clockwise(axis);
        int wantX = centerX + side.getModX() * s + axis.getModX() * t;
        int wantZ = centerZ + side.getModZ() * s + axis.getModZ() * t;

        Plot best = null;
        double bestScore = Double.MAX_VALUE;
        for (int x = wantX - 14; x <= wantX + 14; x += 2) {
            for (int z = wantZ - 14; z <= wantZ + 14; z += 2) {
                if (Math.abs(x - centerX) > REACH || Math.abs(z - centerZ) > REACH) {
                    continue;
                }
                BlockFace faces = front != null ? front : towardsCenter(x, z);
                Plot plot = new Plot(building, x, 0, z, faces);
                double score = Math.hypot(x - wantX, z - wantZ);
                if (score >= bestScore || !isFree(plot)) {
                    continue;
                }
                int floor = Math.max(TerraformGenerator.seaLevel + 1,
                        terrain.median(x, z, plot.halfX(), plot.halfZ()));
                if (Math.abs(floor - level) > 8) {
                    continue;
                }
                double rough = roughness(plot, floor);
                score += rough + Math.abs(floor - level) * 2;
                if (score < bestScore) {
                    bestScore = score;
                    best = new Plot(building, x, floor, z, faces);
                }
            }
        }
        if (best != null) {
            plots.add(best);
        }
        return best;
    }

    private BlockFace towardsCenter(int x, int z) {
        if (Math.abs(x - centerX) >= Math.abs(z - centerZ)) {
            return x > centerX ? BlockFace.WEST : BlockFace.EAST;
        }
        return z > centerZ ? BlockFace.NORTH : BlockFace.SOUTH;
    }

    // Clear of the plaza, the main street and every other plot
    private boolean isFree(Plot plot) {
        BlockFace side = VillageFrame.clockwise(axis);
        for (int dx = -plot.halfX(); dx <= plot.halfX(); dx++) {
            for (int dz = -plot.halfZ(); dz <= plot.halfZ(); dz++) {
                int x = plot.x + dx;
                int z = plot.z + dz;
                if (paths.containsKey(key(x, z))) {
                    return false;
                }
                int s = (x - centerX) * side.getModX() + (z - centerZ) * side.getModZ();
                if (plot.building != ChineseBuilding.GATE && Math.abs(s) <= 2) {
                    // Only the pagoda may sit at the far end of the street
                    int t = (x - centerX) * axis.getModX() + (z - centerZ) * axis.getModZ();
                    if (plot.building != ChineseBuilding.PAGODA && t > -34 && t < 24) {
                        return false;
                    }
                }
            }
        }
        for (Plot other : plots) {
            if (Math.abs(other.x - plot.x) <= other.halfX() + plot.halfX() + 3
                && Math.abs(other.z - plot.z) <= other.halfZ() + plot.halfZ() + 3)
            {
                return false;
            }
        }
        return true;
    }

    // Blocks of digging and filling per column, or huge if the plot is no good
    private double roughness(Plot plot, int floor) {
        int total = 0;
        int wet = 0;
        int columns = 0;
        for (int dx = -plot.halfX(); dx <= plot.halfX(); dx++) {
            for (int dz = -plot.halfZ(); dz <= plot.halfZ(); dz++) {
                int off = Math.abs(terrain.ground(plot.x + dx, plot.z + dz) - floor);
                if (off > TOLERANCE) {
                    return Double.MAX_VALUE;
                }
                if (terrain.isWet(plot.x + dx, plot.z + dz)) {
                    wet++;
                }
                total += off;
                columns++;
            }
        }
        // Only paddies may reach out over water
        if (wet > (plot.building == ChineseBuilding.PADDY ? columns / 3 : 0)) {
            return Double.MAX_VALUE;
        }
        return 12.0 * total / columns;
    }

    private boolean isBlocked(int x, int z) {
        for (Plot plot : plots) {
            if (plot.covers(x, z, 0)) {
                return true;
            }
        }
        return false;
    }

    // Cheapest way from the door to any path already laid, climbing gently
    private void route(Plot plot) {
        // The gate faces out of the village, so its path leaves from behind
        int out = plot.building == ChineseBuilding.GATE ? -1 : 1;
        SimpleBlock door = frame(plot).at(0, 0, out * (plot.building.halfDepth + 1));
        int startX = door.getX();
        int startZ = door.getZ();
        if (paths.containsKey(key(startX, startZ)) || isBlocked(startX, startZ)) {
            return;
        }

        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.cost, b.cost));
        Map<Long, Double> costs = new HashMap<>();
        Map<Long, Node> parents = new HashMap<>();
        open.add(new Node(startX, startZ, 0));
        costs.put(key(startX, startZ), 0.0);
        Node goal = null;
        while (!open.isEmpty()) {
            Node node = open.poll();
            if (node.cost > costs.get(key(node.x, node.z))) {
                continue;
            }
            if (paths.containsKey(key(node.x, node.z))) {
                goal = node;
                break;
            }
            for (int[] step : STEPS) {
                int x = node.x + step[0];
                int z = node.z + step[1];
                if (Math.abs(x - centerX) > REACH + 6 || Math.abs(z - centerZ) > REACH + 6 || isBlocked(x, z)) {
                    continue;
                }
                Integer laid = paths.get(key(x, z));
                int height = laid != null ? laid : terrain.walkHeight(x, z);
                int climb = Math.abs(height - terrain.walkHeight(node.x, node.z));
                double cost = node.cost + 1
                              + (climb <= 1 ? climb : climb * 8)
                              + (terrain.isWet(x, z) ? 5 : 0);
                if (cost < costs.getOrDefault(key(x, z), Double.MAX_VALUE)) {
                    costs.put(key(x, z), cost);
                    parents.put(key(x, z), node);
                    open.add(new Node(x, z, cost));
                }
            }
        }
        if (goal == null) {
            return;
        }

        List<Node> route = new ArrayList<>();
        for (Node n = goal; n != null; n = parents.get(key(n.x, n.z))) {
            route.add(0, n);
        }
        layRoute(route, plot.y, paths.get(key(goal.x, goal.z)));
    }

    // Gives a route heights that never change by more than a block at a time
    private void layRoute(List<Node> route, int startY, int endY) {
        int last = route.size() - 1;
        int[] heights = new int[route.size()];
        int previous = startY;
        for (int i = 0; i <= last; i++) {
            int wanted = terrain.walkHeight(route.get(i).x, route.get(i).z);
            previous = i == 0 ? startY : Math.max(previous - 1, Math.min(previous + 1, wanted));
            heights[i] = previous;
        }
        for (int i = 0; i <= last; i++) {
            heights[i] = Math.max(endY - (last - i), Math.min(endY + (last - i), heights[i]));
        }
        for (int i = 0; i < last; i++) {
            Node n = route.get(i);
            paths.putIfAbsent(key(n.x, n.z), heights[i]);
        }
        for (int i = 0; i < last; i++) {
            Node n = route.get(i);
            Node next = route.get(i + 1);
            // Widen to one side
            int x = n.x + Math.abs(next.z - n.z);
            int z = n.z + Math.abs(next.x - n.x);
            if (!isBlocked(x, z) && Math.abs(terrain.walkHeight(x, z) - heights[i]) <= 3) {
                paths.putIfAbsent(key(x, z), heights[i]);
            }
            if (i % 11 == 5) {
                lampSpots.add(key(n.x * 2 - x, n.z * 2 - z));
            }
        }
    }

    private void renderPaths() {
        for (Map.Entry<Long, Integer> entry : paths.entrySet()) {
            int x = (int) (entry.getKey() >> 32);
            int z = (int) (long) entry.getKey();
            int y = entry.getValue();
            boolean overWater = terrain.isWet(x, z) && y <= TerraformGenerator.seaLevel + 1;
            for (int up = 1; up <= 4; up++) {
                if (!data.getType(x, y + up, z).isAir()) {
                    data.setType(x, y + up, z, Material.AIR);
                }
            }
            if (overWater) {
                data.setType(x, y, z, Material.SPRUCE_PLANKS);
                continue;
            }
            data.setType(x, y, z, GenUtils.randChoice(random,
                    Material.STONE_BRICKS, Material.STONE_BRICKS, Material.COBBLESTONE,
                    Material.ANDESITE, Material.GRAVEL));
            support(x, y - 1, z, Material.COBBLESTONE);
        }
        // Stairs wherever the path steps up
        for (Map.Entry<Long, Integer> entry : paths.entrySet()) {
            int x = (int) (entry.getKey() >> 32);
            int z = (int) (long) entry.getKey();
            int y = entry.getValue();
            for (BlockFace face : SIDES) {
                Integer next = paths.get(key(x + face.getModX(), z + face.getModZ()));
                if (next != null && next == y + 1) {
                    new VillageFrame(data, x, y, z, BlockFace.SOUTH, joints)
                            .stair(0, 1, 0, Material.STONE_BRICK_STAIRS, face);
                    break;
                }
            }
        }
    }

    // Fills any gap between something built and the ground under it
    private void support(int x, int y, int z, Material type) {
        for (int depth = 0; depth < 12 && !VillageTerrain.isTerrain(data.getType(x, y - depth, z)); depth++) {
            data.setType(x, y - depth, z, type);
        }
    }

    // Levels a plot: footing down to the ground, open air above
    private void prepare(Plot plot) {
        for (int dx = -plot.halfX(); dx <= plot.halfX(); dx++) {
            for (int dz = -plot.halfZ(); dz <= plot.halfZ(); dz++) {
                int x = plot.x + dx;
                int z = plot.z + dz;
                boolean edge = Math.abs(dx) == plot.halfX() || Math.abs(dz) == plot.halfZ();
                int top = Math.max(12, terrain.ground(x, z) - plot.y + 2);
                for (int up = 1; up <= top; up++) {
                    if (!data.getType(x, plot.y + up, z).isAir()) {
                        data.setType(x, plot.y + up, z, Material.AIR);
                    }
                }
                data.setType(x, plot.y, z, Material.GRASS_BLOCK);
                support(x, plot.y - 1, z, edge ? Material.STONE_BRICKS : Material.DIRT);
            }
        }
    }

    private void placeLamps() {
        for (long spot : lampSpots) {
            int x = (int) (spot >> 32);
            int z = (int) spot;
            if (paths.containsKey(spot) || isBlocked(x, z) || terrain.isWet(x, z)) {
                continue;
            }
            int y = terrain.ground(x, z);
            if (!data.getType(x, y + 1, z).isSolid()) {
                ChineseBuilding.lamp(new VillageFrame(data, x, y, z, BlockFace.SOUTH, joints), 0, 0);
            }
        }
    }
}
